"""Compile the repository-owned witness helper against the final tested product."""
from pathlib import Path
import json
import shutil
import sys
import run_m0 as h
import change_session as capture

ROOT=Path(__file__).resolve().parents[2];BASE=ROOT/'acceptance/runs/m2-closure-20260927'
BUILD=ROOT/'acceptance/runs/m2-closure-final-v2-20260927';OUT=ROOT/'acceptance/runs/m2-closure-source-witness-20260927'
fixtures=['CfgControls','ConditionConsumers','ChainedLabels','UninitializedLocals']
if len(sys.argv)==1:
    names=['acceptance/harness/SourceWitness.java','acceptance/harness/m2_source_witness.py',
           *['acceptance/fixtures/'+name+'.java' for name in fixtures],*capture.TOOLS]
    result,code=capture.run(ROOT,str((BASE/'source-witness-capture').relative_to(ROOT)),names,
        [sys.executable,'-B','acceptance/harness/m2_source_witness.py','child'],400)
    print(result['status'],code);sys.exit(code)
assert json.loads((BUILD/'tests/receipt.json').read_text())['exitCode']==0
assert json.loads((BUILD/'source-hashes.json').read_text())=={
    str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
OUT.mkdir();src=OUT/'project/src/main/java';src.mkdir(parents=True)
for name in fixtures:shutil.copyfile(ROOT/'acceptance/fixtures'/(name+'.java'),src/(name+'.java'))
cp=str(BUILD/'build/target/classes')+':'+(BUILD/'classpath.txt').read_text().strip()
classes=OUT/'helper-classes'
r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,ROOT/'acceptance/harness/SourceWitness.java'],ROOT,OUT/'compile',45)
assert r['exitCode']==0 and not r['timedOut']
r=h.command(['java','-cp',str(classes)+':'+cp,'jcat.domain.SourceWitness',OUT/'project',OUT/'evidence'],ROOT,OUT/'replay',300)
assert r['exitCode']==0 and not r['timedOut'] and not r['interrupted']
h.write(OUT/'producer.json',dict(sourceInventorySha256=h.sha(BUILD/'source-hashes.json'),
    sourceOracleSha256=h.sha(ROOT/'acceptance/harness/SourceWitness.java'),
    sourceHashes={name:h.sha(ROOT/'acceptance/fixtures'/(name+'.java')) for name in fixtures},
    inputOrigin='EXPLICIT_SOURCE_ORACLE_NOT_EXPLORER_OUTPUT',fullM2='INCOMPLETE'))
print('SOURCE_WITNESS_PROCESS_COMPLETED')
