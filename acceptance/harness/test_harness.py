"""Black-box freshness/deadline controls; preserves test commands and outputs."""
import io
import json
from pathlib import Path
import sys
import unittest
import run_m0 as harness

OUT = Path(sys.argv.pop()).resolve()
OUT.mkdir(parents=True, exist_ok=False)


class HarnessTests(unittest.TestCase):
    def test_success_then_compile_failure_has_no_stale_driver(self):
        first = OUT / 'first'
        second = OUT / 'second'
        first.mkdir()
        second.mkdir()
        src = first / 'TestDriver.java'
        src.write_text('public class TestDriver { public static void main(String[] a) {System.out.println("fresh");}}')
        compiled = harness.command(['javac', '-proc:none', src], first, first / 'compile')
        self.assertEqual(compiled['exitCode'], 0)
        ran = harness.command(['java', '-cp', first, 'TestDriver'], first, first / 'run')
        self.assertEqual(ran['exitCode'], 0)
        broken = second / 'Broken.java'
        broken.write_text('public class Broken { syntax error }')
        failed = harness.command(['javac', '-proc:none', broken], second, second / 'compile')
        self.assertNotEqual(failed['exitCode'], 0)
        self.assertFalse((second / 'TestDriver.java').exists())
        self.assertFalse((second / 'TestDriver.class').exists())
        self.assertFalse((second / 'run').exists())

    def test_command_cannot_overwrite(self):
        path = OUT / 'exclusive'
        harness.command([sys.executable, '-c', 'print(1)'], OUT, path)
        with self.assertRaises(FileExistsError):
            harness.command([sys.executable, '-c', 'print(2)'], OUT, path)

    def test_timeout_not_success(self):
        result = harness.command([sys.executable, '-c', 'import time; time.sleep(10)'], OUT, OUT / 'timeout', .1)
        self.assertTrue(result['timedOut'])
        self.assertNotEqual(result['exitCode'], 0)

    def test_feature_candidates_compile_replay(self):
        classes = OUT / 'feature-classes'
        classes.mkdir()
        result = harness.command(['javac', '--release', '11', '-proc:none', '-d', classes,
                                  harness.ROOT / 'acceptance/fixtures/FeatureCandidates.java'], OUT, OUT / 'features-compile')
        self.assertEqual(result['exitCode'], 0)
        result = harness.command(['java', '-cp', classes, 'FeatureCandidates'], OUT, OUT / 'features-replay')
        self.assertEqual(result['exitCode'], 0)

    def test_wrong_overflow_oracle_is_rejected(self):
        source = OUT / 'Wrong.java'
        source.write_text('public class Wrong {public static void main(String[] a) {int x=Integer.MAX_VALUE; if(x+1 != Integer.MAX_VALUE) throw new AssertionError("saturating oracle wrong");}}')
        self.assertEqual(harness.command(['javac','-proc:none',source],OUT,OUT/'wrong-compile')['exitCode'],0)
        self.assertNotEqual(harness.command(['java','-cp',OUT,'Wrong'],OUT,OUT/'wrong-run')['exitCode'],0)

    def test_corpus_inventory_complete(self):
        cases = json.loads((harness.ROOT / 'acceptance/oracles/candidates.json').read_text())['cases']
        self.assertEqual(len(cases),17)
        self.assertEqual(len({c['id'] for c in cases}),17)
        expected = {str(p.parent.relative_to(harness.ROOT/'corpus')) for p in (harness.ROOT/'corpus').glob('*/*/input.java')}
        self.assertEqual({c['category']+'/'+c['id'] for c in cases},expected)


stream = io.StringIO()
result = unittest.TextTestRunner(stream=stream, verbosity=2).run(unittest.defaultTestLoader.loadTestsFromTestCase(HarnessTests))
(OUT/'tests.txt').write_text(stream.getvalue())
harness.write(OUT/'summary.json',dict(tests=result.testsRun,failures=len(result.failures),errors=len(result.errors),
              harnessSha256=harness.sha(Path(harness.__file__)), testSha256=harness.sha(Path(__file__)), oracleReview='PENDING_USER_REVIEW'))
print(stream.getvalue())
sys.exit(0 if result.wasSuccessful() else 1)
