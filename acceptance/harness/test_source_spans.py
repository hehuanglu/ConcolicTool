"""Raw UTF-8 / JDT UTF-16 span controls, no Java execution."""
import hashlib
from pathlib import Path
import tempfile
import unittest
import validate_cfg_run as cfg

class SourceSpansTest(unittest.TestCase):
    def test_source_contract(self):
        # The public boundary must preserve raw bytes and reject corrupt sources.
        from source_spans import source_span, SourceSpanError
        with tempfile.TemporaryDirectory() as temp:
            folder=Path(temp); (folder/'snapshot').mkdir()
            for name, text in [('lf','a\nb'),('crlf','a\r\nb'),('mixed','a\r\nb\nc\rd'),('bmp','a\u03a9b'),('nonbmp','a\U0001f600b')]:
                raw=text.encode('utf-8'); (folder/'snapshot/F.java').write_bytes(raw)
                units=len(text.encode('utf-16-le'))//2
                self.assertEqual(source_span(folder,'F.java','node',0,units,hashlib.sha256(raw).hexdigest()),text)
                self.assertEqual(source_span(folder,'F.java','node',units-1,1),text[-1])
                for start,length in [(-1,1),(0,-1),(units,1),(units+1,0)]:
                    with self.assertRaisesRegex(SourceSpanError,'SOURCE_SPAN_RANGE'):source_span(folder,'F.java','node',start,length)
                with self.assertRaisesRegex(SourceSpanError,'SOURCE_HASH_MISMATCH'):source_span(folder,'F.java','node',0,1,'0'*64)
            for raw, code in [(b'','SOURCE_EMPTY'),(b'\xff','SOURCE_ENCODING')]:
                (folder/'snapshot/F.java').write_bytes(raw)
                with self.assertRaisesRegex(SourceSpanError,code):source_span(folder,'F.java','node',0,0)
            for file in ['../outside.java','/tmp/outside.java','x/../F.java','x\\F.java']:
                with self.assertRaisesRegex(SourceSpanError,'SOURCE_PATH'):source_span(folder,file,'node',0,0)
            (folder/'snapshot/link.java').symlink_to(folder/'snapshot/F.java')
            with self.assertRaisesRegex(SourceSpanError,'SOURCE_PATH'):source_span(folder,'link.java','node',0,0)

    def test_frontend_fingerprint(self):
        from source_spans import source_span, SourceSpanError
        with tempfile.TemporaryDirectory() as temp:
            folder=Path(temp);(folder/'snapshot').mkdir()
            raw='a\U0001f600\r\nb'.encode('utf-8');(folder/'snapshot/F.java').write_bytes(raw)
            body=('java11;UTF-8\nroot:src\nF.java:'+hashlib.sha256(raw).hexdigest()).encode()
            snapshot=hashlib.sha256(body).hexdigest()
            (folder/'snapshot/snapshot.txt').write_bytes(snapshot.encode()+b'\n'+body)
            self.assertEqual(source_span(folder,'F.java','site',1,2,snapshot=snapshot),'\U0001f600')
            self.assertEqual(ord(source_span(folder,'F.java','site',1,1)),0xd83d)
            with self.assertRaisesRegex(SourceSpanError,'SOURCE_SNAPSHOT_MISMATCH'):
                source_span(folder,'F.java','site',1,2,snapshot='0'*64)
            (folder/'snapshot/F.java').write_bytes(raw.replace(b'\r\n',b'\n'))
            with self.assertRaisesRegex(SourceSpanError,'SOURCE_HASH_MISMATCH'):
                source_span(folder,'F.java','site',0,1,snapshot=snapshot)

    def test_eight_historical_crlf_bundles(self):
        base=Path(__file__).resolve().parents[1]/'runs/experience-data-20261003-01/evaluation'
        for id in ['d000','d003','d004','d005']:
            for mode in ['BRANCH','MCDC']:
                with self.subTest(id=id,mode=mode):
                    self.assertEqual(cfg.validate(base/(id+'-'+mode)/'output')['status'],'CONSISTENT_NOT_CERTIFIED')

if __name__=='__main__':unittest.main()
