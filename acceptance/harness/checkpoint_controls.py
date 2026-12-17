"""Save checker receipts, including resealed replay corruptions; no engine rerun."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
import validate_producer_bundle as v
base=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir();checks=[]
for label,script,args in [('oracle-controls','test_replay_contract.py',[]),('strict-graph-controls','test_checkpoint_graph_validation.py',[]),('canonical-repeat-controls','test_checkpoint_repeat_canonical.py',[out/'canonical-repeat-fixtures']),('repeat-controls','test_m2_new_artifact_repeat.py',[out/'repeat-fixtures'])]:
 r=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness'/script,*args],h.ROOT,out/label,120);checks.append(dict(label=label,exitCode=r['exitCode']))
for control in ['unchanged','missing-post','wrong-post-content','wrong-pre-content','wrong-return-alias','wrong-exception','masked-input-alias']:
 folder=out/control;shutil.copytree(base,folder)
 reference=next(p.parent for p in folder.glob('input-*/replay-contract.json') if '$outcome' in v.read(p)['roots'] and v.read(p)['roots']['$outcome']['kind']=='REFERENCE')
 if control=='missing-post':(reference/'actual-post-state.json').unlink()
 elif control in ['wrong-pre-content','wrong-post-content']:
  path=reference/('actual-pre-state.json' if control=='wrong-pre-content' else 'actual-post-state.json');d=v.read(path)
  key=next(k for k,x in d['roots'].items() if x.get('elements'));d['roots'][key]['elements'][0]='999';path.write_text(json.dumps(d)+'\n')
 elif control=='wrong-return-alias':
  path=reference/'actual-post-state.json';d=v.read(path);d['roots']['$outcome']['alias']='corrupt-copied-return';path.write_text(json.dumps(d)+'\n')
 elif control=='wrong-exception':
  path=reference/'actual-post-state.json';d=v.read(path);d['exception']='java.lang.ArithmeticException';path.write_text(json.dumps(d)+'\n')
 elif control=='masked-input-alias':
  path=reference/'replay-contract.json';d=v.read(path);d['uncheckedAliasRoots']=[next(k for k in d['roots'] if k!='$outcome')];path.write_text(json.dumps(d)+'\n')
 # Reseal files so joins, not stale hashes, must catch the corruption.
 manifest=v.read(folder/'producer-bundle.json');actual=v.inventory(folder);actual.pop('producer-bundle.json')
 canonical=v.read(folder/'producer-semantic.json');canonical['files']={n:s for n,s in actual.items() if v.semantic(n,True)};(folder/'producer-semantic.json').write_text(json.dumps(canonical)+'\n')
 actual=v.inventory(folder);actual.pop('producer-bundle.json');manifest['artifacts']={n:dict(path=n,sha256=s,runId=manifest['runId']) for n,s in actual.items()};(folder/'producer-bundle.json').write_text(json.dumps(manifest)+'\n')
 try:v.check(folder);accepted=True;diagnostic='ACCEPTED'
 except (ValueError,AssertionError,KeyError,OSError,TypeError) as e:accepted=False;diagnostic=str(e)
 checks.append(dict(label=control,exitCode=0 if accepted==(control=='unchanged') else 1,diagnostic=diagnostic))
h.write(out/'summary.json',dict(checks=checks,scope='SYNTHETIC_RESEALED_CORRUPTION_CONTROLS_NOT_PRODUCT_FAILURES'));print(json.dumps(checks));sys.exit(any(c['exitCode'] for c in checks))
