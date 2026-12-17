"""Fresh producer and original/instrumented Counted witness with corruption controls."""
from pathlib import Path
import copy, json, os, shutil, sys
import run_m0 as h
import validate_producer_bundle as producer
import validate_stage_reports as stages
import validate_cfg_run as cfg
import goal_witness as witness

build,out=map(lambda p:Path(p).resolve(),sys.argv[1:]);out.mkdir()
receipt=json.loads((build/'tests/receipt.json').read_text());assert receipt['exitCode']==0 and not any(str(x).startswith('-Dtest=') for x in receipt['command'])
project=out/'project';source=project/'src/main/java';source.mkdir(parents=True)
text='public class Counted {public static int counted(int x){int i=0;while(i<x)i++;return i==3?1:0;}}\n'
(source/'Counted.java').write_text(text)
cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
native=h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
r=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',project,source,'Counted#counted(I)I',out/'producer',native,'BRANCH'],h.ROOT,out/'producer-process',100)
assert not r['exitCode'] and not r['timedOut']
producer.check(out/'producer');stages.validate(out/'producer/run-status.json');cfg.validate(out/'producer')
classes=out/'helper-classes';classes.mkdir()
r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,h.ROOT/'acceptance/harness/NlCountedWitness.java'],h.ROOT,out/'helper-compile',60);assert not r['exitCode']
r=h.command(['java','-cp',str(classes)+os.pathsep+cp,'jcat.domain.NlCountedWitness',project,source,out/'witness'],h.ROOT,out/'witness-process',100);assert not r['exitCode'] and not r['timedOut']
assert (out/'witness/cfg.txt').read_bytes()==(out/'producer/cfg-BRANCH.txt').read_bytes(),'EXACT_CFG_REQUIRED'
evidence=out/'link';evidence.mkdir()
shutil.copytree(out/'witness/instrumented-replay',evidence/'replay')
for name,origin in [('source.java',source/'Counted.java'),('config.json',out/'producer/producer-config.json'),('cfg.txt',out/'producer/cfg-BRANCH.txt')]:shutil.copyfile(origin,evidence/name)
run_id=json.loads((out/'producer/run-status.json').read_text())['runId']
missing=[line.split('\t')[0] for line in (out/'producer/cfg-goals.txt').read_text().splitlines() if 'NOT_WITNESSED' in line]
lines=(evidence/'cfg.txt').read_text().splitlines();trace=(evidence/'replay/branch-trace.txt').read_text().splitlines()
linked=[]
for goal in missing:
 edge=next((line.split('\t') for line in lines if line.startswith('EDGE\t'+goal+'\t')),None)
 if not edge or edge[4] not in ['TRUE','FALSE']:continue
 site=next((line.split('\t')[2] for line in lines if line.startswith('DECISION_SITE\t'+edge[2]+'\t')),None)
 if not site or site+'='+edge[4].lower() not in trace:continue
 proof=dict(schemaVersion=1,runId=run_id,goal=goal,replayFolder='replay',tracePath='replay/branch-trace.txt')
 event=dict(missingGoal=goal,javaWitness=dict(goal=goal,proof='proof.json',receipt='replay/replay-receipt.txt'))
 for kind,path in [('source','source.java'),('config','config.json'),('cfg','cfg.txt')]:
  event[kind+'Path']=path;event[kind+'Hash']=h.sha(evidence/path);proof[kind+'Hash']=event[kind+'Hash']
 h.write(evidence/'proof.json',proof)
 result=witness.validate(evidence,event,run_id);h.write(evidence/'evidence.json',event)
 controls=[]
 for name,field,value in [('wrong-run','runId','other'),('wrong-source','sourceHash','0'*64),('wrong-config','configHash','0'*64),('wrong-goal','goal','other')]:
  control=out/name;shutil.copytree(evidence,control);altered=dict(proof);altered[field]=value;(control/'proof.json').write_text(json.dumps(altered))
  try:witness.validate(control,event,run_id)
  except (AssertionError,ValueError,KeyError):controls.append(dict(control=name,rejected=True))
  else:raise AssertionError('WITNESS_CORRUPTION_ACCEPTED')
 for name,path in [('missing-actual','replay/actual-post-state.json'),('missing-trace','replay/branch-trace.txt')]:
  control=out/name;shutil.copytree(evidence,control);(control/path).unlink()
  try:witness.validate(control,event,run_id)
  except (OSError,AssertionError,ValueError,KeyError):controls.append(dict(control=name,rejected=True))
  else:raise AssertionError('MISSING_EVIDENCE_ACCEPTED')
 linked.append(dict(goal=goal,result=result,controls=controls));break
h.write(out/'summary.json',dict(status='ACTUAL_TYPED_GOAL_WITNESS_LINKED' if linked else 'X3_WITNESS_EXECUTED_NO_MISSING_MATCH',linked=linked,runId=run_id,buildSourceInventorySha256=h.sha(build/'source-hashes.json'),sourceSha256=h.sha(source/'Counted.java'),producerLedgerUnchanged=True,diagnosis='SUSPECTED_CAUSE_NOT_UPGRADED_BY_EXTERNAL_WITNESS',DGN_1='PARTIAL_CONTROL_TRIPLES_PENDING',coverageCredit='NONE',oracleReview='DELEGATED_TECHNICAL_REVIEW;JAVA11_X3_I3_RETURNS_ONE'))
print('COUNTED_WITNESS',len(linked),flush=True)
