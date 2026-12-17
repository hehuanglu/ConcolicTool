"""Fresh continuation commands; session argument is never inferred from old runs."""
import argparse
import json
from pathlib import Path
import shutil
import sys
import change_session as c
import run_m0 as h

def build(session, label, tests, timeout):
    if not label or Path(label).name != label or label in {'.','..'} or '\\' in label:
        raise ValueError('Label must be one path component')
    out = session / label
    out.mkdir()
    target = out / 'build'
    shutil.copytree(h.ROOT / 'finaltool/src', target / 'src')
    shutil.copyfile(h.ROOT / 'finaltool/pom.xml', target / 'pom.xml')
    raw = out / 'raw-replays'
    raw.mkdir()
    argv = ['mvn', '-o', '-f', str(target / 'pom.xml'),
            '-Dmaven.repo.local=' + str(session / 'dependency-cache'),
            '-Djcat.corpus=' + str(h.ROOT / 'corpus'),
            '-Djcat.native=' + str(h.ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'),
            '-Djcat.checkpoint.evidence=' + str(raw)]
    if tests != 'FULL':
        argv += ['-Dtest=' + tests]
    argv += ['test', 'dependency:build-classpath', '-Dmdep.outputFile=' + str(out / 'classpath.txt')]
    names = [str(p.relative_to(h.ROOT)) for p in target.rglob('*') if p.is_file()]
    names += ['acceptance/harness/nl_session.py']
    report, code = c.run(h.ROOT, str((session / (label + '-capture')).relative_to(h.ROOT)), names, argv, timeout)
    shutil.copytree(session / (label + '-capture') / 'process', out / 'tests')
    h.write(out / 'test-receipt-provenance.json', dict(kind='EXACT_COPY_OF_CAPTURE_NOT_ADDITIONAL_RUN',
            original=str(session / (label + '-capture') / 'process'),
            receiptSha256=h.sha(out / 'tests/receipt.json')))
    h.write(out / 'source-hashes.json', {str(p.relative_to(target)): h.sha(p)
                                       for p in (target / 'src').rglob('*') if p.is_file()})
    print(json.dumps(dict(label=label, capture=report['status'], exitCode=code)), flush=True)
    return code

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--session', type=Path, required=True)
    parser.add_argument('--label', required=True)
    parser.add_argument('--tests', default='FULL')
    parser.add_argument('--timeout', type=float, default=3600)
    args = parser.parse_args()
    session = args.session.resolve()
    if not session.is_relative_to(h.ROOT / 'acceptance/runs') or not (session / 'protected-before.json').is_file():
        parser.error('Explicit initialized continuation session required')
    sys.exit(build(session, args.label, args.tests, args.timeout))
