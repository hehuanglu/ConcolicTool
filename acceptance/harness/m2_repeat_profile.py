"""Use the reviewed repeat inventory without running code from saved evidence."""
import ast
import json
from pathlib import Path
import sys
import run_m0 as h

root=Path(sys.argv[1]);output=Path(sys.argv[2])
checker=h.ROOT/'acceptance/harness/summarize_m2.py'
module=ast.parse(checker.read_text())
patterns=ast.literal_eval(next(node.value for node in module.body if isinstance(node,ast.Assign)
    and any(isinstance(target,ast.Name) and target.id=='patterns' for target in node.targets)))
cases=sorted({p.parent.name.rsplit('-',1)[0] for p in root.glob('*/run-status.json')})
records=[];inconclusive=[]
for case in cases:
    inventories=[]
    for repeat in [1,2]:
        folder=root/(case+'-'+str(repeat));status=json.loads((folder/'run-status.json').read_text())
        assert status['stages']['process']=='PASS','FAILED_PROCESS_REPEAT'
        if any(q['status']=='UNKNOWN' for q in status['queries']):inconclusive.append(folder.name)
        inventories.append({str(p.relative_to(folder)):h.sha(p) for pattern in patterns for p in sorted(folder.glob(pattern))
            if p.name!='run-status.json' or not (folder/'run-status-canonical.json').exists()})
    left,right=inventories
    assert left and right,'MISSING_REPEAT_ARTIFACTS'
    differences=[p for p in sorted(left.keys()|right.keys()) if left.get(p)!=right.get(p)]
    records.append(dict(case=case,filesCompared=len(left),differences=differences,left=left,right=right))
assert records,'EMPTY_REPEAT_PROFILE'
h.write(output,dict(schemaVersion=1,comparisons=records,inventoryCheckerSha256=h.sha(checker),
    scope='TWO_FRESH_PROCESS_REPEATS_OF_MODELED_ARTIFACT_BYTES;NOT_M6_FIVE_RUN_CERTIFICATION',
    unknownRuns=inconclusive,verdict='INCONCLUSIVE' if inconclusive else 'DIFFERENT' if any(r['differences'] for r in records) else 'CONSISTENT_SCOPED_BYTES',
    fullM2='INCOMPLETE'))
print(json.dumps(dict(cases=len(records),different=[dict(case=r['case'],files=r['differences']) for r in records if r['differences']],unknown=inconclusive)))
sys.exit(bool(inconclusive or any(r['differences'] for r in records)))
