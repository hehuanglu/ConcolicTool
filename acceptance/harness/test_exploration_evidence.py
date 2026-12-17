"""Resealed controls check algorithm ownership, directed prefixes and ledger claims."""
from pathlib import Path
import json,shutil,sys
import validate_producer_bundle as v
import run_m0 as h
source=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir();checks=[]
def write(path,value):path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n')
controls=['historical-report-only-algorithm','unchanged','algorithm-report-mismatch','unknown-algorithm','missing-policy','bad-policy','missing-new-metadata','prefix-direction','occurrence','solver-status','fake-coverage','missing-events','bad-route']
for name in controls:
 root=out/name;shutil.copytree(source,root);manifest=v.read(root/'producer-bundle.json');config=v.read(root/'producer-config.json');report=v.read(root/'run-status.json')
 metadata=v.read(root/'producer-exploration.json');events=[json.loads(line) for line in (root/'directed-events.jsonl').read_text().splitlines()]
 if name=='historical-report-only-algorithm':
  manifest['schemaVersion']=1
  for key in list(config):
   if key.startswith(('explorationSchema','explorationAlgorithm','algorithmRevision','explorationArtifact','explorationPolicy')):config.pop(key)
  report.pop('explorationSchemaVersion')
 elif name=='algorithm-report-mismatch':report['explorationAlgorithm']='prefix-negation'
 elif name=='unknown-algorithm':config['explorationAlgorithm']=report['explorationAlgorithm']=metadata['explorationAlgorithm']='unknown'
 elif name=='missing-policy':(root/'producer-exploration.json').unlink()
 elif name=='bad-policy':metadata['policy']['seed']=1
 elif name=='missing-new-metadata':
  for obj in [config,report]:
   for key in list(obj):
    if key.startswith(('explorationSchema','explorationAlgorithm','algorithmRevision','explorationArtifact','explorationPolicy')):obj.pop(key)
 elif name=='prefix-direction':
  event=next(e for e in events if e['event']=='QUERY_REQUEST');last=event['expectedPrefix'][-1];event['expectedPrefix'][-1]=last.rsplit('=',1)[0]+('='+'false' if last.endswith('true') else '=true')
 elif name=='occurrence':next(e for e in events if e['event']=='QUERY_REQUEST')['occurrence']+=1
 elif name=='solver-status':
  event=next(e for e in events if e['event']=='QUERY_RESULT');event['status']='UNKNOWN' if event['status']!='UNKNOWN' else 'UNSAT'
 elif name=='fake-coverage':
  event=next(e for e in events if e['event']=='FINISH');event['goals'][0]['status']='NOT_WITNESSED' if event['goals'][0]['status']=='WITNESSED' else 'WITNESSED';write(root/'directed-goals.json',event)
 elif name=='missing-events':events=[e for e in events if e['event']!='QUERY_REQUEST']
 elif name=='bad-route':next(e for e in events if e['event']=='QUERY_REQUEST')['route']=['nonexistent-edge']
 if name!='missing-policy':
  write(root/'producer-exploration.json',metadata)
  if name!='historical-report-only-algorithm':config['explorationPolicySha256']=v.sha(root/'producer-exploration.json')
 write(root/'producer-config.json',config);write(root/'run-status.json',report);manifest['stageReport']=report
 from validate_diagnostic import canonical_status
 diagnostics=[json.loads(line) for line in (root/'failure-events.jsonl').read_text().splitlines()]
 write(root/'run-status-canonical.json',canonical_status(report,diagnostics))
 (root/'directed-events.jsonl').write_text(''.join(json.dumps(e,ensure_ascii=False,sort_keys=True)+'\n' for e in events))
 # Reseal every physical artifact: the semantic checker must reject the lie.
 actual=v.inventory(root);actual.pop('producer-bundle.json');canonical=v.read(root/'producer-semantic.json');canonical['files']={p:s for p,s in actual.items() if v.semantic(p,report.get('diagnosticSchemaVersion')==1)};write(root/'producer-semantic.json',canonical)
 actual=v.inventory(root);actual.pop('producer-bundle.json');manifest['artifacts']={p:dict(path=p,sha256=s,runId=manifest['runId']) for p,s in actual.items()};write(root/'producer-bundle.json',manifest)
 try:v.check(root);accepted=True;reason='ACCEPTED'
 except (AssertionError,ValueError,KeyError,TypeError,OSError) as e:accepted=False;reason=str(e)
 checks.append(dict(control=name,passed=accepted==(name=='unchanged'),reason=reason))
h.write(out/'summary.json',dict(checks=checks,scope='RESEALED_SYNTHETIC_CORRUPTIONS_NOT_PRODUCT_RUNS'));print(json.dumps(checks));sys.exit(not all(x['passed'] for x in checks))
