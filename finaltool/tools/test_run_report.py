import unittest
import tempfile
import json
from pathlib import Path
import run_report as r

class ReportTest(unittest.TestCase):
    def test_simultaneous_tree_rss_excludes_other_jobs_and_sampler(self):
        rows=[(1,0,10),(2,1,20),(3,2,30),(4,0,999),(5,1,888)]
        self.assertEqual(60*1024,r.tree_rss(rows,1,5))
    def test_missing_artifacts_are_not_full_coverage(self):
        with tempfile.TemporaryDirectory() as d:
            j=r.read_results(Path(d),'Sample#f(I)I','BRANCH')
            self.assertIsNone(j['coverage']['percent'])
            self.assertIsNone(j['targetTiming']['totalNanos'])
    def test_utf16_source_offsets(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'snapshot';p.mkdir();(p/'Sample.java').write_text('// 😀\nif(x)')
            j=r.source_location(Path(d),{'file':'Sample.java','start':6,'length':5})
            self.assertEqual(2,j['line']);self.assertEqual('if(x)',j['snippet'])
    def test_invalid_timing_not_zero(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'timing';p.write_text('-1');self.assertIsNone(r.timing(p))
    def test_failed_replay_cannot_credit_edge_or_mcdc_pair(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d);i=p/'input-0';i.mkdir()
            (p/'run-status.json').write_text(json.dumps({'inputs':[{'id':'input-0','compile':'PASS','replay':'FAIL','branchTrace':'PASS'}]}))
            (i/'cfg-edge-trace.txt').write_text('edge\n')
            (p/'cfg-goals.txt').write_text('edge\tWITNESSED\n')
            (p/'mcdc-witnesses.txt').write_text('WITNESS\tdecision\tcondition\tinput-0\tinput-1\n')
            j=r.read_results(p,'Sample#f(I)I','MCDC')
            self.assertEqual(0,j['coverage']['covered'])
            self.assertEqual(0,j['mcdc']['covered'])

if __name__=='__main__': unittest.main()
