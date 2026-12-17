"""Fresh complete M2+closure supplement diagnostics; never bypass full test eligibility."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import json,shutil,sys
import run_m0 as h
root=h.ROOT;build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve()
receipt=json.loads((build/'tests/receipt.json').read_text());eligible=receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted'] and not any(str(v).startswith('-Dtest=') for v in receipt['command'])
sourcehashes=json.loads((build/'source-hashes.json').read_text())
assert sourcehashes=={str(p.relative_to(root/'finaltool')):h.sha(p) for p in (root/'finaltool/src').rglob('*') if p.is_file()},'CURRENT_SOURCE_DIFFERS'
assert sourcehashes=={str(p.relative_to(build/'build')):h.sha(p) for p in (build/'build/src').rglob('*') if p.is_file()},'BUILD_SOURCE_CHANGED'
out.mkdir(parents=True);matrix=out/'matrix';matrix.mkdir();supp=out/'supplement';supp.mkdir()
template=root/'acceptance/runs/m2-closure-full-profile-20260927';trusted={h.sha(p) for p in (root/'acceptance/fixtures').glob('*.java')}|{h.sha(p) for p in (root/'corpus').glob('*/*/input.java')}
cp=str(build/'build/target/classes')+':'+(build/'classpath.txt').read_text().strip();native=root/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
projects={};jobs=[]
for receiptfile in sorted(template.glob('cli-*/receipt.json')):
 oldreceipt=json.loads(receiptfile.read_text());assert oldreceipt['exitCode']==0 and not oldreceipt['timedOut'],'INVALID_TEMPLATE'
 cmd=oldreceipt['command'];assert cmd[0]=='java' and cmd[3]=='jcat.cli.PrimitiveCheck' and len(cmd) in [9,10],'UNEXPECTED_TEMPLATE_COMMAND'
 oldproject=Path(cmd[4]);oldsource=Path(cmd[5]);oldtarget=Path(cmd[7]);mode=cmd[9] if len(cmd)==10 else 'BRANCH'
 if oldproject not in projects:
  fresh=matrix/oldproject.relative_to(template);freshsrc=fresh/oldsource.relative_to(oldproject);freshsrc.mkdir(parents=True)
  files=list(oldsource.rglob('*.java'));assert files,'EMPTY_TEMPLATE_SOURCE'
  for f in files:
   assert h.sha(f) in trusted,'UNTRUSTED_TEMPLATE_FIXTURE';dest=freshsrc/f.relative_to(oldsource);dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(f,dest)
  projects[oldproject]=(fresh,freshsrc)
 project,src=projects[oldproject];jobs.append((matrix,oldtarget.name,project,src,cmd[6],mode))
assert len(jobs)==176 and len({j[1] for j in jobs})==176,'MATRIX_MUST_HAVE_176_RUNS'
fixtures={
 'ChainedLabels':('labels',['innerBreak','outerBreak','forContinue','whileContinue','doContinue','forDeclContinue','initializerOrder']),
 'UninitializedLocals':('locals',['branch','fragments','forBlank','narrow','scopes','loopBlank','blankFinal']),
 'DefiniteAssignment':('da',['guardedAnd','guardedOrElse','ternaryAssigned','negation','falseAssignment','implicitFor']),
 'NumericCompositions':('numeric',['mixed'])}
src=supp/'project/src/main/java';src.mkdir(parents=True)
for fixture,(prefix,methods) in fixtures.items():
 shutil.copyfile(root/'acceptance/fixtures'/ (fixture+'.java'),src/(fixture+'.java'))
 for method in methods:
  descriptor='(IJI)J' if fixture=='NumericCompositions' else '(I)I'
  for mode in ['BRANCH','MCDC']:
   for repeat in [1,2]:jobs.append((supp,f'{prefix}-{mode}-{method}-{repeat}',supp/'project',src,fixture+'#'+method+descriptor,mode))
assert len(jobs)==260
h.write(out/'identity.json',dict(eligibleForMandatoryFinalGate=eligible,sourceInventorySha256=h.sha(build/'source-hashes.json'),fullTestReceiptSha256=h.sha(build/'tests/receipt.json'),matrixRuns=176,closureSupplementRuns=84,scope='FULL_PRIMITIVE_AND_SUPPLEMENT_DIAGNOSTIC' if not eligible else 'FULL_PRIMITIVE_AND_SUPPLEMENT_FINAL_REGRESSION'))
def run(job):
 folder,name,project,src,method,mode=job
 r=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',project,src,method,folder/name,native,mode],root,folder/('cli-'+name),240)
 return dict(group=folder.name,label=name,exitCode=r['exitCode'],timedOut=r['timedOut'],interrupted=r['interrupted'])
with ThreadPoolExecutor(max_workers=2) as pool:
 checks=[]
 for i,r in enumerate(pool.map(run,jobs)):
  checks.append(r)
  if i%20==0:print(json.dumps(dict(completed=len(checks),total=260,latest=r)),flush=True)
h.write(out/'summary.json',dict(checks=checks,eligibleForMandatoryFinalGate=eligible,fullGate='PENDING_FULL_JUNIT_DEPENDENCY' if not eligible else 'VALIDATION_PENDING'))
print(json.dumps(dict(runs=len(checks),failed=[x for x in checks if x['exitCode'] or x['timedOut'] or x['interrupted']])));sys.exit(any(x['exitCode'] or x['timedOut'] or x['interrupted'] for x in checks))
