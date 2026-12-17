"""Synthetic checker controls: semantic artifacts must not disappear from repeat checks."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

out=Path(sys.argv[1]);out.mkdir()
profile=out/'synthetic-profile';profile.mkdir()
(profile/'surefire-reports').mkdir()
(profile/'surefire-reports/TEST-control.xml').write_text('<testsuite tests="1" failures="0" errors="0" skipped="0"/>')
names=['input-0/typed-values.jsonl','input-0/branch-replay/arithmetic-trace.txt',
       'input-0/branch-replay/evaluation-trace.txt','input-0/branch-replay/boolean-value-trace.txt',
       'producer-semantic.json', 'input-0/pre-input-graph.json','input-0/expected-post-graph.json',
       'input-0/branch-replay/pre-input-contract.json','input-0/branch-replay/actual-pre-state.json',
       'input-0/branch-replay/replay-contract.json','input-0/branch-replay/actual-post-state.json','input-0/branch-replay/post-state-verdict.txt']
for repeat in [1,2]:
    base=profile/('control-'+str(repeat));base.mkdir()
    for name in ['structured-ir.txt','queries.txt','result.txt','method.txt','input-0/values.txt',*names]:
        path=base/name;path.parent.mkdir(parents=True,exist_ok=True);path.write_text('SYNTHETIC_SAME\n')
    (base/'run-status.json').write_text(json.dumps(dict(originalBranchTrace='SYNTHETIC_CONTROL')))
for name in names:(profile/'control-2'/name).write_text('SYNTHETIC_SEMANTIC_DIFFERENCE\n')
receipt=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness/summarize_m2.py',profile,out/'repeat.json','--only','control'],
                  h.ROOT,out/'checker',30)
assert receipt['exitCode']==0 and not receipt['timedOut']
actual=json.loads((out/'repeat.json').read_text())['comparisons'][0]['differences']
assert set(names)<=set(actual),('UNCOMPARED_NEW_SEMANTIC_ARTIFACTS',actual)
print(str(len(names))+'_SEMANTIC_ARTIFACT_REPEAT_CONTROLS_PASSED')
