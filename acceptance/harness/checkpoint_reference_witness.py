"""Source-backed supplement; no product code change or full-gate eligibility claim."""
from pathlib import Path
import sys,shutil,json
import run_m0 as h
root=h.ROOT;build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve()
out.mkdir();src=out/'project/src/main/java';src.mkdir(parents=True);fixture=root/'acceptance/fixtures/M3ReferenceSupplement.java';shutil.copyfile(fixture,src/fixture.name)
cp=str(build/'build/target/classes')+':'+(build/'classpath.txt').read_text().strip();classes=out/'helper-classes'
r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,root/'acceptance/harness/ReferenceCheckpointWitness.java'],root,out/'compile',60);assert r['exitCode']==0
r=h.command(['java','-cp',str(classes)+':'+cp,'jcat.domain.ReferenceCheckpointWitness',out/'project',out/'evidence'],root,out/'replay',220)
h.write(out/'review.json',dict(review='Assistant technical/oracle review under M3 delegation',fixtureSha256=h.sha(fixture),oracleSha256=h.sha(root/'acceptance/harness/ReferenceCheckpointWitness.java'),buildSourceInventorySha256=h.sha(build/'source-hashes.json'),scope='Binding-local shadow, reference conditional returns, argument failure before receiver null; not new String APIs or List work',eligibleForMandatoryGate=False))
print('REFERENCE_SOURCE_WITNESS_EXIT='+str(r['exitCode']));sys.exit(r['exitCode'] or int(r['timedOut']))
