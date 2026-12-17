"""Scalar raw-model linkage controls, based on an explicitly injected prefix fault.

These controls certify linkage validation only; no real solver defect or DGN readiness.
"""
from pathlib import Path
import copy,json,shutil,sys,importlib.util
import run_m0 as h
import validate_diagnostic as v

out=Path(sys.argv[1]).resolve();out.mkdir()
if len(sys.argv)>2:
 spec=importlib.util.spec_from_file_location("saved_original_checker",sys.argv[2]);v=importlib.util.module_from_spec(spec);spec.loader.exec_module(v)
original=h.ROOT/'acceptance/runs/m3-nl-p6-p7-20261004-01/final-full/raw-replays/diagnostic-a5c41ceb-c3c9-4610-bd1a-60719a865c5b/run'
assert original.is_dir()
checks=[]
def case(label,change,valid,needle=None):
 root=out/label;shutil.copytree(original,root)
 prefix=json.loads((root/'prefix-replay.json').read_text());change(root,prefix)
 (root/'prefix-replay.json').write_text(json.dumps(prefix)+'\n')
 # Deliberately resealed corruption controls must exercise semantics, not stale hashes.
 bundle=json.loads((root/'producer-bundle.json').read_text())
 for entry in bundle['artifacts'].values():
  path=root/entry['path']
  if path.is_file():entry['sha256']=h.sha(path)
 (root/'producer-bundle.json').write_text(json.dumps(bundle)+'\n')
 errors=v.validate(root);passed=(not errors)==valid and (needle is None or any(needle in e for e in errors))
 checks.append(dict(label=label,expectedValid=valid,errors=errors,passed=passed))
 return root
symbol=json.loads((original/'prefix-replay.json').read_text())['typedModel'].keys();symbol=next(iter(symbol))
def linked(root,p):
 p['typedModel'][symbol]['bits']='1';p['concreteInput'][symbol]='INT32:1'
 graph=json.loads((root/'prefix-input-graph.json').read_text());graph['roots'][symbol]['bits']='1';(root/'prefix-input-graph.json').write_text(json.dumps(graph)+'\n')
case('raw-decoded-disagreement',lambda r,p:None,False,'raw model')
case('linked-adjacent-scalar',linked,True)
case('missing-model',lambda r,p:(r/'query-0/model.txt').unlink(),False)
case('missing-typed-input',lambda r,p:p.pop('typedModel'),False,'typed model')
case('wrong-query',lambda r,p:p.update(queryId='query-1'),False)
case('malformed-model',lambda r,p:(r/'query-0/model.txt').write_text('(define-fun broken'),False,'raw model')
case('decoded-concrete-disagreement',lambda r,p:linked(r,p) or p['concreteInput'].update({symbol:'INT32:0'}),False,'concrete input')
case('truncated-model',lambda r,p:(r/'query-0/model.txt').write_text('; missing variable\n'),False,'raw model')
def wrong_graph(root,p):
 linked(root,p);graph=json.loads((root/'prefix-input-graph.json').read_text());graph['roots'][symbol]['bits']='0';(root/'prefix-input-graph.json').write_text(json.dumps(graph)+'\n')
case('decoded-graph-disagreement',wrong_graph,False,'input graph')
case('missing-input-graph',lambda r,p:(r/'prefix-input-graph.json').unlink(),False)
def missing_root(root,p):
 linked(root,p);g=json.loads((root/'prefix-input-graph.json').read_text());g['roots'].pop(symbol);(root/'prefix-input-graph.json').write_text(json.dumps(g)+'\n')
case('missing-input-root',missing_root,False,'input graph')
h.write(out/'summary.json' ,dict(status='LINKAGE_CONTROLS_PASS' if all(c['passed'] for c in checks) else 'RED',checks=checks,source=str(original),sourcePrefixSha256=h.sha(original/'prefix-replay.json'),scope='SCALAR_TYPED_RAW_MODEL_JOIN_ONLY;INJECTED_FAULT_NOT_REAL_SOLVER_DEFECT;NO_DGN_LABEL_UPGRADE'))
for c in checks:print(c['label'],c['passed'],c['errors'])
sys.exit(int(not all(c['passed'] for c in checks)))
