"""Read-only validation phases for fresh M2 profiles, with pinned draft tools."""
from pathlib import Path
import sys
import json
import run_m0 as h
import change_session as capture

ROOT=h.ROOT;BASE=ROOT/'acceptance/runs/m2-closure-20260927'
phase=sys.argv[1];suffix=sys.argv[2]
assert phase in {'matrix','supplement'}
run=ROOT/('acceptance/runs/m2-closure-full-profile-20260927' if phase=='matrix' else 'acceptance/runs/m2-closure-supplement-20260927')
out=BASE/(phase+'-validation-'+suffix)
if len(sys.argv)==3:
    inputs=['acceptance/harness/m2_closure_validate.py','acceptance/harness/validate_cfg_run.py',
        'acceptance/harness/validate_stage_reports.py','acceptance/harness/validate_arithmetic_trace.py',
        'acceptance/harness/validate_producer_bundle.py','acceptance/harness/validate_a03_profile.py',
        'acceptance/harness/m2_repeat_profile.py','acceptance/harness/summarize_m2.py',
        'acceptance/runs/m2-closure-20260927/full-golden-v4.json',*capture.TOOLS]
    inputs += [str(p.relative_to(ROOT)) for p in sorted(run.glob('*/producer-bundle.json'))]
    result,code=capture.run(ROOT,str((BASE/(phase+'-validation-'+suffix+'-capture')).relative_to(ROOT)),inputs,
        [sys.executable,'-B','acceptance/harness/m2_closure_validate.py',phase,suffix,'child'],180)
    print(result['status'],code);sys.exit(code)
out.mkdir();checks=[]
for label,script in [('cfg','validate_cfg_run.py'),('stage','validate_stage_reports.py'),
                     ('evaluation','validate_arithmetic_trace.py'),('producer','validate_producer_bundle.py'),
                     ('repeat','m2_repeat_profile.py')]:
    r=h.command([sys.executable,'-B',ROOT/'acceptance/harness'/script,run,out/(label+'.json')],ROOT,out/label,120)
    checks.append(dict(label=label,exitCode=r['exitCode'],timedOut=r['timedOut']))
if phase=='matrix':
    r=h.command([sys.executable,'-B',ROOT/'acceptance/harness/validate_a03_profile.py',BASE/'full-golden-v4.json',run,out/'golden.json'],ROOT,out/'golden',120)
    checks.append(dict(label='golden',exitCode=r['exitCode'],timedOut=r['timedOut']))
h.write(out/'summary.json',dict(checks=checks,scope='VALIDATION_OF_FRESH_PROFILE_NOT_USER_SIGNOFF',fullM2='INCOMPLETE'))
print(json.dumps(checks));sys.exit(any(c['exitCode'] or c['timedOut'] for c in checks))
