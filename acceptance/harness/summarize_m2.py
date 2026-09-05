"""Report scoped repeatability without claiming complete milestone evidence."""
import hashlib
import json
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

run = Path(sys.argv[1]).resolve()
report = Path(sys.argv[2]).resolve()
cases = ['primitive-basic', 'primitive-overflow', 'ternary-return', 'logical-assignment']
cases += sys.argv[3:]
patterns = ['structured-ir.txt', 'queries.txt', 'result.txt', 'method.txt', 'run-status.json',
            'cfg-*.txt', 'coverage-config.txt', 'mcdc-witnesses.txt', 'input-*/cfg-edge-trace.txt',
            'instrumented-source/**/*.java', 'instrumented-source/branch-sites.txt',
            'input-*/branch-replay/branch-trace.txt', 'input-*/branch-replay/expected-control-trace.txt',
            'input-*/branch-replay/trace-verdict.txt', 'input-*/branch-replay/JcatReplay.java',
            'query-*/constraints.smt2', 'query-*/model.txt', 'query-*/status.txt',
            'input-*/values.txt', 'input-*/JcatReplay.java', 'input-*/model-trace.txt']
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
                            for pattern in patterns for p in sorted(base.glob(pattern))})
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
