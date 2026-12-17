"""Report scoped repeatability without claiming complete milestone evidence."""
import hashlib
import json
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

run = Path(sys.argv[1]).resolve()
report = Path(sys.argv[2]).resolve()
cases = ['primitive-basic', 'primitive-overflow', 'ternary-return', 'logical-assignment']
extra = sys.argv[3:]
# A focused fixture run can use the same checker without inventing corpus aliases.
if extra[:1] == ['--only']:
    cases = extra[1:]
else:
    cases += extra
if not cases:
    raise ValueError('At least one comparison case is required')
patterns = ['producer-exploration.json','directed-events.jsonl','directed-goals.json','structured-ir.txt', 'queries.txt', 'result.txt', 'method.txt', 'run-status.json', 'run-status-canonical.json',
            'cfg-*.txt', 'coverage-config.txt', 'mcdc-witnesses.txt', 'input-*/cfg-edge-trace.txt',
            'instrumented-source/**/*.java', 'instrumented-source/branch-sites.txt',
            'input-*/branch-replay/branch-trace.txt', 'input-*/branch-replay/expected-control-trace.txt',
            'input-*/branch-replay/trace-verdict.txt', 'input-*/branch-replay/JcatReplay.java',
            'input-*/branch-replay/selected-control-sites.txt',
            'input-*/branch-replay/arithmetic-trace.txt', 'input-*/branch-replay/expected-arithmetic-trace.txt',
            'input-*/branch-replay/selected-arithmetic-sites.txt', 'input-*/branch-replay/arithmetic-evaluations.txt',
            'input-*/branch-replay/control-evaluations.txt', 'input-*/branch-replay/boolean-value-trace.txt',
            'input-*/branch-replay/expected-boolean-value-trace.txt', 'input-*/branch-replay/selected-boolean-value-sites.txt',
            'input-*/branch-replay/evaluation-trace.txt', 'input-*/branch-replay/expected-evaluation-trace.txt',
            'input-*/branch-replay/evaluation-ordinals.txt', 'input-*/typed-values.jsonl', 'bounded-*/typed-values.jsonl',
            'input-*/**/pre-input-graph.json', 'input-*/**/expected-post-graph.json',
            'input-*/**/pre-input-contract.json', 'input-*/**/actual-pre-state.json',
            'input-*/**/replay-contract.json', 'input-*/**/actual-post-state.json', 'input-*/**/post-state-verdict.txt',
            'producer-semantic.json', 'producer-config.json', 'producer-source.json', 'producer-oracle.json', 'producer-toolchain.json',
            'query-*/constraints.smt2', 'query-*/model.txt', 'query-*/status.txt',
            'input-*/input-parameters.json', 'input-*/values.txt', 'input-*/JcatReplay.java', 'input-*/model-trace.txt',
            'bounded-*/values.txt', 'bounded-*/model-trace.txt', 'bounded-*/cfg-edge-trace.txt', 'bounded-*/bound.txt']
results = []
trace_statuses = set()
for case in cases:
    inventories = []
    for repeat in [1, 2]:
        base = run / f'{case}-{repeat}'
        status_file = base / 'run-status.json'
        trace_statuses.add(json.loads(status_file.read_text())['originalBranchTrace'] if status_file.exists() else 'NOT_PRODUCED')
        for required in ['structured-ir.txt', 'queries.txt', 'result.txt', 'method.txt', 'input-0/values.txt']:
            if not (base / required).is_file():
                raise ValueError(f'Missing comparison input: {base / required}')
        inventories.append({str(p.relative_to(base)): hashlib.sha256(p.read_bytes()).hexdigest()
                            for pattern in patterns for p in sorted(base.glob(pattern))
                            if p.name!='run-status.json' or not (base/'run-status-canonical.json').exists()})
    a, b = inventories
    differences = [p for p in sorted(a.keys() | b.keys()) if a.get(p) != b.get(p)]
    results.append(dict(case=case, filesCompared=len(a), differences=differences,
                        left=a, right=b))
totals = dict(tests=0, failures=0, errors=0, skipped=0)
reports = sorted((run / 'surefire-reports').glob('TEST-*.xml'))
if not reports:
    raise ValueError('Missing JUnit reports')
for path in reports:
    suite = ET.parse(path).getroot()
    for key in totals:
        totals[key] += int(suite.attrib[key])
payload = dict(run=str(run), junit=totals, comparisons=results,
               scope='Exact bytes of selected modeled artifacts; no value normalization.',
               excluded='Process timing, absolute command paths, compiled classes and runtime logs.',
               fullM2='INCOMPLETE', originalBranchTrace=next(iter(trace_statuses)) if len(trace_statuses)==1 else 'MIXED_OR_INCOMPLETE',
               completeEvidenceBundle='NOT_PRODUCED')
with report.open('x') as stream:
    json.dump(payload, stream, indent=2)
    stream.write('\n')
print(json.dumps(dict(junit=totals, comparisons=[dict(case=r['case'], filesCompared=r['filesCompared'],
                 differences=r['differences']) for r in results]), indent=2))
