#!/usr/bin/env python3
"""Read-only evidence checks; snapshot is the sole exclusive-create operation."""
import argparse
import hashlib
import json
import re
import sys
from pathlib import Path

STAGES = {
    'process': ('log',), 'solver': ('constraints', 'model'),
    'materialization': ('values',), 'driver': ('driver', 'trace'),
    'oracle': ('review', 'replay'),
}
STATUSES = {'PASS', 'FAIL', 'PARTIAL', 'UNSUPPORTED', 'NOT_RUN'}
PINNED = ('source', 'config', 'toolchain', 'oracleSpec')
CANONICAL = ('cfg', 'paths', 'constraints', 'model', 'driver', 'result')
MARKERS = ('HỆ THỐNG CRASH', 'Lỗi ép kiểu dữ liệu từ Z3',
           'Compilation failed', 'Exception in thread',
           'Lỗi nghiêm trọng làm dừng quá trình Test', 'Invalid array format')


class Invalid(ValueError):
    pass


def require(condition, code):
    if not condition:
        raise Invalid(code)


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def load(path):
    def pairs(items):
        result = {}
        for key, value in items:
            require(key not in result, 'DUPLICATE_JSON_KEY:' + key)
            result[key] = value
        return result

    def reject(value):
        raise Invalid('NONFINITE_JSON:' + value)

    return json.loads(path.read_text(encoding='utf-8'), object_pairs_hook=pairs,
                      parse_constant=reject)


def obj(value, code):
    require(isinstance(value, dict), code)
    return value


def nonempty(value):
    return isinstance(value, str) and bool(value.strip())


def reject_symlinks(path):
    for component in (path.absolute(), *path.absolute().parents):
        require(not component.is_symlink(), 'SYMLINK_PATH:' + str(component))


def safe_file(root, name):
    reject_symlinks(root)
    require(nonempty(name), 'INVALID_ARTIFACT_PATH')
    p = Path(name)
    require(not p.is_absolute() and '..' not in p.parts and '\\' not in name,
            'UNSAFE_ARTIFACT_PATH:' + name)
    current = root
    for part in p.parts:
        current = current / part
        require(not current.is_symlink(), 'SYMLINK_ARTIFACT:' + name)
    require(current.is_file(), 'MISSING_ARTIFACT:' + name)
    require(current.resolve().is_relative_to(root.resolve()), 'ARTIFACT_ESCAPE')
    return current


def markers(text):
    return [{'line': i, 'marker': m} for i, line in enumerate(text.splitlines(), 1)
            for m in MARKERS if m in line]


def validate(path):
    reject_symlinks(path)
    m = obj(load(path), 'MANIFEST_NOT_OBJECT')
    require(type(m.get('schemaVersion')) is int and m['schemaVersion'] == 1,
            'UNSUPPORTED_SCHEMA')
    require(nonempty(m.get('runId')) and nonempty(m.get('caseId')), 'MISSING_ID')
    stages = obj(m.get('stages'), 'MISSING_STAGES')
    require(set(stages) == set(STAGES), 'STAGE_SET_MISMATCH')
    require(all(isinstance(v, str) and v in STATUSES for v in stages.values()),
            'INVALID_STAGE_STATUS')
    artifacts = obj(m.get('artifacts'), 'MISSING_ARTIFACTS')
    required = set(PINNED) | {'log'}
    for stage, roles in STAGES.items():
        if stages[stage] == 'PASS':
            required.update(roles)
    require(required <= set(artifacts), 'MISSING_REQUIRED_ROLES:' +
            ','.join(sorted(required - set(artifacts))))
    paths, used = {}, set()
    for role, value in artifacts.items():
        a = obj(value, 'INVALID_ARTIFACT:' + role)
        require(a.get('runId') == m['runId'], 'STALE_RUN_ID:' + role)
        require(isinstance(a.get('sha256'), str) and
                re.fullmatch(r'[0-9a-f]{64}', a['sha256']), 'INVALID_HASH:' + role)
        p = safe_file(path.parent, a.get('path'))
        require(p.resolve() not in used, 'REUSED_ARTIFACT_FILE:' + role)
        used.add(p.resolve())
        require(digest(p) == a['sha256'], 'HASH_MISMATCH:' + role)
        require(p.stat().st_size > 0, 'EMPTY_ARTIFACT:' + role)
        paths[role] = p
    observed = markers(paths['log'].read_text(encoding='utf-8', errors='replace'))
    complete = all(v == 'PASS' for v in stages.values())
    require(not (complete and observed), 'INTERNAL_ERROR_WITH_PASS')
    if stages['oracle'] == 'PASS':
        review = obj(load(paths['review']), 'INVALID_REVIEW')
        require(all(nonempty(review.get(k)) for k in ('quote', 'location', 'timestamp')),
                'MISSING_ORACLE_REVIEW_REFERENCE')
        oracle_hash = artifacts['oracleSpec']['sha256']
        require(review.get('oracleSha256') == oracle_hash, 'REVIEW_ORACLE_MISMATCH')
        replay = obj(load(paths['replay']), 'INVALID_REPLAY')
        expected = {'runId': m['runId'], 'caseId': m['caseId'], 'verdict': 'PASS',
                    'sourceSha256': artifacts['source']['sha256'],
                    'oracleSha256': oracle_hash}
        require(all(replay.get(k) == v for k, v in expected.items()),
                'REPLAY_PROVENANCE_OR_VERDICT_MISMATCH')
    return {'check': 'bundle', 'verdict': 'CONSISTENT_NOT_CERTIFIED' if complete else 'INCOMPLETE',
            'manifest': str(path.resolve()), 'manifestSha256': digest(path),
            'runId': m['runId'], 'caseId': m['caseId'], 'stages': stages,
            'hashes': {r: v['sha256'] for r, v in artifacts.items()},
            'observedMarkers': observed, 'semanticCorrectness': 'NOT_CERTIFIED'}, 0 if complete else 2


def inventory(root):
    require(root.exists() and not root.is_symlink(), 'INVALID_PROTECTED_ROOT')
    paths = sorted(root.rglob('*')) if root.is_dir() else [root]
    entries = {}
    for p in paths:
        require(not p.is_symlink(), 'SYMLINK_IN_BASELINE:' + str(p))
        if p.is_file():
            key = p.relative_to(root).as_posix() if root.is_dir() else p.name
            entries[key] = digest(p)
        else:
            require(p.is_dir(), 'NONREGULAR_FILE:' + str(p))
    require(bool(entries), 'EMPTY_BASELINE')
    return {'schemaVersion': 1, 'root': str(root.resolve()), 'files': entries}


def snapshot(root, output):
    data = inventory(root)
    require(not output.resolve().is_relative_to(root.resolve()), 'SNAPSHOT_INSIDE_BASELINE')
    with output.open('x', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')
    return {'check': 'snapshot', 'verdict': 'CAPTURED', 'output': str(output.resolve()),
            'sha256': digest(output), 'files': len(data['files'])}, 0


def verify(root, before):
    saved = obj(load(before), 'INVALID_SNAPSHOT')
    current = inventory(root)
    require(saved == current, 'BASELINE_CHANGED_OR_SNAPSHOT_INVALID')
    return {'check': 'baseline', 'verdict': 'UNCHANGED', 'files': len(current['files']),
            'snapshotSha256': digest(before)}, 0


def compare(paths):
    require(len(paths) >= 2, 'NEED_TWO_RUNS')
    results = []
    for path in paths:
        result, code = validate(path)
        if code == 2:
            return {'check': 'comparison', 'verdict': 'INCOMPLETE',
                    'reason': 'INCOMPLETE_COMPARISON_RUN', 'run': result}, 2
        require(set(CANONICAL) <= set(result['hashes']), 'MISSING_CANONICAL_ROLES')
        results.append(result)
    require(len({r['runId'] for r in results}) == len(results), 'DUPLICATE_RUN_ID')
    first = results[0]
    for r in results[1:]:
        require(r['caseId'] == first['caseId'] and
                all(r['hashes'][k] == first['hashes'][k] for k in PINNED),
                'COMPARISON_CONTEXT_MISMATCH')
        require(all(r['hashes'][k] == first['hashes'][k] for k in CANONICAL),
                'CANONICAL_DIFFERENCE')
    return {'check': 'comparison', 'verdict': 'MATCH_NOT_CERTIFIED',
            'runs': results, 'freshProcessExecution': 'NOT_VERIFIED'}, 0


def legacy(root):
    require(root.is_dir() and not root.is_symlink(), 'INVALID_LEGACY_ROOT')
    statuses = sorted(root.rglob('status.json'))
    require(bool(statuses), 'NO_LEGACY_CASES')
    cases = []
    for p in statuses:
        safe_file(root, p.relative_to(root).as_posix())
        status = obj(load(p), 'INVALID_LEGACY_STATUS')
        require(nonempty(status.get('caseId')) and nonempty(status.get('status')),
                'INVALID_LEGACY_STATUS')
        log = safe_file(root, (p.parent / 'run-log.txt').relative_to(root).as_posix())
        text = log.read_text(encoding='utf-8', errors='replace')
        require(bool(text.strip()), 'EMPTY_LEGACY_LOG')
        cases.append({'caseId': status['caseId'], 'declaredStatus': status['status'],
                      'statusFile': str(p.resolve()), 'statusSha256': digest(p),
                      'logFile': str(log.resolve()), 'logSha256': digest(log),
                      'observedMarkers': markers(text),
                      'resultLines': [{'line': i, 'text': l} for i, l in enumerate(text.splitlines(), 1)
                                      if l.startswith('CORPUS_RESULT=')]})
    return {'check': 'legacy', 'verdict': 'LEGACY_INCOMPLETE', 'cases': cases,
            'semanticCorrectness': 'NOT_CERTIFIED', 'freshness': 'NOT_VERIFIED'}, 2


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='command', required=True)
    for name in ('validate', 'legacy-audit'):
        sub.add_parser(name).add_argument('path', type=Path)
    p = sub.add_parser('snapshot')
    p.add_argument('root', type=Path)
    p.add_argument('--output', type=Path, required=True)
    p = sub.add_parser('verify')
    p.add_argument('root', type=Path)
    p.add_argument('before', type=Path)
    sub.add_parser('compare').add_argument('paths', type=Path, nargs='+')
    args = parser.parse_args()
    try:
        if args.command == 'validate':
            result, code = validate(args.path)
        elif args.command == 'legacy-audit':
            result, code = legacy(args.path)
        elif args.command == 'snapshot':
            result, code = snapshot(args.root, args.output)
        elif args.command == 'verify':
            result, code = verify(args.root, args.before)
        else:
            result, code = compare(args.paths)
    except (Invalid, OSError, ValueError, TypeError, RecursionError) as exc:
        result, code = {'check': args.command, 'verdict': 'INVALID',
                        'error': str(exc), 'errorType': type(exc).__name__}, 1
    print(json.dumps(result, ensure_ascii=False, indent=2, allow_nan=False))
    return code


if __name__ == '__main__':
    sys.exit(main())
