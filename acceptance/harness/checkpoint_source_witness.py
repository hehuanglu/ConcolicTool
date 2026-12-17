"""Fresh independent M2 source-input witnesses on the exact scoped product build."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
root=h.ROOT;build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir();source=out/'project/src/main/java';source.mkdir(parents=True)
fixtures=['CfgControls','ConditionConsumers','ChainedLabels','UninitializedLocals']
for name in fixtures:shutil.copyfile(root/'acceptance/fixtures'/(name+'.java'),source/(name+'.java'))
cp=str(build/'build/target/classes')+':'+(build/'classpath.txt').read_text().strip();classes=out/'helper-classes'
receipt=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,root/'acceptance/harness/SourceWitness.java'],root,out/'compile',60);assert receipt['exitCode']==0 and not receipt['timedOut']
receipt=h.command(['java','-cp',str(classes)+':'+cp,'jcat.domain.SourceWitness',out/'project',out/'evidence'],root,out/'replay',450)
h.write(out/'identity.json',dict(buildSourceInventorySha256=h.sha(build/'source-hashes.json'),oracleSha256=h.sha(root/'acceptance/harness/SourceWitness.java'),fixtureHashes={name:h.sha(root/'acceptance/fixtures'/(name+'.java')) for name in fixtures},inputOrigin='EXPLICIT_SOURCE_ORACLE_NOT_EXPLORER_OUTPUT',eligibleForMandatoryGate=False))
print('SOURCE_INPUT_WITNESS_EXIT='+str(receipt['exitCode']));sys.exit(receipt['exitCode'] or int(receipt['timedOut']))
