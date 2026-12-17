"""Exercise the CFG evidence checker on disposable copies, never original runs."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if not base.is_relative_to(h.ROOT/'acceptance/runs') or not out.is_relative_to(h.ROOT/'acceptance/runs') or base==out:raise ValueError('Separate run directories required')
out.mkdir();checks=[]
controls=['unchanged','false-case-credit','wrong-edge-path','wrong-selector-event','wrong-throw-target','wrong-back-target']
if (base/'cfg-BRANCH-shortCircuit-1/cfg-source-map.txt').is_file():
    controls+=['wrong-origin','forged-source-span','missing-probe','matching-forged-traces','false-coverage-pass']
for control in controls:
    fixture=out/control
    source='cfg-BRANCH-selectorException-1' if control=='wrong-throw-target' else \
        'cfg-BRANCH-whileFlow-1' if control=='wrong-back-target' else \
        'cfg-BRANCH-shortCircuit-1' if control in ['missing-probe','matching-forged-traces','false-coverage-pass'] else 'cfg-BRANCH-fallThrough-1'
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
    if control in ['wrong-origin','forged-source-span']:
        mapping=fixture/'cfg-source-map.txt';lines=mapping.read_text().splitlines()
        index=next(i for i,line in enumerate(lines) if line.split('\t')[2]!='source')
        parts=lines[index].split('\t')
        if control=='wrong-origin':parts[1]='unknown-source'
        else:parts[5]=str(int(parts[5])+1)
        lines[index]='\t'.join(parts);mapping.write_text('\n'.join(lines)+'\n')
    if control=='missing-probe':
        graph=(fixture/'cfg-BRANCH.txt').read_text().splitlines()
        ids={line.split('\t')[2] for line in graph if line.startswith('DECISION_SITE\t')}
        mapping=fixture/'instrumented-source/branch-sites.txt';lines=mapping.read_text().splitlines()
        index=next(i for i,line in enumerate(lines) if line.split('\t')[0] in ids)
        lines.pop(index);mapping.write_text('\n'.join(lines)+'\n')
    if control=='matching-forged-traces':
        for name in ['branch-trace.txt','expected-control-trace.txt']:
            trace=fixture/'input-0/branch-replay'/name;lines=trace.read_text().splitlines()
            id,taken=lines[0].rsplit('=',1);lines[0]=id+'='+('false' if taken=='true' else 'true')
            trace.write_text('\n'.join(lines)+'\n')
    if control=='false-coverage-pass':
        path=fixture/'run-status.json';report=json.loads(path.read_text())
        assert report['coverage']['status']=='PARTIAL'
        report['coverage']['status']='PASS';path.write_text(json.dumps(report))
    receipt=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness/validate_cfg_run.py',fixture,out/(control+'.json')],h.ROOT,out/('check-'+control))
    checks.append({'control':control,'exitCode':receipt['exitCode'],'passed':receipt['exitCode']==(0 if control=='unchanged' else 1)})
h.write(out/'summary.json',{'checks':checks,'scope':'Synthetic corruptions, not observed product defects','harnessSha256':h.sha(Path(__file__))})
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
