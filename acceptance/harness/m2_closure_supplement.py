"""Repository-owned M2 fixtures, fresh two-repeat CLI evidence from the tested build."""
from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h
import change_session as capture

ROOT=Path(__file__).resolve().parents[2]
BASE=ROOT/'acceptance/runs/m2-closure-20260927'
BUILD=ROOT/'acceptance/runs/m2-closure-final-v2-20260927'
OUT=ROOT/'acceptance/runs/m2-closure-supplement-20260927'
FIXTURES={
    'ChainedLabels':('labels',['innerBreak','outerBreak','forContinue','whileContinue','doContinue','forDeclContinue','initializerOrder']),
    'UninitializedLocals':('locals',['branch','fragments','forBlank','narrow','scopes','loopBlank','blankFinal']),
    'DefiniteAssignment':('da',['guardedAnd','guardedOrElse','ternaryAssigned','negation','falseAssignment','implicitFor']),
    'NumericCompositions':('numeric',['mixed'])}
if len(sys.argv)==1:
    inputs=[str(p.relative_to(ROOT)) for p in sorted((ROOT/'finaltool/src').rglob('*')) if p.is_file()]
    inputs+=['finaltool/pom.xml','acceptance/harness/m2_closure_supplement.py',*capture.TOOLS]
    inputs+=[str((ROOT/'acceptance/fixtures'/ (name+'.java')).relative_to(ROOT)) for name in FIXTURES]
    result,code=capture.run(ROOT,str((BASE/'supplement-capture').relative_to(ROOT)),inputs,
        [sys.executable,'-B','acceptance/harness/m2_closure_supplement.py','child'],1100)
    print(result['status'],code);sys.exit(code)
assert json.loads((BUILD/'tests/receipt.json').read_text())['exitCode']==0
assert json.loads((BUILD/'source-hashes.json').read_text())=={
    str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
OUT.mkdir();src=OUT/'fixture/src/main/java';src.mkdir(parents=True)
for name in FIXTURES:shutil.copyfile(ROOT/'acceptance/fixtures'/(name+'.java'),src/(name+'.java'))
native=ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
cp=str(BUILD/'build/target/classes')+':'+(BUILD/'classpath.txt').read_text().strip()
jobs=[]
for name,(prefix,methods) in FIXTURES.items():
    for method in methods:
        descriptor='(IJI)J' if name=='NumericCompositions' else '(I)I'
        for mode in ['BRANCH','MCDC']:
            for repeat in [1,2]:jobs.append((f'{prefix}-{mode}-{method}-{repeat}',name+'#'+method+descriptor,mode))
def run(item):
    label,method,mode=item
    receipt=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',OUT/'fixture',src,method,OUT/label,native,mode],ROOT,OUT/('cli-'+label),100)
    return dict(label=label,exitCode=receipt['exitCode'],timedOut=receipt['timedOut'],interrupted=receipt['interrupted'])
with ThreadPoolExecutor(max_workers=2) as pool:checks=list(pool.map(run,jobs))
h.write(OUT/'summary.json',dict(checks=checks,fullM2='INCOMPLETE',scope='SUPPLEMENT_NOT_A_REPLACEMENT_FOR_FULL_MATRIX'))
h.write(OUT/'producer.json',dict(buildRun=str(BUILD),sourceInventorySha256=h.sha(BUILD/'source-hashes.json'),
    testReceiptSha256=h.sha(BUILD/'tests/receipt.json'),fixtureHashes={name:h.sha(ROOT/'acceptance/fixtures'/(name+'.java')) for name in FIXTURES}))
print(json.dumps(dict(runs=len(checks),failed=[c for c in checks if c['exitCode'] or c['timedOut'] or c['interrupted']])))
sys.exit(any(c['exitCode'] or c['timedOut'] or c['interrupted'] for c in checks))
