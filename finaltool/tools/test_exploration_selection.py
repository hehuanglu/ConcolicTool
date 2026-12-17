"""Selection validation controls without launching Java or target source."""
import unittest
from unittest.mock import patch
from pathlib import Path
import local_runtime
import run_report
import serve_frontend

class SelectionTest(unittest.TestCase):
    catalog={'schemaVersion':1,'default':'prefix-negation','algorithms':[{'explorationAlgorithm':'prefix-negation'},{'explorationAlgorithm':'legacy-coverage-directed'}]}
    def test_default_explicit_and_invalid(self):
        self.assertEqual('prefix-negation',run_report.validate_algorithm(self.catalog,None))
        self.assertEqual('legacy-coverage-directed',run_report.validate_algorithm(self.catalog,'legacy-coverage-directed'))
        for value in ['', ' ', 'unknown', 42, [], {}]:
            with self.assertRaises(ValueError):run_report.validate_algorithm(self.catalog,value)
    def test_http_invalid_id_rejected_before_job_creation(self):
        with patch.object(local_runtime,'discovery',return_value=self.catalog):
            frontend=serve_frontend.Frontend(Path('/unused'),'unused',Path('/unused'))
        frontend.uploads['fixture']=({'id':'fixture','methods':[{'signature':'S#f(I)I','limitation':''}]},Path('/unused'))
        try:
            for value in ['', ' ', 'unknown', None, 1]:
                with self.assertRaises(ValueError):frontend.submit(dict(uploadId='fixture',method='S#f(I)I',coverage='BRANCH',exploration=value))
                self.assertEqual({},frontend.jobs)
        finally:frontend.executor.shutdown(wait=True)

if __name__=='__main__':unittest.main()
