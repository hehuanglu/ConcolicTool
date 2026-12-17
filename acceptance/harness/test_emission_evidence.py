"""Corrupt disposable copies of real failed-job bounded evidence."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if base.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':raise ValueError('Direct run children required')
out.mkdir();checks=[]
controls=['unchanged','missing-prefix','wrong-frontier','fake-SAT','missing-query-model',
          'downstream-pass','fabricated-outcome','fake-coverage','missing-emission-contract','orphan-record','fake-completion']
for control in controls:
    fixture=out/control;shutil.copytree(base/'BRANCH-replay-error-1',fixture,ignore=shutil.ignore_patterns('classes'))
    path=fixture/'run-status.json';report=json.loads(path.read_text());bounded=report['boundedPaths'][0]
    record=fixture/bounded['id']
    if control=='missing-prefix':(record/'cfg-edge-trace.txt').unlink()
    if control=='wrong-frontier':bounded['boundNode']='unknown-loop'
    if control=='fake-SAT':bounded['producer']='query-99999'
    if control=='missing-query-model':(fixture/bounded['producer']/'model.txt').unlink()
    if control=='downstream-pass':bounded['oracle']='PASS'
    if control=='fabricated-outcome':
        p=record/'values.txt';p.write_text(p.read_text()+'outcome=0\n')
    if control=='fake-coverage':report['coverage']['status']='PASS'
    if control=='missing-emission-contract':report.pop('boundedPathEmission')
    if control=='orphan-record':report['boundedPaths']=[]
    if control=='fake-completion':report['exploration']='EXHAUSTED_MODEL_ALTERNATIVES'
    path.write_text(json.dumps(report,indent=2)+'\n')
    for checker in ['cfg','stage']:
        args=[sys.executable,'-B',h.ROOT/'acceptance/harness'/('validate_cfg_run.py' if checker=='cfg' else 'validate_stage_reports.py'),fixture,out/(control+'-'+checker+'.json')]
        if checker=='cfg':args+=['--bounded-only']
        r=h.command(args,h.ROOT,out/('check-'+control+'-'+checker))
        # Prefix/frontier belongs to CFG checker; stage consistency has no graph parser.
        expected=0 if control=='unchanged' or checker=='stage' and control in ['missing-prefix','wrong-frontier'] else 1
        # Stage checker does require the prefix artifact to exist.
        if checker=='stage' and control=='missing-prefix':expected=1
        checks.append(dict(control=control,checker=checker,expectedExit=expected,exitCode=r['exitCode'],passed=r['exitCode']==expected))
h.write(out/'summary.json',dict(checks=checks,harnessSha256=h.sha(Path(__file__)),scope='Synthetic corruptions of failed-run evidence; not product failures'))
print(json.dumps(checks));sys.exit(not all(x['passed'] for x in checks))
