"""Read-only extractor controls on disposable saved bundles; never runs data."""
from pathlib import Path
import copy,json,shutil,sys
import run_m0 as h
import experience_evaluate as e

base=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
checks=[]
def reseal(folder):
    p=e.producer
    manifest=p.read(folder/'producer-bundle.json')
    actual=p.inventory(folder);actual.pop('producer-bundle.json')
    semantic=p.read(folder/'producer-semantic.json')
    semantic['files']={n:s for n,s in actual.items() if p.semantic(n,True)}
    (folder/'producer-semantic.json').write_text(json.dumps(semantic)+'\n')
    actual=p.inventory(folder);actual.pop('producer-bundle.json')
    manifest['artifacts']={n:dict(path=n,sha256=s,runId=manifest['runId']) for n,s in actual.items()}
    (folder/'producer-bundle.json').write_text(json.dumps(manifest)+'\n')
for mode in ['BRANCH','MCDC']:
    original=base/('cfg-'+mode+'-mcdcPair-1')
    expected=dict(canonicalPath=str(original/f'cfg-{mode}.txt'),
        edgeGoalIds=[s.split('\t')[0] for s in (original/'cfg-goals.txt').read_text().splitlines() if '\t' in s],
        conditionGoalIds=[s.split('\t')[1]+'\t'+s.split('\t')[2] for s in (original/'mcdc-witnesses.txt').read_text().splitlines()[2:]] if mode=='MCDC' else [])
    receipt=json.loads((base/('cli-'+original.name)/'receipt.json').read_text())
    for control in ['unchanged','missing-goals','corrupt-goal-credit','wrong-frozen-goals','failed-process','unknown-query']:
        folder=out/(mode+'-'+control);shutil.copytree(original,folder)
        target=copy.deepcopy(expected);r=copy.deepcopy(receipt)
        if control=='missing-goals':(folder/'cfg-goals.txt').unlink()
        elif control=='corrupt-goal-credit':
            path=folder/'cfg-goals.txt';path.write_text(path.read_text().replace('WITNESSED','NOT_WITNESSED',1));reseal(folder)
        elif control=='wrong-frozen-goals':target['edgeGoalIds'].append('invented-goal')
        elif control=='failed-process':r['exitCode']=1
        elif control=='unknown-query':
            path=folder/'run-status.json';report=json.loads(path.read_text());assert report['queries']
            report['queries'][0]['status']='UNKNOWN';path.write_text(json.dumps(report)+'\n');reseal(folder)
        audit=out/(mode+'-'+control+'-audit');audit.mkdir()
        result=e.audit(folder,target,mode,r,audit)
        h.write(audit/'result.json',result)
        passed=(result['status']!='ERROR' if control=='unchanged' else result['status']=='ERROR' and result['display'] is None)
        checks.append(dict(mode=mode,control=control,passed=passed,status=result['status'],errors=result['errors']))
assert e.percentage(0,0)=='N/A' and e.percentage(1,2)=='50.00%'
checks.append(dict(control='zero-denominator-and-percentage',passed=True))
h.write(out/'summary.json',dict(checks=checks,allPassed=all(c['passed'] for c in checks),
    scope='SYNTHETIC_SAVED_BUNDLE_CONTROLS_NOT_ENGINE_GATE_OR_DATA_RUN'))
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
