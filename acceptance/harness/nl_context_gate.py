"""All eleven retained contexts from one explicit build; bounded outcomes stay partial."""
import argparse,ast,json,os,shutil,sys
from pathlib import Path
import run_m0 as h
import validate_producer_bundle as producer
import validate_cfg_run as cfg
import validate_stage_reports as stages
import validate_diagnostic as diagnostic

p=argparse.ArgumentParser();p.add_argument('--build',type=Path,required=True);p.add_argument('--output',type=Path,required=True);p.add_argument('--witness-only',action='store_true');p.add_argument('--exploration');a=p.parse_args()
build=a.build.resolve();out=a.output.resolve();out.mkdir()
review_path=h.ROOT/'acceptance/runs/m3-nl-p6-p7-20261004-01/context-review/review.json'
review=json.loads(review_path.read_text());ledger_path=h.ROOT/'acceptance/runs/m3-nl-p6-p7-20261004-01/context-final/scope-ledger-v3.json';ledger=json.loads(ledger_path.read_text())
cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip();helper=out/'helper-classes';helper.mkdir()
r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',helper,h.ROOT/'acceptance/harness/NlContextWitness.java'],h.ROOT,out/'helper-compile',60);assert not r['exitCode']
patterns=ast.literal_eval(next(n.value for n in ast.parse((h.ROOT/'acceptance/harness/summarize_m2.py').read_text()).body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='patterns' for t in n.targets)))
patterns += ['producer-execution-bounds.json','bounded-*/bound-details.json']
rows=[]
for reviewed in review['rows']:
 row=next(x for x in ledger['declarations'] if x['stableId']==reviewed['stableId']);case=out/row['stableId'];case.mkdir()
 old=review_path.parent/row['stableId']/'project';project=case/'project';shutil.copytree(old,project);source=project/'src'
 originals={str(f.relative_to(old)):h.sha(f) for f in old.rglob('*.java')};copied={str(f.relative_to(project)):h.sha(f) for f in project.rglob('*.java')};assert originals==copied
 classes=case/'oracle-classes';classes.mkdir();r=h.command(['javac','--release','11','-proc:none','-d',classes,*sorted(source.rglob('*.java'))],h.ROOT,case/'oracle-compile',60);assert not r['exitCode']
 r=h.command(['java','-cp',str(helper)+os.pathsep+cp,'jcat.domain.NlContextWitness',project,source,classes,row['bindingId'],case/'witness'],h.ROOT,case/'witness-process',120)
 item=dict(stableId=row['stableId'],selector=row['selector'],sourceHashes=copied,witnessReceipt=r,witnessAssessment=json.loads((case/'witness/assessment.json').read_text()) if (case/'witness/assessment.json').is_file() else {'verdict':'FAILED'},attempts=[])
 if not a.witness_only:
  for repeat in [1,2]:
   for mode in ['BRANCH','MCDC']:
    attempt=case/f'{mode}-{repeat}';attempt.mkdir();output=attempt/'output'
    receipt=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',project,source,row['selector'],output,h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin',mode,*(['--exploration',a.exploration] if a.exploration is not None else [])],h.ROOT,attempt/'process',240)
    checks={};errors=[]
    for name,fn in [('producer',producer.check),('cfg',cfg.validate),('stage',lambda f:stages.validate(f/'run-status.json')),('diagnostic',diagnostic.validate)]:
     try:
      result=fn(output);checks[name]=result
      if name=='diagnostic' and result:errors+=result
     except (OSError,ValueError,AssertionError,KeyError,TypeError) as e:errors.append(name+': '+str(e))
    item['attempts'].append(dict(mode=mode,repeat=repeat,receipt=receipt,checks=checks,errors=errors))
    print(row['selector'],mode,repeat,'exit',receipt['exitCode'],'errors',errors,flush=True)
 if not a.witness_only:
  comparisons=[]
  for mode in ['BRANCH','MCDC']:
   pair=[];eligible=True
   for repeat in [1,2]:
    root=case/f'{mode}-{repeat}'/'output'
    if not (root/'run-status.json').is_file():eligible=False;pair.append({});continue
    status=json.loads((root/'run-status.json').read_text())
    eligible &= status['stages']['process']=='PASS' and not any(q['status'] in ['UNKNOWN','ERROR'] for q in status.get('queries',[]))
    pair.append({str(f.relative_to(root)):h.sha(f) for pattern in patterns for f in root.glob(pattern) if f.name!='run-status.json' or not (root/'run-status-canonical.json').exists()})
   differences=[f for f in sorted(pair[0].keys()|pair[1].keys()) if pair[0].get(f)!=pair[1].get(f)]
   comparisons.append(dict(mode=mode,eligible=eligible,filesCompared=len(pair[0]),differences=differences,verdict='INCONCLUSIVE' if not eligible or not all(pair) else 'DIFFERENT' if differences else 'CONSISTENT_SCOPED_BYTES'))
  item['repeatComparisons']=comparisons
 rows.append(item);h.write(case/'summary.json',item);print('WITNESS',row['selector'],item['witnessAssessment']['verdict'],flush=True)
h.write(out/'summary.json',dict(status='ALL_11_RETAINED_CONTEXTS_ATTEMPTED',build=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),explorationAlgorithm=a.exploration or 'prefix-negation',scopeLedgerSha256=h.sha(ledger_path),rows=rows,coverageScore='NOT_ELIGIBLE;NO_GOALS_DROPPED',bounds='INPUT8_STRING16_DEPTH3_PATH100_QUERY5000_EXPLORATION120000_REPLAY60000;INTERNAL_HEAP_AND_LOOPS_PER_SEALED_SOURCE_PINNED_POLICY'))
