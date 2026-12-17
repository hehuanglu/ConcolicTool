"""Reference-return exception transport and resealed adjacent controls; no JVM."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
import validate_producer_bundle as v
base,primitive,out=map(Path,sys.argv[1:]);out.mkdir();checks=[]
for name in ['reference-unchanged','primitive-adjacent','wrong-graph-bits','primitive-transport','missing-graph-root','wrong-exact-exception','missing-actual']:
    folder=out/name;shutil.copytree(primitive if name=='primitive-adjacent' else base,folder)
    if name not in ['reference-unchanged','primitive-adjacent']:
        path=next(p.parent for p in folder.glob('input-*/values.txt') if 'outcome=java.lang.NegativeArraySizeException' in p.read_text())
        typed=path/'typed-values.jsonl';graph=v.read(typed)
        if name=='wrong-graph-bits':next(iter(graph['roots'].values()))['bits']='0';typed.write_text(json.dumps(graph)+'\n')
        elif name=='primitive-transport':typed.write_text(json.dumps(dict(schemaVersion=1,type='int',bits='-1'))+'\n')
        elif name=='missing-graph-root':graph['roots']={};typed.write_text(json.dumps(graph)+'\n')
        elif name=='wrong-exact-exception':
            actual=path/'actual-post-state.json';d=v.read(actual);d['exception']='java.lang.NullPointerException';actual.write_text(json.dumps(d)+'\n')
        elif name=='missing-actual':(path/'actual-post-state.json').unlink()
        manifest=v.read(folder/'producer-bundle.json');actual=v.inventory(folder);actual.pop('producer-bundle.json')
        canonical=v.read(folder/'producer-semantic.json');canonical['files']={n:s for n,s in actual.items() if v.semantic(n,True)}
        (folder/'producer-semantic.json').write_text(json.dumps(canonical)+'\n')
        actual=v.inventory(folder);actual.pop('producer-bundle.json');manifest['artifacts']={n:dict(path=n,sha256=s,runId=manifest['runId']) for n,s in actual.items()}
        (folder/'producer-bundle.json').write_text(json.dumps(manifest)+'\n')
    try:v.check(folder);accepted=True;diagnostic='ACCEPTED'
    except (ValueError,AssertionError,KeyError,OSError,TypeError) as e:accepted=False;diagnostic=str(e)
    checks.append(dict(control=name,accepted=accepted,passed=accepted==(name in ['reference-unchanged','primitive-adjacent']),diagnostic=diagnostic))
h.write(out/'summary.json',dict(checks=checks,scope='RESEALED_TRANSPORT_CONTROLS_NOT_PRODUCT_FAILURES'))
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
