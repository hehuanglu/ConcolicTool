"""Record read-only checks and isolated negative controls for the plan cache."""
import datetime
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
CACHE = ROOT / 'references/cache/2026-09-03-v3'
CHECKER = ROOT / 'tools/cache_plan_references.py'
checks = []


def run(label, command, expected=0):
    result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True)
    checks.append(dict(label=label, command=[str(x) for x in command], expected_exit=expected,
                       exit_code=result.returncode, stdout=result.stdout, stderr=result.stderr,
                       passed=result.returncode == expected))


run('cache integrity', [sys.executable, '-B', CHECKER, 'verify', CACHE])
for target, snapshot in [('corpus', 'baseline'), ('spike-results', 'spike'), ('CORPUS_MANIFEST.md', 'manifest')]:
    run('protected ' + target, [sys.executable, '-B', ROOT / 'skills/jcat-evidence-validation/scripts/evidence.py',
        'verify', ROOT / target, ROOT / f'skill-validation/jcat-evidence-validation/{snapshot}-before.json'])
with tempfile.TemporaryDirectory(prefix='jcat-cache-check-') as temp:
    path = Path(temp)
    data = b'fixture'
    record = dict(file='fixture.txt', status='FETCHED', bytes=len(data), sha256=hashlib.sha256(data).hexdigest())
    (path / 'manifest.json').write_text(json.dumps(dict(sources=[record])))
    (path / 'fixture.txt').write_bytes(data)
    run('valid synthetic fixture', [sys.executable, '-B', CHECKER, 'verify', path])
    (path / 'fixture.txt').write_bytes(b'changed')
    run('reject tamper', [sys.executable, '-B', CHECKER, 'verify', path], 1)
    (path / 'fixture.txt').unlink()
    run('reject missing', [sys.executable, '-B', CHECKER, 'verify', path], 1)
    (path / 'manifest.json').write_text('{"sources": []}')
    run('reject empty', [sys.executable, '-B', CHECKER, 'verify', path], 1)
    run('reject overwrite', [sys.executable, '-B', CHECKER, 'fetch', path], 1)
files = [CHECKER, Path(__file__), ROOT / 'original-tool/core-engine/cfg/pom.xml']
files += list((ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin').glob('*.dylib'))
files += list((ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin').glob('*.jar'))
report = dict(timestamp_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(), checks=checks,
              files=[dict(path=str(p.relative_to(ROOT)), sha256=hashlib.sha256(p.read_bytes()).hexdigest()) for p in files],
              semantic_status='NOT_CERTIFIED', engine_run=False)
output = ROOT / sys.argv[1]
with output.open('x') as stream:
    json.dump(report, stream, indent=2)
    stream.write('\n')
print(json.dumps(dict(passed=sum(c['passed'] for c in checks), total=len(checks), report=str(output))))
sys.exit(0 if all(c['passed'] for c in checks) else 1)
