#!/usr/bin/env python3
"""Single-user localhost upload/method/run page for the current primitive engine."""
import argparse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import io
import json
import os
from pathlib import Path
import re
import zipfile

from frontend_jobs import Frontend
from local_runtime import CACHE, NATIVE, ROOT, TOOLS, build_classpath, command, new_output
MAX_BODY = 2 * 1048576


class Handler(BaseHTTPRequestHandler):
    def send(self, status, data, content_type='application/json; charset=utf-8'):
        if not isinstance(data, bytes):
            data = json.dumps(data, ensure_ascii=False).encode('utf-8')
        self.send_response(status)
        self.send_header('Content-Type', content_type)
        self.send_header('Content-Length', str(len(data)))
        self.send_header('Cache-Control', 'no-store')
        self.send_header('X-Content-Type-Options', 'nosniff')
        self.end_headers()
        self.wfile.write(data)

    def local_request(self):
        port = self.server.server_port
        hosts = {'127.0.0.1:' + str(port), 'localhost:' + str(port)}
        if self.headers.get('Host') not in hosts:
            raise ValueError('Host không hợp lệ.')
        origin = self.headers.get('Origin')
        if origin and origin not in {'http://' + h for h in hosts}:
            raise ValueError('Origin không hợp lệ.')

    def do_GET(self):
        try:
            self.local_request()
            if self.path == '/':
                return self.send(200, (TOOLS / 'frontend.html').read_bytes(), 'text/html; charset=utf-8')
            if self.path == '/frontend.js':
                return self.send(200, (TOOLS / 'frontend.js').read_bytes(), 'text/javascript; charset=utf-8')
            if self.path == '/api/example':
                return self.send(200, dict(filename='Calculator.java', content=(ROOT / 'finaltool/examples/primitive/src/main/java/demo/Calculator.java').read_text()))
            if self.path == '/api/example/instance-void':
                return self.send(200, dict(filename='InstanceVoid.java', content=(ROOT / 'finaltool/examples/instance-void/src/main/java/demo/InstanceVoid.java').read_text()))
            if self.path == '/api/exploration':
                return self.send(200, self.server.frontend.catalog)
            if self.path == '/api/health':
                return self.send(200, dict(status='READY', session=str(self.server.frontend.session)))
            match = re.fullmatch(r'/api/jobs/([a-f0-9]{32})(?:/files/(report\.md|report\.json|artifacts\.zip))?', self.path)
            if not match:
                return self.send(404, dict(error='Không tìm thấy.'))
            identity, file = match.groups()
            job = self.server.frontend.get_job(identity)
            if not file:
                return self.send(200, job)
            if job['status'] not in ('DONE', 'FAILED'):
                return self.send(409, dict(error='Lượt chạy chưa kết thúc.'))
            output = Path(job['outputPath'])
            if file == 'artifacts.zip':
                stream = io.BytesIO()
                with zipfile.ZipFile(stream, 'w', zipfile.ZIP_DEFLATED) as archive:
                    for path in sorted(output.parent.rglob('*')):
                        if path.is_file() and not path.is_symlink():
                            archive.write(path, str(path.relative_to(output.parent)))
                    for path in sorted((output.parent.parent / 'project').rglob('*.java')):
                        archive.write(path, 'uploaded-project/' + str(path.relative_to(output.parent.parent / 'project')))
                return self.send(200, stream.getvalue(), 'application/zip')
            target = output / file
            if not target.is_file():
                return self.send(404, dict(error='Báo cáo chưa được tạo.'))
            return self.send(200, target.read_bytes(), 'application/json; charset=utf-8' if file.endswith('.json') else 'text/plain; charset=utf-8')
        except ValueError as failure:
            self.send(400, dict(error=str(failure)))

    def do_POST(self):
        try:
            self.local_request()
            if self.headers.get('Content-Type') != 'application/json':
                raise ValueError('Request phải là JSON.')
            size = int(self.headers.get('Content-Length', '0'))
            if size <= 0 or size > MAX_BODY:
                raise ValueError('Request rỗng hoặc vượt giới hạn 2 MiB.')
            data = json.loads(self.rfile.read(size))
            if not isinstance(data, dict):
                raise ValueError('Request phải là JSON object.')
            if self.path == '/api/upload':
                return self.send(200, self.server.frontend.upload(data))
            if self.path == '/api/run':
                return self.send(202, self.server.frontend.submit(data))
            self.send(404, dict(error='Không tìm thấy.'))
        except (ValueError, UnicodeError) as failure:
            self.send(400, dict(error=str(failure)))
        except Exception as failure:
            self.send(500, dict(error=str(failure)))


def prepare(session, cache):
    cp, receipt = build_classpath(session, cache)
    if receipt['exitCode']:
        raise RuntimeError('Build thất bại: ' + str(session / 'build/stdout.txt'))
    classes = session / 'upload-adapter-classes'
    classes.mkdir()
    receipt = command(['javac', '--release', '11', '-proc:none', '-cp', cp, '-d', str(classes),
        str(TOOLS / 'java/jcat/frontend/UploadMethods.java')], session / 'adapter-build', ROOT, 30)
    if receipt['exitCode']:
        raise RuntimeError('Adapter build thất bại: ' + str(session / 'adapter-build/stderr.txt'))
    return os.pathsep.join((str(classes), cp))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--port', type=int, default=8787)
    parser.add_argument('--session', type=Path, help='New output directory (must not exist).')
    parser.add_argument('--cache', type=Path, default=CACHE)
    parser.add_argument('--native', type=Path, default=NATIVE)
    args = parser.parse_args()
    session = new_output(args.session, 'frontend-session-')
    print('SESSION=' + str(session), flush=True)
    classpath = prepare(session, args.cache)
    app = Frontend(session, classpath, args.native.resolve())
    server = ThreadingHTTPServer(('127.0.0.1', args.port), Handler)
    server.frontend = app
    print('FRONTEND=http://127.0.0.1:' + str(server.server_port), flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
        app.executor.shutdown(wait=True)


if __name__ == '__main__':
    main()
