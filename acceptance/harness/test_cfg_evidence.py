"""Exercise the CFG evidence checker on disposable copies, never original runs."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if base.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':raise ValueError('Direct run children required')
out.mkdir();checks=[]
for control in ['unchanged','false-case-credit','wrong-edge-path','wrong-selector-event','wrong-throw-target','wrong-back-target']:
    fixture=out/control
    source='cfg-BRANCH-selectorException-1' if control=='wrong-throw-target' else \
        'cfg-BRANCH-whileFlow-1' if control=='wrong-back-target' else 'cfg-BRANCH-fallThrough-1'
    shutil.copytree(base/source,fixture,ignore=shutil.ignore_patterns('classes'))
    if control=='false-case-credit':
        # Turn a dispatch goal into a non-goal; the checker must reject it even
        # when all concrete return values remain untouched.
        graph=fixture/'cfg-BRANCH.txt';lines=graph.read_text().splitlines()
        index=next(i for i,line in enumerate(lines) if line.startswith('EDGE\t') and '\tCASE\t' in line)
        lines[index]=lines[index].replace('goal=true','goal=false');graph.write_text('\n'.join(lines)+'\n')
    if control=='wrong-edge-path':
        path=fixture/'input-0/cfg-edge-trace.txt';lines=path.read_text().splitlines();lines.insert(1,lines[0]);path.write_text('\n'.join(lines)+'\n')
    if control=='wrong-selector-event':
        trace=fixture/'input-0/branch-replay/branch-trace.txt';lines=trace.read_text().splitlines()
        index=next(i for i,line in enumerate(lines) if '/switch-case/' in line)
        id,value=lines[index].rsplit('=',1);lines[index]=id+'='+('false' if value=='true' else 'true');trace.write_text('\n'.join(lines)+'\n')
    if control=='wrong-throw-target':
        graph=fixture/'cfg-BRANCH.txt';lines=graph.read_text().splitlines()
        normal_exit=next(line[5:] for line in lines if line.startswith('exit='))
        index=next(i for i,line in enumerate(lines) if line.startswith('EDGE\t') and '\tTHROW\t' in line)
        parts=lines[index].split('\t');parts[3]=normal_exit;lines[index]='\t'.join(parts)
        graph.write_text('\n'.join(lines)+'\n')
    if control=='wrong-back-target':
        graph=fixture/'cfg-BRANCH.txt';lines=graph.read_text().splitlines()
        normal_exit=next(line[5:] for line in lines if line.startswith('exit='))
        index=next(i for i,line in enumerate(lines) if line.startswith('EDGE\t') and '\tBACK\t' in line)
        parts=lines[index].split('\t');parts[3]=normal_exit;lines[index]='\t'.join(parts)
        graph.write_text('\n'.join(lines)+'\n')
    receipt=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness/validate_cfg_run.py',fixture,out/(control+'.json')],h.ROOT,out/('check-'+control))
    checks.append({'control':control,'exitCode':receipt['exitCode'],'passed':receipt['exitCode']==(0 if control=='unchanged' else 1)})
h.write(out/'summary.json',{'checks':checks,'scope':'Synthetic corruptions, not observed product defects','harnessSha256':h.sha(Path(__file__))})
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
