"""Negative controls for the MC/DC witness checker on disposable run copies."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if not base.is_relative_to(h.ROOT/'acceptance/runs') or not out.is_relative_to(h.ROOT/'acceptance/runs') or base==out:raise ValueError('Separate run directories required')
out.mkdir();checks=[]
controls=['unchanged','fake-witness','wrong-pair','drop-condition']
if (base/'cfg-MCDC-mcdcPair-1/cfg-source-map.txt').is_file():controls+=['wrong-evaluation']
for control in controls:
    fixture=out/control;shutil.copytree(base/'cfg-MCDC-mcdcPair-1',fixture,ignore=shutil.ignore_patterns('classes'))
    report=fixture/'mcdc-witnesses.txt';lines=report.read_text().splitlines()
    if control=='fake-witness':
        index=next(i for i,line in enumerate(lines) if line.startswith('WITNESS\t'))
        lines[index]=lines[index].replace('condition=false->true','condition=true->true').replace('condition=true->false','condition=true->true')
    if control=='wrong-pair':
        index=next(i for i,line in enumerate(lines) if line.startswith('WITNESS\t'))
        parts=lines[index].split('\t');parts[3]=parts[4];lines[index]='\t'.join(parts)
    if control=='drop-condition':
        index=next(i for i,line in enumerate(lines) if line.startswith(('WITNESS\t','NOT_WITNESSED\t')))
        lines.pop(index)
    if control=='wrong-evaluation':
        index=next(i for i,line in enumerate(lines) if line.startswith('WITNESS\t'))
        parts=lines[index].split('\t');parts[-1]='evaluation=999->999';lines[index]='\t'.join(parts)
    report.write_text('\n'.join(lines)+'\n')
    receipt=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness/validate_cfg_run.py',fixture,out/(control+'.json')],h.ROOT,out/('check-'+control))
    expected=0 if control=='unchanged' else 1
    checks.append({'control':control,'exitCode':receipt['exitCode'],'passed':receipt['exitCode']==expected})
h.write(out/'summary.json',{'checks':checks,'scope':'Disposable corruptions; not observed product failures','harnessSha256':h.sha(Path(__file__))})
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
