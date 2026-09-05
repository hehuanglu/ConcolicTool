"""Negative controls on disposable copies; never mutate captured runs."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve()
out=(h.ROOT/sys.argv[2]).resolve()
if base.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':
    raise ValueError('Use direct run children')
out.mkdir()
checks=[]
controls=['unchanged','flipped-event','missing-trace','failed-receipt']
if len(sys.argv)>3 and sys.argv[3]=='--cfg':
    controls+=['switch-unchanged','switch-unknown-origin','switch-duplicate-site','switch-missing-site']
for name in controls:
    fixture=out/name
    source='cfg-BRANCH-defaults-1' if name.startswith('switch-') else 'primitive-basic-1'
    shutil.copytree(base/source,fixture,ignore=shutil.ignore_patterns('classes'))
    trace=fixture/'input-0/branch-replay/branch-trace.txt'
    if name=='flipped-event':
        lines=trace.read_text().splitlines()
        node,taken=lines[0].rsplit('=',1)
        lines[0]=node+'='+('false' if taken=='true' else 'true')
        trace.write_text('\n'.join(lines)+'\n')
    if name=='missing-trace': trace.unlink()  # Only the disposable fixture just created.
    if name=='failed-receipt':
        receipt=fixture/'input-0/branch-replay/replay-receipt.txt'
        receipt.write_text(receipt.read_text().replace('exit=0','exit=1'))
    if name in ['switch-unknown-origin','switch-duplicate-site','switch-missing-site']:
        mapping=fixture/'instrumented-source/branch-sites.txt';lines=mapping.read_text().splitlines()
        index=next(i for i,line in enumerate(lines) if line.startswith('SWITCH_ALTERNATIVE\t'))
        if name=='switch-unknown-origin':lines[index]='SWITCH_ALTERNATIVE\tunknown/switch-case/0'
        if name=='switch-duplicate-site':lines.append(lines[index])
        if name=='switch-missing-site':lines.pop(index)
        mapping.write_text('\n'.join(lines)+'\n')
    result=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness/validate_stage_reports.py',fixture,out/(name+'.json')],h.ROOT,out/('check-'+name),60)
    passed=(result['exitCode']==0) if name in ['unchanged','switch-unchanged'] else (result['exitCode']!=0 and not result['timedOut'])
    checks.append(dict(control=name,exitCode=result['exitCode'],controlPassed=passed))
h.write(out/'summary.json',dict(checks=checks,harnessSha256=h.sha(Path(__file__)),scope='Synthetic mutations of disposable copies, not observed product defects'))
print(json.dumps(checks,indent=2))
sys.exit(0 if all(c['controlPassed'] for c in checks) else 1)
