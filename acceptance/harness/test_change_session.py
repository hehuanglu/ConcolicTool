"""Synthetic controls for capture ordering, failures and document reuse."""
import json
from pathlib import Path
import sys
import tempfile
import unittest

import change_session as session


class CaptureControls(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name).resolve()
        (self.root / 'draft.py').write_text('print("draft")\n')
        (self.root / 'approval.md').write_text('No approval inferred.\n')

    def run_child(self, script, output='acceptance/runs/phase', timeout=5):
        return session.run(self.root, output, ['draft.py'],
                           [sys.executable, '-B', '-c', script], timeout)

    def test_failed_child_keeps_pre_run_draft_and_both_streams(self):
        report, code = self.run_child('import sys; print("red"); print("reason",file=sys.stderr); sys.exit(7)')
        self.assertEqual(code, 7)
        self.assertEqual(report['status'], 'CAPTURED')
        (self.root / 'draft.py').write_text('print("fixed")\n')
        saved = self.root / 'acceptance/runs/phase'
        self.assertEqual((saved / 'inputs/draft.py').read_text(), 'print("draft")\n')
        self.assertEqual((saved / 'process/stdout.txt').read_text(), 'red\n')
        self.assertEqual((saved / 'process/stderr.txt').read_text(), 'reason\n')
        self.assertEqual(json.loads((saved / 'process/receipt.json').read_text())['exitCode'], 7)

    def test_snapshot_exists_before_child_starts(self):
        script = 'from pathlib import Path; assert Path("acceptance/runs/phase/inputs/draft.py").read_bytes()==Path("draft.py").read_bytes()'
        self.assertEqual(self.run_child(script)[1], 0)

    def test_mutated_during_run_blocks_clean_capture(self):
        report, code = self.run_child('from pathlib import Path; Path("draft.py").write_text("changed")')
        self.assertEqual(code, 1)
        self.assertEqual(report['process']['exitCode'], 0)
        self.assertEqual(report['changedDuringRun'], ['draft.py'])
        self.assertEqual(report['status'], 'INPUTS_CHANGED')

    def test_deleted_input_is_recorded(self):
        report, code = self.run_child('from pathlib import Path; Path("draft.py").unlink()')
        self.assertEqual(code, 1)
        self.assertIsNone(report['after']['draft.py'])

    def test_timeout_has_receipt_and_nonzero(self):
        report, code = self.run_child('import time; time.sleep(30)', timeout=.1)
        self.assertNotEqual(code, 0)
        self.assertTrue(report['process']['timedOut'])

    def test_launch_failure_keeps_inputs_and_error(self):
        report, code = session.run(self.root, 'acceptance/runs/phase', ['draft.py'],
                                   [str(self.root / 'no-executable')], 5)
        self.assertEqual(code, 1)
        self.assertEqual(report['status'], 'CAPTURE_ERROR')
        self.assertTrue((self.root / 'acceptance/runs/phase/inputs/draft.py').exists())

    def test_output_cannot_overwrite_or_escape_runs(self):
        self.run_child('pass')
        with self.assertRaises(FileExistsError):
            self.run_child('raise AssertionError("must not execute")')
        for name in ('corpus/run', '../outside', 'acceptance/runs'):
            with self.subTest(name=name), self.assertRaises(ValueError):
                session.new_output(self.root, name)

    def test_missing_escape_empty_duplicate_inputs_rejected(self):
        for names in ([], ['missing'], ['../draft.py'], ['draft.py', 'draft.py']):
            with self.subTest(names=names), self.assertRaises(ValueError):
                session.inputs(self.root, names)

    def test_symlink_inputs_output_and_previous_rejected(self):
        (self.root / 'link').symlink_to(self.root, target_is_directory=True)
        for operation in (
                lambda: session.inputs(self.root, ['link/draft.py']),
                lambda: session.new_output(self.root, 'link/acceptance/runs/phase'),
                lambda: session.previous_inputs(self.root, 'link/acceptance/runs/docs')):
            with self.assertRaises(ValueError):
                operation()

    def test_document_deltas_unchanged_changed_removed(self):
        names = ['draft.py', 'approval.md']
        initial = session.documents(self.root, 'acceptance/runs/docs1', names=names)
        self.assertEqual(initial['changed'], names)
        same = session.documents(self.root, 'acceptance/runs/docs2',
                                 'acceptance/runs/docs1', names)
        self.assertEqual(same['changed'], [])
        (self.root / 'approval.md').write_text('Changed authority: read original.\n')
        delta = session.documents(self.root, 'acceptance/runs/docs3',
                                  'acceptance/runs/docs2', ['approval.md'])
        self.assertEqual(delta['changed'], ['approval.md'])
        self.assertEqual(delta['removed'], ['draft.py'])
        diff = (self.root / 'acceptance/runs/docs3/changed.diff').read_text()
        self.assertIn('-No approval inferred.', diff)
        self.assertIn('+Changed authority: read original.', diff)

    def test_corrupt_previous_snapshot_rejected_before_output(self):
        session.documents(self.root, 'acceptance/runs/docs1', names=['draft.py'])
        (self.root / 'acceptance/runs/docs1/inputs/draft.py').write_text('tamper')
        with self.assertRaisesRegex(ValueError, 'hash mismatch'):
            session.documents(self.root, 'acceptance/runs/docs2',
                              'acceptance/runs/docs1', ['draft.py'])
        self.assertFalse((self.root / 'acceptance/runs/docs2').exists())

    def test_previous_manifest_traversal_rejected(self):
        session.documents(self.root, 'acceptance/runs/docs1', names=['draft.py'])
        manifest = self.root / 'acceptance/runs/docs1/inputs.json'
        manifest.write_text(json.dumps({'../../../draft.py': 'anything'}))
        with self.assertRaises(ValueError):
            session.previous_inputs(self.root, 'acceptance/runs/docs1')


if __name__ == '__main__':
    unittest.main(verbosity=2)
