"""Compare fresh int[] CLI semantic artifacts without normalizing model/input data."""
from pathlib import Path
import hashlib
import json
import sys

if len(sys.argv)!=4:
    raise SystemExit('usage: compare_m3_int_array.py <run1> <run2> <new-json>')
first,second,output=(Path(value).resolve() for value in sys.argv[1:])
if output.exists():raise SystemExit('output exists')
def inventory(root):
    runs={}
    for method in sorted(root.glob('cli-*')):
        if not method.is_dir():continue
        selected={}
        for file in method.rglob('*'):
            if not file.is_file():continue
            relative=file.relative_to(method)
            parts=relative.parts
            top=parts[0]
            keep=(str(relative) in {'cfg-BRANCH.txt','structured-ir.txt','result.txt','run-status.json',
                                    'mcdc-witnesses.txt','cfg-goals.txt','queries.txt'} or
                  top.startswith('query-') and len(parts)==2 and parts[1] in {'constraints.smt2','model.txt','status.txt'} or
                  top.startswith('input-') and len(parts)==2 and parts[1] in
                  {'values.txt','typed-values.jsonl','model-trace.txt','cfg-edge-trace.txt','JcatReplay.java'} or
                  top.startswith('input-') and len(parts)==3 and parts[1]=='branch-replay' and
                  parts[2] in {'branch-trace.txt','expected-control-trace.txt','trace-verdict.txt'} or
                  top.startswith('bounded-') and len(parts)==2 and parts[1] in
                  {'values.txt','model-trace.txt','cfg-edge-trace.txt','bound.txt'})
            if keep:selected[str(relative)]=hashlib.sha256(file.read_bytes()).hexdigest()
        runs[method.name]=selected
    return runs
a,b=inventory(first),inventory(second)
methods=sorted(set(a)|set(b))
different={name:sorted(k for k in set(a.get(name,{}))|set(b.get(name,{}))
                       if a.get(name,{}).get(k)!=b.get(name,{}).get(k)) for name in methods}
different={name:files for name,files in different.items() if files}
report={'first':str(first),'second':str(second),'methods':len(methods),
        'artifactCount':sum(len(v) for v in a.values()),'different':different,
        'verdict':'IDENTICAL' if not different else 'DIFFERENT'}
with output.open('x') as stream:json.dump(report,stream,indent=2);stream.write('\n')
print(json.dumps({'verdict':report['verdict'],'differentMethods':len(different),'methods':len(methods)}))
sys.exit(0 if not different else 1)
