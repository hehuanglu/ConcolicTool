"""Golden trace/outcome controls on disposable copies; no Java execution."""
import copy
import json
from pathlib import Path
import shutil
import tempfile
import unittest
import run_m0 as h
import validate_a03_profile as checker

class ValuePatternControls(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory(prefix='jcat-a03-values-')
        self.addCleanup(self.tmp.cleanup)
        self.folder = Path(self.tmp.name)
        self.saved = h.ROOT / 'acceptance/runs/m2-emission-profile-20260927/branch-sameOutput-1'
        for name in ['method.txt', 'snapshot', 'instrumented-source']:
            p = self.saved / name
            if p.is_dir():
                shutil.copytree(p, self.folder / name)
            else:
                shutil.copyfile(p, self.folder / name)
        for p in [*self.saved.glob('input-*/branch-replay/branch-trace.txt'), *self.saved.glob('input-*/values.txt')]:
            dest = self.folder / p.relative_to(self.saved)
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(p, dest)
        self.nodes, self.edges, _ = checker.read_graph(self.saved, 'BRANCH')
        profile = json.loads((h.ROOT / 'acceptance/profiles/m2-a03-candidate-v3.json').read_text())
        self.case = copy.deepcopy(next(c for c in profile['cases'] if c['id'] == 'value-same-output'))

    def check(self):
        return checker.golden(self.folder, self.case, self.nodes, self.edges)

    def test_same_output_needs_two_traces(self):
        self.check()

    def test_same_output_wrong_branch(self):
        paths = list(self.folder.glob('input-*/branch-replay/branch-trace.txt'))
        for p in paths:
            p.write_text(paths[0].read_text())
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_PATTERN_UNWITNESSED'):
            self.check()

    def test_wrong_fixed_outcome(self):
        for p in self.folder.glob('input-*/values.txt'):
            p.write_text(p.read_text().replace('outcome=1', 'outcome=2'))
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_OUTCOME'):
            self.check()

    def test_missing_values(self):
        for p in self.folder.glob('input-*/values.txt'):
            p.unlink()
        with self.assertRaisesRegex(ValueError, 'MISSING_GOLDEN_VALUES'):
            self.check()

    def test_empty_contract(self):
        self.case['tracePatterns'] = []
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_PATTERN_CONTRACT'):
            self.check()

    def test_unanchored_event(self):
        self.case['tracePatterns'][0]['events'][0]['predicate'] = 'ABSENT'
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_PATTERN_ANCHOR'):
            self.check()

    def test_boolean_is_typed(self):
        self.case['tracePatterns'][0]['events'][0]['value'] = 'true'
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_PATTERN_CONTRACT'):
            self.check()

    def test_unknown_scope(self):
        self.case['tracePatternScope'] = 'LOOP_ITERATIONS'
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_PATTERN_SCOPE'):
            self.check()

    def test_unexpected_repeated_event(self):
        for p in self.folder.glob('input-*/branch-replay/branch-trace.txt'):
            p.write_text(p.read_text() * 2)
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_PATTERN_UNEXPECTED'):
            self.check()

if __name__ == '__main__':
    unittest.main()
