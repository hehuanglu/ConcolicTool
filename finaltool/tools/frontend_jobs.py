"""Upload discovery, queued runs and results for a local frontend session."""
import base64
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import re
import sys
import threading
import uuid

import local_runtime
from local_runtime import ROOT, TOOLS


class Frontend:
    def __init__(self, session, classpath, native):
        self.session, self.classpath, self.native = session, classpath, native
        self.catalog = local_runtime.discovery(classpath, session / 'algorithm-discovery')
        self.uploads, self.jobs = {}, {}
        self.lock = threading.Lock()
        self.executor = ThreadPoolExecutor(max_workers=1)
        self.slots = threading.BoundedSemaphore(4)

    def upload(self, data):
        filename, content = data.get('filename'), data.get('content')
        if not isinstance(filename, str) or not re.fullmatch(r'[A-Za-z_$][A-Za-z0-9_$]*\.java', filename):
            raise ValueError('Tên file phải là tên class Java + .java, không có thư mục.')
        if not isinstance(content, str) or not content.strip():
            raise ValueError('File Java rỗng.')
        raw = content.encode('utf-8')
        if len(raw) > 1048576:
            raise ValueError('File vượt giới hạn 1 MiB.')
        identity = uuid.uuid4().hex
        folder = self.session / ('upload-' + identity)
        uploaded = folder / 'upload' / filename
        uploaded.parent.mkdir(parents=True)
        uploaded.write_bytes(raw)
        project = folder / 'project'
        receipt = local_runtime.command(['java', '-cp', self.classpath, 'jcat.frontend.UploadMethods',
                                     str(uploaded), str(project)], folder / 'discovery', ROOT, 30)
        methods, diagnostics = [], []
        for line in (folder / 'discovery/stdout.txt').read_text().splitlines():
            fields = line.split('\t')
            if fields[0] == 'METHOD' and len(fields) == 4:
                signature, label, limitation = [base64.b64decode(x).decode('utf-8') for x in fields[1:]]
                methods.append(dict(signature=signature, label=label, limitation=limitation))
            elif fields[0] == 'DIAGNOSTIC' and len(fields) == 2:
                diagnostic = base64.b64decode(fields[1]).decode('utf-8')
                if diagnostic not in diagnostics:
                    diagnostics.append(diagnostic)
        if receipt['exitCode'] != 0:
            detail = (folder / 'discovery/stderr.txt').read_text()
            raise ValueError('Không parse được file Java: ' + '; '.join(diagnostics) + '\n' + detail[:8000])
        entry = dict(id=identity, filename=filename, sha256=hashlib.sha256(raw).hexdigest(),
                     sourcePath=str(uploaded), methods=methods, diagnostics=diagnostics)
        local_runtime.write_json(folder / 'upload.json', entry)
        with self.lock:
            self.uploads[identity] = (entry, project)
        return entry

    def submit(self, data):
        with self.lock:
            uploaded = self.uploads.get(data.get('uploadId'))
        if uploaded is None:
            raise ValueError('File upload không tồn tại; chọn lại file.')
        entry, project = uploaded
        method, mode = data.get('method'), data.get('coverage')
        requested = data.get('exploration', self.catalog['default'])
        algorithm = local_runtime.validate_algorithm(self.catalog, requested if requested is not None else '')
        if method not in {m['signature'] for m in entry['methods']}:
            raise ValueError('Method không thuộc file upload.')
        selected = next(m for m in entry['methods'] if m['signature'] == method)
        if selected['limitation']:
            raise ValueError('Method chưa thể chạy: ' + selected['limitation'])
        if mode not in ('BRANCH', 'MCDC'):
            raise ValueError('Loại test phải là BRANCH hoặc MCDC.')
        if not self.slots.acquire(blocking=False):
            raise ValueError('Có 4 lượt chạy đang chờ; đợi kết quả rồi thử lại.')
        identity = uuid.uuid4().hex
        folder = project.parent / ('run-' + identity)
        folder.mkdir()
        job = dict(id=identity, status='QUEUED', outputPath=str(folder / 'report'),
                   uploadId=entry['id'], method=method, coverage=mode, exploration=algorithm)
        local_runtime.write_json(folder / 'request.json', job)
        with self.lock:
            self.jobs[identity] = job
        self.executor.submit(self.execute, identity, project, folder)
        return dict(id=identity)

    def execute(self, identity, project, folder):
        with self.lock:
            self.jobs[identity]['status'] = 'RUNNING'
            job = dict(self.jobs[identity])
        updates = {}
        try:
            receipt = local_runtime.command([sys.executable, '-B', str(TOOLS / 'run_report.py'),
                '--project', str(project), '--method', job['method'], '--coverage', job['coverage'],
                '--native', str(self.native), '--output', job['outputPath'],
                '--exploration', job['exploration'], '--classpath', self.classpath], folder / 'workflow', ROOT, 480)
            path = folder / 'report/report.json'
            report = json.loads(path.read_text()) if path.is_file() else None
            updates = dict(status='DONE' if receipt['exitCode'] == 0 and report else 'FAILED', report=report,
                           error='' if report else 'Báo cáo chưa được tạo. Kiểm tra workflow/stdout.txt và stderr.txt.')
        except Exception as failure:
            updates = dict(status='FAILED', error=str(failure), report=None)
        finally:
            with self.lock:
                self.jobs[identity].update(updates)
                final = dict(self.jobs[identity])
            local_runtime.write_json(folder / 'job.json', final)
            self.slots.release()

    def get_job(self, identity):
        with self.lock:
            job = self.jobs.get(identity)
            if job is None:
                raise ValueError('Lượt chạy không tồn tại.')
            return dict(job)
