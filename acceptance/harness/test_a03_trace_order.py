"""Direct golden controls on disposable trace copies; never launch Java."""
import copy
import json
from pathlib import Path
import shutil
import tempfile
import unittest

import run_m0 as h
import validate_a03_profile as checker


class TraceOrderControls(unittest.TestCase):
    def setUp(self):
        self.scratch = tempfile.TemporaryDirectory(prefix='jcat-a03-trace-')
        self.addCleanup(self.scratch.cleanup)
        self.folder = Path(self.scratch.name)
        saved = h.ROOT / 'acceptance/runs/m2-emission-profile-20260927/condition-BRANCH-ifLeaf-1'
        for name in ['method.txt', 'snapshot', 'instrumented-source']:
            source = saved / name
            if source.is_dir():
                shutil.copytree(source, self.folder / name)
            else:
                shutil.copyfile(source, self.folder / name)
        for trace in saved.glob('input-*/branch-replay/branch-trace.txt'):
            target = self.folder / trace.relative_to(saved)
            target.parent.mkdir(parents=True)
            shutil.copyfile(trace, target)
        self.nodes, self.edges, _ = checker.read_graph(saved, 'BRANCH')
        profile = json.loads((h.ROOT / 'acceptance/profiles/m2-a03-candidate-v2.json').read_text())
        self.case = copy.deepcopy(next(c for c in profile['cases'] if c['id'] == 'nested-ternary-condition'))

    def check(self):
        return checker.golden(self.folder, self.case, self.nodes, self.edges)

    def test_observed_order(self):
        self.check()

    def test_missing_all_trace_events(self):
        for path in self.folder.glob('input-*/branch-replay/branch-trace.txt'):
            path.write_text('')
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER_UNWITNESSED'):
            self.check()

    def test_unanchored_order(self):
        self.case['traceOrder'] = ['ABSENT_FIRST', 'ABSENT_SECOND']
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER_ANCHOR'):
            self.check()

    def test_reversed_order(self):
        self.case['traceOrder'].reverse()
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER'):
            self.check()

    def test_single_item_order(self):
        self.case['traceOrder'] = ['x>0']
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER_CONTRACT'):
            self.check()

    def test_duplicate_order(self):
        self.case['traceOrder'] = ['x>0', 'x>0']
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER_CONTRACT'):
            self.check()

    def test_repeated_evaluation_is_not_first_occurrence_order(self):
        for path in self.folder.glob('input-*/branch-replay/branch-trace.txt'):
            lines = path.read_text().splitlines()
            if len(lines) > 1:
                path.write_text('\n'.join(lines + lines) + '\n')
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER_MULTIPLE_EVALUATIONS'):
            self.check()

    def test_loop_scope_requires_a_different_contract(self):
        self.case['traceOrderScope'] = 'LOOP_ITERATIONS'
        with self.assertRaisesRegex(ValueError, 'GOLDEN_TRACE_ORDER_SCOPE'):
            self.check()


if __name__ == '__main__':
    unittest.main()
