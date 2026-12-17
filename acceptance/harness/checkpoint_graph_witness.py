"""Preserve all three scoped codecs and malformed controls on an explicit build."""
from pathlib import Path
import json,sys
import run_m0 as h
build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
cp=str(build/'build/target/classes');classes=out/'classes';classes.mkdir();checks=[]
def run(label,argv):
 r=h.command(argv,h.ROOT,out/label,60);checks.append(dict(label=label,exitCode=r['exitCode'],timedOut=r['timedOut']));assert not r['exitCode'] and not r['timedOut']
run('helper-compile',['javac','--release','11','-proc:none','-cp',cp,'-d',classes,h.ROOT/'acceptance/harness/GraphCheckpointWitness.java'])
run('runtime-json',['java','-cp',str(classes)+':'+cp,'GraphCheckpointWitness',out/'evidence'])
run('source-compile',['javac','--release','11','-proc:none','-cp',cp,'-d',classes,out/'evidence/GraphSourceWitness.java'])
run('source-runtime',['java','-cp',str(classes)+':'+cp,'GraphSourceWitness',out/'evidence/source-runtime-observation.json'])
assert (out/'evidence/runtime-observation.json').read_bytes()==(out/'evidence/source-runtime-observation.json').read_bytes(),'SOURCE_CODEC_CONTENT_TYPE_NULL_ALIAS'
h.write(out/'identity.json',dict(buildSourceInventorySha256=h.sha(build/'source-hashes.json'),helperSha256=h.sha(h.ROOT/'acceptance/harness/GraphCheckpointWitness.java'),checks=checks,aliasPolicy='ROOT_EQUIVALENCE_NOT_NUMERIC_ID_COMPARISON',scope='STRING_AND_FIVE_1D_INTEGRAL_ARRAY_CODECS'))
print('ALL_THREE_CODECS_AND_NEGATIVE_CONTROLS_PASS')
