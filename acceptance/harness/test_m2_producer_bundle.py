"""Disposable corruptions of new producer evidence; no Java execution."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h
import validate_producer_bundle as v

base=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir()
checks=[]
def replace(path,value):path.write_text(json.dumps(value,indent=2)+'\n')
controls=['unchanged','missing-artifact','hash-mismatch','wrong-owner','forged-oracle','invalid-typed-range','invalid-stage']
if v.read(base/'producer-config.json').get('replayObservationSchema')==3:
    controls+=['missing-primitive-actual','corrupt-primitive-actual','missing-instrumented-actual','wrong-trace-same-output']
budget_controls=['invalid-budget','missing-budget-policy','wrong-replay-budget','report-budget-mismatch'] if v.read(base/'producer-config.json').get('budgetPolicy') else []
controls+=budget_controls
for name in controls:
    run=out/name;shutil.copytree(base,run)
    manifest=v.read(run/'producer-bundle.json')
    if name in budget_controls:
        config=v.read(run/'producer-config.json')
        if name=='invalid-budget':config['jobMillis']=121000
        elif name=='missing-budget-policy':config.pop('budgetPolicy')
        elif name=='wrong-replay-budget':config['replayMillis']=120000
        else:
            report=v.read(run/'run-status.json');report['jobBudgetMillis']=60000
            replace(run/'run-status.json',report);manifest['stageReport']=report
        replace(run/'producer-config.json',config)
    elif name=='missing-artifact':(run/'producer-source.json').unlink()
    elif name=='hash-mismatch':(run/'producer-config.json').write_text('{}\n')
    elif name=='wrong-owner':next(iter(manifest['artifacts'].values()))['runId']='another-run'
    elif name=='forged-oracle':
        policy=v.read(run/'producer-oracle.json');policy['semanticCertification']='PASS'
        replace(run/'producer-oracle.json',policy)
    elif name=='invalid-typed-range':
        typed=next(run.glob('input-*/typed-values.jsonl'));lines=typed.read_text().splitlines()
        value=json.loads(lines[0]);value['bits']='9223372036854775808';lines[0]=json.dumps(value)
        typed.write_text('\n'.join(lines)+'\n')
    elif name=='invalid-stage':
        report=v.read(run/'run-status.json');report['stages']['oracle']='SUCCESS'
        replace(run/'run-status.json',report);manifest['stageReport']=report
    elif name=='missing-primitive-actual':next(run.glob('input-*/actual-post-state.json')).unlink()
    elif name=='corrupt-primitive-actual':
        path=next(run.glob('input-*/actual-post-state.json'));value=v.read(path);value['outcomeKind']='VOID';replace(path,value)
    elif name=='missing-instrumented-actual':next(run.glob('input-*/branch-replay/actual-post-state.json')).unlink()
    elif name=='wrong-trace-same-output':next(run.glob('input-*/branch-replay/branch-trace.txt')).write_text('SAME_OUTPUT_WRONG_TRACE=true\n')
    if name in budget_controls or name in ['forged-oracle','invalid-typed-range','invalid-stage','missing-primitive-actual','corrupt-primitive-actual','missing-instrumented-actual','wrong-trace-same-output']:
        # Strong negative control: repair physical seals so semantic/schema
        # validation, rather than the artifact hash alone, must reject it.
        actual=v.inventory(run);actual.pop('producer-bundle.json')
        canonical=v.read(run/'producer-semantic.json')
        current_report=v.read(run/'run-status.json')
        canonical['files']={p:s for p,s in actual.items() if v.semantic(p,current_report.get('diagnosticSchemaVersion')==1)}
        replace(run/'producer-semantic.json',canonical)
        actual=v.inventory(run);actual.pop('producer-bundle.json')
        manifest['artifacts']={p:dict(path=p,sha256=s,runId=manifest['runId']) for p,s in actual.items()}
    replace(run/'producer-bundle.json',manifest)
    try:v.check(run);accepted=True;diagnostic='ACCEPTED'
    except (ValueError,AssertionError,KeyError,OSError,TypeError) as failure:accepted=False;diagnostic=str(failure)
    checks.append(dict(control=name,passed=accepted==(name=='unchanged'),diagnostic=diagnostic))
h.write(out/'summary.json',dict(checks=checks,scope='SYNTHETIC_CHECKER_CONTROLS_NOT_PRODUCT_CASES'))
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
