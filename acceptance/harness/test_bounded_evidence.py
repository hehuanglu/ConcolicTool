"""Check bounded-prefix contract on disposable corruptions of a real CLI run."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve()
out=(h.ROOT/sys.argv[2]).resolve()
if base.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':
    raise ValueError('Direct run children required')
source=base/'queue-BRANCH-value-1'
report=json.loads((source/'run-status.json').read_text())
if not report.get('boundedPaths'):raise ValueError('Real bounded path evidence required')
out.mkdir();checks=[]
controls=['unchanged','missing-values','wrong-producer','wrong-bound-node','wrong-prefix',
          'downstream-pass','fabricated-outcome','orphan-path','credit-incomplete-path','over-budget']
for control in controls:
    fixture=out/control
    shutil.copytree(source,fixture,ignore=shutil.ignore_patterns('classes'))
    status=fixture/'run-status.json';report=json.loads(status.read_text())
    item=report['boundedPaths'][0];path=fixture/item['id']
    if control=='missing-values':(path/'values.txt').unlink()
    if control=='wrong-producer':item['producer']='query-999999'
    if control=='wrong-bound-node':
        item['boundNode']=next(line[6:] for line in (fixture/'cfg-BRANCH.txt').read_text().splitlines() if line.startswith('entry='))
        (path/'bound.txt').write_text('reason=LOOP_BOUND\nloopBound=3\nnode='+item['boundNode']+'\n')
    if control=='wrong-prefix':
        file=path/'cfg-edge-trace.txt';lines=file.read_text().splitlines();lines.insert(1,lines[0]);file.write_text('\n'.join(lines)+'\n')
    if control=='downstream-pass':item['oracle']='PASS'
    if control=='fabricated-outcome':
        file=path/'values.txt';file.write_text(file.read_text()+'outcome=-1\n')
    if control=='orphan-path':report['boundedPaths']=[]
    if control=='over-budget':report['pathLimit']=len(report['inputs'])
    if control=='credit-incomplete-path':
        prefix=set((path/'cfg-edge-trace.txt').read_text().splitlines())
        goals=fixture/'cfg-goals.txt';lines=goals.read_text().splitlines()
        index=next(i for i,line in enumerate(lines) if line.endswith('\tNOT_WITNESSED') and line.split('\t')[0] in prefix)
        edge=lines[index].split('\t')[0];lines[index]=edge+'\tWITNESSED';goals.write_text('\n'.join(lines)+'\n')
        report['coverage']['unwitnessedEdgeIds'].remove(edge);report['coverage']['witnessedEdgeGoals']+=1
    status.write_text(json.dumps(report,indent=2)+'\n')
    # Prefix structure and goal credit are CFG checker responsibilities.
    checkers=['cfg'] if control in ['wrong-bound-node','wrong-prefix','credit-incomplete-path'] else ['cfg','stage']
    for checker in checkers:
        script='validate_cfg_run.py' if checker=='cfg' else 'validate_stage_reports.py'
        receipt=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness'/script,fixture,
                           out/(control+'-'+checker+'.json')],h.ROOT,out/('check-'+control+'-'+checker))
        expected=0 if control=='unchanged' else 1
        checks.append(dict(control=control,checker=checker,exitCode=receipt['exitCode'],passed=receipt['exitCode']==expected))
h.write(out/'summary.json',dict(checks=checks,harnessSha256=h.sha(Path(__file__)),
    sourceReportSha256=h.sha(source/'run-status.json'),scope='Synthetic corruption controls; incomplete prefixes are not Java replay witnesses'))
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
