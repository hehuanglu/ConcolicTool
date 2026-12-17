"""Negative controls for dynamic event joins on disposable output copies."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h
import validate_arithmetic_trace as v

base=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir();checks=[]
for name in ['unchanged','matching-forged-boolean','matching-reordered-merged','wrong-ordinal','unknown-site']:
    run=out/name;shutil.copytree(base,run,ignore=shutil.ignore_patterns('classes'))
    trace=next(p.parent for p in run.glob('input-*/branch-replay/boolean-value-trace.txt') if p.read_text().strip())
    if name=='matching-forged-boolean':
        for file in ['boolean-value-trace.txt','expected-boolean-value-trace.txt']:
            p=trace/file;lines=p.read_text().splitlines();site,value=lines[0].rsplit('=',1)
            lines[0]=site+'='+('false' if value=='true' else 'true');p.write_text('\n'.join(lines)+'\n')
    elif name=='matching-reordered-merged':
        for file in ['evaluation-trace.txt','expected-evaluation-trace.txt']:
            p=trace/file;lines=p.read_text().splitlines();assert len(lines)>1
            lines[0],lines[1]=lines[1],lines[0];p.write_text('\n'.join(lines)+'\n')
    elif name=='wrong-ordinal':
        p=trace/'evaluation-ordinals.txt';lines=p.read_text().splitlines();lines[0]='99\t'+lines[0].split('\t',1)[1]
        p.write_text('\n'.join(lines)+'\n')
    elif name=='unknown-site':
        p=trace/'selected-boolean-value-sites.txt';p.write_text(p.read_text()+'unknown-source/boolean-value/0\n')
    try:v.check(run);accepted=True;diagnostic='ACCEPTED'
    except (AssertionError,ValueError,OSError,KeyError) as failure:accepted=False;diagnostic=str(failure)
    checks.append(dict(control=name,passed=accepted==(name=='unchanged'),diagnostic=diagnostic))
h.write(out/'summary.json',dict(checks=checks,scope='SYNTHETIC_CHECKER_CONTROLS_NOT_PRODUCT_CASES'))
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
