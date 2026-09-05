#!/usr/bin/env python3
"""Black-box CLI regression tests; retain synthetic inputs and execution receipts."""
import argparse
import hashlib
import json
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path


def write(path, value):
    path.write_text(value if isinstance(value, str) else json.dumps(value, indent=2),
                    encoding='utf-8')


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def fixture(root, run='run-1'):
    root.mkdir()
    content = {
        'source': 'class Example { static int value() { return 1; } }',
        'config': {'seed': 0, 'maxPaths': 1},
        'toolchain': {'kind': 'synthetic-validator-test', 'notAnEngineRun': True},
        'oracleSpec': {'expectedReturn': 1, 'fixtureOnly': True},
        'log': 'synthetic execution receipt: process exit=0\n',
        'constraints': '(= result 1)', 'model': {'result': 1},
        'values': {'result': {'type': 'int', 'value': 1}},
        'driver': 'class Driver {}', 'trace': 'synthetic trace: value=1\n',
        'cfg': {'nodes': ['entry', 'return', 'exit']},
        'paths': [['entry', 'return', 'exit']], 'result': {'value': 1},
    }
    for role, value in content.items():
        write(root / (role + '.txt'), value)
    oracle_hash = sha(root / 'oracleSpec.txt')
    write(root / 'review.txt', {'quote': 'SYNTHETIC TEST ONLY: approve oracle',
          'location': 'synthetic-fixture:1', 'timestamp': '2000-01-01T00:00:00Z',
          'oracleSha256': oracle_hash})
    write(root / 'replay.txt', {'runId': run, 'caseId': 'synthetic', 'verdict': 'PASS',
          'sourceSha256': sha(root / 'source.txt'), 'oracleSha256': oracle_hash})
    roles = list(content) + ['review', 'replay']
    m = {'schemaVersion': 1, 'runId': run, 'caseId': 'synthetic',
         'stages': {s: 'PASS' for s in ('process', 'solver', 'materialization', 'driver', 'oracle')},
         'artifacts': {r: {'path': r + '.txt', 'sha256': sha(root / (r + '.txt')),
                          'runId': run} for r in roles}}
    write(root / 'manifest.json', m)
    return m


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--output', type=Path, required=True)
    args = p.parse_args()
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    script = Path(__file__).with_name('evidence.py').resolve()
    base = out / 'valid'
    fixture(base)
    tests = []

    def check(name, argv, code, token):
        command = [sys.executable, '-B', str(script)] + [str(a) for a in argv]
        proc = subprocess.run(command, capture_output=True, text=True, timeout=20)
        passed = proc.returncode == code and token in proc.stdout
        receipt = {'name': name, 'command': command, 'expectedExit': code,
                   'expectedToken': token, 'exitCode': proc.returncode,
                   'stdout': proc.stdout, 'stderr': proc.stderr, 'passed': passed,
                   'timestamp': datetime.now(timezone.utc).isoformat()}
        write(out / (f'{len(tests):02d}-' + name + '.json'), receipt)
        tests.append({'name': name, 'passed': passed})
        print(('PASS ' if passed else 'FAIL ') + name, flush=True)

    def variant(name, mutate):
        root = out / name
        shutil.copytree(base, root)
        m = json.loads((root / 'manifest.json').read_text())
        mutate(root, m)
        write(root / 'manifest.json', m)
        return root / 'manifest.json'

    def change_file(root, m, role, value):
        write(root / (role + '.txt'), value)
        m['artifacts'][role]['sha256'] = sha(root / (role + '.txt'))

    check('valid-contract', ['validate', base / 'manifest.json'], 0, 'CONSISTENT_NOT_CERTIFIED')
    scenarios = [
        ('tampered-content', lambda r, m: write(r / 'model.txt', 'tampered'), 'HASH_MISMATCH'),
        ('missing-artifact', lambda r, m: (r / 'driver.txt').unlink(), 'MISSING_ARTIFACT'),
        ('missing-role', lambda r, m: m['artifacts'].pop('values'), 'MISSING_REQUIRED_ROLES'),
        ('stale-run', lambda r, m: m['artifacts']['trace'].update(runId='old-run'), 'STALE_RUN_ID'),
        ('absolute-path', lambda r, m: m['artifacts']['log'].update(path=str(r / 'log.txt')), 'UNSAFE_ARTIFACT_PATH'),
        ('traversal', lambda r, m: m['artifacts']['log'].update(path='../valid/log.txt'), 'UNSAFE_ARTIFACT_PATH'),
        ('backslash', lambda r, m: m['artifacts']['log'].update(path='sub\\log.txt'), 'UNSAFE_ARTIFACT_PATH'),
        ('symlink-file', lambda r, m: ((r / 'log.txt').unlink(), (r / 'log.txt').symlink_to(base / 'log.txt')), 'SYMLINK_ARTIFACT'),
        ('empty-log', lambda r, m: change_file(r, m, 'log', ''), 'EMPTY_ARTIFACT'),
        ('bad-schema', lambda r, m: m.update(schemaVersion=True), 'UNSUPPORTED_SCHEMA'),
        ('bad-stages', lambda r, m: m.update(stages=[]), 'MISSING_STAGES'),
        ('missing-stage', lambda r, m: m['stages'].pop('oracle'), 'STAGE_SET_MISMATCH'),
        ('unknown-status', lambda r, m: m['stages'].update(oracle='success'), 'INVALID_STAGE_STATUS'),
        ('invalid-artifact-object', lambda r, m: m['artifacts'].update(log=[]), 'INVALID_ARTIFACT'),
        ('bad-hash', lambda r, m: m['artifacts']['log'].update(sha256='x'), 'INVALID_HASH'),
        ('shared-file', lambda r, m: m['artifacts'].update(result=dict(m['artifacts']['model'])), 'REUSED_ARTIFACT_FILE'),
        ('caught-error-pass', lambda r, m: change_file(r, m, 'log', 'Lỗi ép kiểu dữ liệu từ Z3\nCORPUS_RESULT=[null]\n'), 'INTERNAL_ERROR_WITH_PASS'),
        ('review-missing-quote', lambda r, m: change_file(r, m, 'review', {}), 'MISSING_ORACLE_REVIEW_REFERENCE'),
        ('review-wrong-oracle', lambda r, m: change_file(r, m, 'review', {'quote':'synthetic','location':'fixture:1','timestamp':'test','oracleSha256':'0'*64}), 'REVIEW_ORACLE_MISMATCH'),
        ('replay-wrong-run', lambda r, m: change_file(r, m, 'replay', {'runId':'stale'}), 'REPLAY_PROVENANCE_OR_VERDICT_MISMATCH'),
    ]
    for name, mutation, token in scenarios:
        check(name, ['validate', variant(name, mutation)], 1, token)
    partial = variant('partial', lambda r, m: m['stages'].update(solver='PARTIAL', materialization='NOT_RUN', driver='NOT_RUN', oracle='NOT_RUN'))
    check('partial-is-not-pass', ['validate', partial], 2, 'INCOMPLETE')
    malformed = out / 'malformed.json'
    write(malformed, '{')
    check('malformed-json', ['validate', malformed], 1, 'INVALID')
    write(out / 'duplicate.json', '{"schemaVersion":1,"schemaVersion":1}')
    check('duplicate-json', ['validate', out / 'duplicate.json'], 1, 'DUPLICATE_JSON_KEY')
    write(out / 'nonfinite.json', '{"schemaVersion":NaN}')
    check('nonfinite-json', ['validate', out / 'nonfinite.json'], 1, 'NONFINITE_JSON')
    linked = out / 'linked-bundle'
    linked.symlink_to(base, target_is_directory=True)
    check('symlink-bundle', ['validate', linked / 'manifest.json'], 1, 'SYMLINK')
    second = out / 'second'
    fixture(second, 'run-2')
    check('matching-runs', ['compare', base / 'manifest.json', second / 'manifest.json'], 0, 'MATCH_NOT_CERTIFIED')
    check('same-run-twice', ['compare', base / 'manifest.json', base / 'manifest.json'], 1, 'DUPLICATE_RUN_ID')
    check('one-run-only', ['compare', base / 'manifest.json'], 1, 'NEED_TWO_RUNS')
    check('partial-comparison', ['compare', base / 'manifest.json', partial], 2, 'INCOMPLETE')
    m = json.loads((second / 'manifest.json').read_text())
    change_file(second, m, 'result', {'value': 2})
    write(second / 'manifest.json', m)
    check('semantic-difference', ['compare', base / 'manifest.json', second / 'manifest.json'], 1, 'CANONICAL_DIFFERENCE')
    change_file(second, m, 'config', {'seed': 1})
    write(second / 'manifest.json', m)
    check('context-difference', ['compare', base / 'manifest.json', second / 'manifest.json'], 1, 'COMPARISON_CONTEXT_MISMATCH')
    protected = out / 'protected'
    protected.mkdir()
    write(protected / '.hidden', 'original')
    before = out / 'before.json'
    check('snapshot', ['snapshot', protected, '--output', before], 0, 'CAPTURED')
    check('baseline-unchanged', ['verify', protected, before], 0, 'UNCHANGED')
    check('refuse-overwrite', ['snapshot', protected, '--output', before], 1, 'FileExistsError')
    check('refuse-self-snapshot', ['snapshot', protected, '--output', protected / 'snapshot.json'], 1, 'SNAPSHOT_INSIDE_BASELINE')
    write(protected / '.hidden', 'modified')
    check('baseline-modified', ['verify', protected, before], 1, 'BASELINE_CHANGED')
    write(protected / '.hidden', 'original')
    write(protected / 'extra', 'added')
    check('baseline-added', ['verify', protected, before], 1, 'BASELINE_CHANGED')
    (protected / 'extra').unlink()
    (protected / '.hidden').unlink()
    write(protected / 'other', 'original')
    check('baseline-deleted', ['verify', protected, before], 1, 'BASELINE_CHANGED')
    legacy = out / 'legacy'
    legacy.mkdir()
    check('empty-legacy', ['legacy-audit', legacy], 1, 'NO_LEGACY_CASES')
    write(legacy / 'status.json', {'caseId':'synthetic-legacy','status':'success'})
    check('missing-legacy-log', ['legacy-audit', legacy], 1, 'MISSING_ARTIFACT')
    write(legacy / 'run-log.txt', 'Lỗi ép kiểu dữ liệu từ Z3\nCORPUS_RESULT=[null]\n')
    check('legacy-caught-error', ['legacy-audit', legacy], 2, 'Lỗi ép kiểu dữ liệu từ Z3')
    summary = {'syntheticTestsOnly': True, 'scriptSha256': sha(script),
               'testScriptSha256': sha(Path(__file__)), 'tests': tests,
               'passed': sum(t['passed'] for t in tests), 'total': len(tests)}
    write(out / 'summary.json', summary)
    return 0 if summary['passed'] == summary['total'] else 1


if __name__ == '__main__':
    sys.exit(main())
