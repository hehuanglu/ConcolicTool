#!/usr/bin/env python3
"""HTTP regression checks against the authorized running local frontend."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import time
import urllib.error
import urllib.request
import zipfile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--url', default='http://127.0.0.1:8787')
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=False)
    checks = []

    def request(path, value=None, extra=None):
        headers = {'Content-Type': 'application/json'} if value is not None else {}
        headers.update(extra or {})
        data = json.dumps(value).encode() if value is not None else None
        req = urllib.request.Request(args.url + path, data=data, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=45) as response:
                return response.status, response.read()
        except urllib.error.HTTPError as error:
            return error.code, error.read()

    def check(name, condition):
        checks.append(dict(name=name, passed=bool(condition)))
        assert condition, name

    try:
        status, body = request('/api/health')
        check('health', status == 200 and json.loads(body)['status'] == 'READY')
        status, script = request('/frontend.js')
        check('frontend-script-served', status == 200 and b'instance-example' in script)
        status, body = request('/api/upload', {'filename': '../Escape.java', 'content': 'class Escape{}'})
        check('reject-path-traversal', status == 400)
        check('reject-cross-origin', request('/api/health', extra={'Origin': 'https://example.com'})[0] == 400)
        check('reject-json-array', request('/api/upload', [1, 2])[0] == 400)
        check('reject-empty-file', request('/api/upload', {'filename': 'Empty.java', 'content': ''})[0] == 400)
        check('reject-malformed-java', request('/api/upload', {'filename': 'Bad.java', 'content': 'public class Bad { public static int f( { }'})[0] == 400)
        content = 'public class Overloads { /* public static int fake(int x){} */ public static int f(int x){return x;} public static long f(long x){return x;} }'
        status, body = request('/api/upload', dict(filename='Overloads.java', content=content))
        overloaded = json.loads(body)
        check('binding-based-overload-discovery', status == 200 and {m['signature'] for m in overloaded['methods']} == {'Overloads#f(I)I', 'Overloads#f(J)J'})
        check('upload-hash', overloaded['sha256'] == hashlib.sha256(content.encode()).hexdigest())
        fibonacci = '''package demo; public class FibonacciNumbers {
            public long getRecursive(long n) { validateInput(n); return n <= 2 ? 1 : getRecursive(n-1) + getRecursive(n-2); }
            private void validateInput(long n) { if (n < 0) throw new IllegalArgumentException(); }
        }'''
        status, body = request('/api/upload', dict(filename='FibonacciNumbers.java', content=fibonacci))
        discovered = json.loads(body)
        check('instance-calls-allow-discovery', status == 200 and len(discovered['methods']) == 2 and
              any('UNSUPPORTED_IMPLICIT_RECEIVER' in d for d in discovered['diagnostics']) and
              all(m['limitation'] for m in discovered['methods']))
        status, body = request('/api/run', dict(uploadId=discovered['id'], method=discovered['methods'][0]['signature'], coverage='BRANCH'))
        check('reject-unsupported-calls-before-engine', status == 400 and
              discovered['methods'][0]['limitation'] in body.decode())
        simple = '''package demo; public class InstanceVoid {
            public int absolute(int x) { return x < 0 ? -x : x; }
            public void check(int x) { if (x < 0) return; int y = x + 1; }
        }'''
        status, body = request('/api/upload', dict(filename='InstanceVoid.java', content=simple))
        simple_upload = json.loads(body)
        check('discover-runnable-instance-and-void', status == 200 and len(simple_upload['methods']) == 2 and
              all(not m['limitation'] for m in simple_upload['methods']))
        status, body = request('/api/example/instance-void')
        built_in = json.loads(body)
        check('instance-void-example', status == 200 and built_in['filename'] == 'InstanceVoid.java' and 'void check' in built_in['content'])
        status, body = request('/api/upload', dict(filename='NeedsArg.java', content='public class NeedsArg { NeedsArg(int x){} int f(int x){return x;} }'))
        constructor_only = json.loads(body)
        check('instance-constructor-limit-explicit', status == 200 and len(constructor_only['methods']) == 1 and
              constructor_only['methods'][0]['limitation'].startswith('INSTANCE_CONSTRUCTOR_UNSUPPORTED'))
        for name in ('absolute', 'check'):
            selected = next(m for m in simple_upload['methods'] if '.' + name + '(' in m['label'])
            status, body = request('/api/run', dict(uploadId=simple_upload['id'], method=selected['signature'], coverage='BRANCH'))
            check('submit-' + name, status == 202)
            selected_job = json.loads(body)['id']
            deadline = time.monotonic() + 160
            while time.monotonic() < deadline:
                status, body = request('/api/jobs/' + selected_job)
                result_job = json.loads(body)
                if result_job['status'] in ('DONE', 'FAILED'):
                    break
                time.sleep(1)
            (args.output / (name + '-job.json')).write_text(json.dumps(result_job, ensure_ascii=False, indent=2))
            result = (result_job.get('report') or {}).get('result', {})
            check('run-' + name + '-replay', result_job['status'] == 'DONE' and result['coverage']['percent'] == 100 and
                  len(result['tests']) > 0 and all(t['verified'] for t in result['tests']) and
                  (name != 'check' or all(t['predictedOutcome'] == 'void' for t in result['tests'])))
        status, body = request('/api/example')
        example = json.loads(body)
        status, body = request('/api/upload', example)
        upload = json.loads(body)
        check('example-upload', status == 200 and len(upload['methods']) == 1)
        value = dict(uploadId=upload['id'], method=upload['methods'][0]['signature'], coverage='MCDC')
        check('reject-unknown-method', request('/api/run', dict(value, method='Overloads#f(I)I'))[0] == 400)
        check('reject-invalid-coverage', request('/api/run', dict(value, coverage='LINE'))[0] == 400)
        status, body = request('/api/run', value)
        job_id = json.loads(body)['id']
        check('submit-mcdc', status == 202)
        deadline = time.monotonic() + 160
        while time.monotonic() < deadline:
            status, body = request('/api/jobs/' + job_id)
            job = json.loads(body)
            if job['status'] in ('DONE', 'FAILED'):
                break
            time.sleep(1)
        report = job.get('report') or {}
        (args.output / 'job.json').write_text(json.dumps(job, ensure_ascii=False, indent=2))
        check('mcdc-real-engine-and-replay', job['status'] == 'DONE' and report['coverageMode'] == 'MCDC' and
              report['result']['coverage']['percent'] == 100 and report['result']['mcdc']['percent'] == 100 and
              len(report['result']['tests']) > 0 and all(t['verified'] for t in report['result']['tests']))
        status, body = request('/api/jobs/' + job_id + '/files/artifacts.zip')
        archive = zipfile.ZipFile(io.BytesIO(body))
        check('download-real-artifacts-and-source', status == 200 and 'report/report.json' in archive.namelist() and
              archive.read('uploaded-project/src/main/java/demo/Calculator.java').decode() == example['content'])
        check('reject-arbitrary-download', request('/api/jobs/' + job_id + '/files/../../FINAL_APPROVAL.md')[0] == 404)
        print(json.dumps(dict(passed=len(checks), output=str(args.output)), ensure_ascii=False))
    finally:
        (args.output / 'checks.json').write_text(json.dumps(checks, indent=2))


if __name__ == '__main__':
    main()
