"""Path controls for fresh build labels; no Maven/Java process is launched."""
import tempfile
import unittest
from pathlib import Path
import nl_session

class Labels(unittest.TestCase):
    def test_invalid_label_rejected_before_writing(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            for label in ['', '.', '..', '../old', 'x/y', 'x\\y', '/absolute']:
                with self.subTest(label=label),self.assertRaises(ValueError):
                    nl_session.build(root,label,'FULL',1)
                self.assertEqual([],list(root.iterdir()))

if __name__=='__main__':unittest.main()
