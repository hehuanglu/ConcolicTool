"""Exercise selection/refusal against the real saved matrix without launching Java."""
import argparse
import json
from pathlib import Path
import sys
import uuid
import run_m0 as h


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    out = args.output.resolve()
    if out.parent != h.ROOT / 'acceptance/runs':
        parser.error('Use a new direct child of acceptance/runs')
    out.mkdir()
    build = h.ROOT / 'acceptance/runs/m2-emission-final-20260927'
    matrix = h.ROOT / 'acceptance/runs/m2-emission-profile-20260927'
    cases = [
        ('full', [], 0, 176),
        ('first', ['--first-repeat'], 0, 88),
        ('queue', ['--select', 'queue-*', '--first-repeat'], 0, 4),
        ('union', ['--select', 'primitive-basic-*', '--select', 'queue-BRANCH-value-*'], 0, 4),
        ('unmatched', ['--select', 'DOES_NOT_EXIST'], 1, None),
        ('empty-intersection', ['--select', 'queue-*-2', '--first-repeat'], 1, None),
    ]
    checks = []
    for label, flags, code, count in cases:
        target = h.ROOT / 'acceptance/runs' / ('workflow-planning-' + label + '-' + uuid.uuid4().hex[:10])
        receipt = h.command([sys.executable, '-B', h.ROOT / 'acceptance/harness/run_m2_profile.py',
            build, matrix, target, '--plan-only', *flags], h.ROOT, out / label, 30)
        ok = receipt['exitCode'] == code and not receipt['timedOut'] and not receipt['interrupted']
        if count is not None:
            summary = json.loads((target / 'summary.json').read_text())
            plan = json.loads((target / 'plan.json').read_text())
            ok = ok and len(plan) == count and summary['plannedRuns'] == count
            ok = ok and summary['executedRuns'] == 0 and summary['verdict'] == 'PLAN_ONLY_NOT_EXECUTED'
            ok = ok and not list(target.glob('cli-*/receipt.json'))
        checks.append(dict(label=label, passed=bool(ok), output=str(target)))
    h.write(out / 'summary.json', dict(checks=checks, harnessSha256=h.sha(Path(__file__)),
        scope='Planning/selection only; real historical fixture matrix; no Java execution'))
    print(json.dumps(checks))
    return 0 if all(c['passed'] for c in checks) else 1


if __name__ == '__main__':
    sys.exit(main())
