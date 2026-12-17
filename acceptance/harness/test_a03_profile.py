"""Negative controls for the A03 checker on disposable profile copies; no Java."""
import argparse
import copy
import json
from pathlib import Path
import sys
import run_m0 as h


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--profile', type=Path,
                        default=h.ROOT / 'acceptance/profiles/m2-a03-candidate-v1.json')
    args = parser.parse_args()
    out = args.output.resolve()
    if out.parent != h.ROOT / 'acceptance/runs':
        parser.error('Use a new direct child of acceptance/runs')
    out.mkdir()
    profile_path = args.profile.resolve()
    original = json.loads(profile_path.read_text())
    run = h.ROOT / 'acceptance/runs/m2-emission-profile-20260927'
    controls = [('unchanged', None, 0),
                ('source-hash', lambda d: d['sourceHashes'].update({d['cases'][0]['source']: '0' * 64}), 1),
                ('base-oracle', lambda d: d.update(baseOracleSha256='0' * 64), 1),
                ('base-approval', lambda d: d.update(baseApprovalSha256='0' * 64), 1),
                ('approval-forged', lambda d: d.update(reviewStatus='APPROVED'), 1),
                ('bound-changed', lambda d: d.update(loopBound=4), 1),
                ('no-goldens', lambda d: d.update(cases=[]), 1),
                ('empty-contract', lambda d: d['cases'][0].update(nodes=[], connections=[]), 1),
                ('duplicate-golden', lambda d: d['cases'].append(copy.deepcopy(d['cases'][0])), 1),
                ('node-anchor', lambda d: d['cases'][0]['nodes'][0].update(contains='NONEXISTENT_SOURCE'), 1),
                ('switch-default', lambda d: d['cases'][0]['nodes'][0].update(outgoing=['CASE', 'CASE']), 1),
                ('continue-target', lambda d: d['cases'][4]['connections'][0].update(toKind='LOOP'), 1),
                ('probe-missing', lambda d: d['cases'][1]['measuredPredicates'].append('NOT_A_JAVA_PREDICATE'), 1),
                ('constant-rewritten', lambda d: d['cases'][9].update(excludedConstantSites=0), 1),
                ('exception-edge', lambda d: d['cases'][8].update(minThrowEdges=999), 1)]
    if any(c['id'] == 'switch-fall-through' for c in original['cases']):
        def case(value, name):
            return next(c for c in value['cases'] if c['id'] == name)
        controls.extend([
            ('fall-through-skipped', lambda d: case(d, 'switch-fall-through')['connections'][0].update(toExact='default:'), 1),
            ('grouped-label-skipped', lambda d: case(d, 'switch-grouped-labels')['connections'][0].update(toExact='default:'), 1),
            ('no-default-forged', lambda d: case(d, 'switch-no-default')['nodes'][0].update(outgoing=['CASE', 'DEFAULT']), 1),
            ('continue-inner-loop', lambda d: case(d, 'labeled-continue-outer')['connections'][0].update(toContains='while(j<2)'), 1),
            ('while-condition-skipped', lambda d: case(d, 'nested-while-condition')['connections'][0].update(toExact='r+=i;'), 1),
            ('do-condition-skipped', lambda d: case(d, 'nested-do-condition')['connections'][0].update(toExact='i++;'), 1),
            ('for-update-skipped', lambda d: case(d, 'nested-for-condition')['connections'][0].update(toExact='r+=i;'), 1)])
    checks = []
    for label, mutate, expected in controls:
        value = copy.deepcopy(original)
        if mutate:
            mutate(value)
        candidate = out / (label + '.json')
        h.write(candidate, value)
        receipt = h.command([sys.executable, '-B', h.ROOT / 'acceptance/harness/validate_a03_profile.py',
                            candidate, run, out / (label + '-result.json')],
                            h.ROOT, out / label, 30)
        checks.append(dict(label=label, expectedExit=expected, actualExit=receipt['exitCode'],
                           passed=receipt['exitCode'] == expected and not receipt['timedOut']))
    h.write(out / 'summary.json', dict(checks=checks, checkerSha256=h.sha(h.ROOT / 'acceptance/harness/validate_a03_profile.py'),
        profileSha256=h.sha(profile_path), scope='Checker controls only; no Java/oracle approval'))
    print(json.dumps(checks))
    return 0 if all(c['passed'] for c in checks) else 1


if __name__ == '__main__':
    sys.exit(main())
