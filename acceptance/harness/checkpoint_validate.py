"""Pinned read-only validators and corruption controls for one completed phase."""
from pathlib import Path
import json,sys
import run_m0 as h
root=h.ROOT;phase=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir();checks=[]
for label,script in [('cfg','validate_cfg_run.py'),('stage','validate_stage_reports.py'),('evaluation','validate_arithmetic_trace.py'),('producer','validate_producer_bundle.py'),('repeat','m2_repeat_profile.py')]:
 r=h.command([sys.executable,'-B',root/'acceptance/harness'/script,phase,out/(label+'.json')],root,out/label,180);checks.append(dict(label=label,exitCode=r['exitCode'],timedOut=r['timedOut']))
if (phase/'identity.json').is_file() and 'profileSha256' in json.loads((phase/'identity.json').read_text()):
 r=h.command([sys.executable,'-B',root/'acceptance/harness/validate_checkpoint_profile.py',(Path(sys.argv[3]) if len(sys.argv)>3 else root/'acceptance/profiles/reference-string-array-v1.json'),phase,out/'profile.json'],root,out/'profile',180);checks.append(dict(label='profile',exitCode=r['exitCode']))
else:
 if phase.name=='matrix':
  r=h.command([sys.executable,'-B',root/'acceptance/harness/validate_a03_profile.py',root/'acceptance/runs/m2-closure-20260927/full-golden-v4.json',phase,out/'golden.json'],root,out/'golden',180);checks.append(dict(label='golden',exitCode=r['exitCode']))
h.write(out/'summary.json',dict(checks=checks,validatorHashes={s:h.sha(root/'acceptance/harness'/s) for s in ['validate_cfg_run.py','validate_stage_reports.py','validate_arithmetic_trace.py','validate_producer_bundle.py','m2_repeat_profile.py','validate_replay_contract.py','validate_checkpoint_profile.py']}));print(json.dumps(checks));sys.exit(any(c['exitCode'] or c.get('timedOut') for c in checks))
