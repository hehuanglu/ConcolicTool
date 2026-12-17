"""Complete existing profiles, additive API profile, validators and controls."""
from pathlib import Path
import json,sys
import run_m0 as h
import change_session as c
from experience_session import BASE,ROOT,inputs

build=Path(sys.argv[1]).resolve();receipt=json.loads((build/'tests/receipt.json').read_text())
assert receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted']
assert not any(str(x).startswith('-Dtest=') for x in receipt['command'])
checks=[]
progress=BASE/'gate-orchestration-v2';progress.mkdir()
h.write(progress/'identity.json',dict(build=str(build),policy='EXCLUSIVE_STEP_RECEIPTS;NO_OVERWRITE_SAVED_PROGRESS;COMPLETE_CAPTURE_IDENTITY_REUSE'))
def reuse_api_profile():
    phase=json.loads((BASE/'new-api-profile-capture/phase.json').read_text())
    assert phase['status']=='CAPTURED' and phase['process']['exitCode']==0 and not phase['changedDuringRun']
    identity=json.loads((BASE/'new-api-profile/identity.json').read_text())
    assert identity['build']==str(build) and identity['sourceInventorySha256']==h.sha(build/'source-hashes.json')
    assert identity['profileSha256']==h.sha(ROOT/'acceptance/profiles/experience-small-v1.json')
    check=dict(label='new-api-profile',exitCode=0,captureStatus='CAPTURED',receipt=str(BASE/'new-api-profile-capture/process/receipt.json'),identityReuse='COMPLETE_32_EXACT_BUILD_JOBS_ALREADY_CAPTURED')
    checks.append(check);h.write(progress/f'step-{len(checks):02d}.json',dict(build=str(build),checks=checks))
def step(label,script,args,timeout):
    print('GATE_STEP',label,flush=True)
    saved=BASE/(label+'-capture')/'phase.json'
    if saved.exists():
        capture=json.loads(saved.read_text());assert capture['status']=='CAPTURED' and not capture['changedDuringRun'] and capture['process']['exitCode']==0,'CANNOT_REUSE_FAILED_CAPTURE'
        for name,sha in capture['before'].items():
            if name.startswith(('finaltool/','acceptance/fixtures/','acceptance/profiles/')) or name=='JAVA_SEMANTICS_PROFILE.md':assert h.sha(ROOT/name)==sha,'REUSED_SEMANTIC_INPUT_CHANGED'
        code=0
    else:
        capture,code=c.run(ROOT,str((BASE/(label+'-capture')).relative_to(ROOT)),inputs(),
            [sys.executable,'-B',str(ROOT/'acceptance/harness'/script),*map(str,args)],timeout)
    check=dict(label=label,exitCode=code,captureStatus=capture['status'],
        receipt=str(BASE/(label+'-capture/process/receipt.json')))
    checks.append(check);h.write(progress/f'step-{len(checks):02d}.json',dict(build=str(build),checks=checks))
    print('GATE_RESULT',json.dumps(check),flush=True)
    return code==0

boundary_capture=json.loads((BASE/'final-boundaries-capture/phase.json').read_text())
assert boundary_capture['status']=='CAPTURED' and boundary_capture['process']['exitCode']==0 and not boundary_capture['changedDuringRun']
for name,sha in boundary_capture['before'].items():
    if name.startswith('finaltool/') or name=='JAVA_SEMANTICS_PROFILE.md':assert h.sha(ROOT/name)==sha,'BOUNDARY_REUSE_SOURCE_CHANGED'
checks.append(dict(label='final-boundaries',exitCode=0,captureStatus='CAPTURED',receipt=str(BASE/'final-boundaries-capture/process/receipt.json'),identityReuse='EXACT_BUILD_SOURCE_UNCHANGED'))
step('m2-regression-v2','run_checkpoint_regression.py',[build,BASE/'m2-regression-v2'],15000)
step('rsa-profile','run_checkpoint_profile.py',[build,BASE/'rsa-profile'],10000)
step('wrapper-profile','run_wrapper_profile.py',[build,BASE/'wrapper-profile'],10000)
reuse_api_profile()
for label,phase,profile in [
 ('matrix-validation',BASE/'m2-regression-v2/matrix',None),
 ('supplement-validation',BASE/'m2-regression-v2/supplement',None),
 ('rsa-validation',BASE/'rsa-profile',ROOT/'acceptance/profiles/reference-string-array-v1.json'),
 ('wrapper-validation',BASE/'wrapper-profile',ROOT/'acceptance/profiles/wrapper-math-v1.json')]:
    step(label,'checkpoint_validate.py',[phase,BASE/label,*([profile] if profile else [])],1300)
step('new-api-validation','experience_new_api_validation.py',[build,BASE/'new-api-validation'],180)
step('rsa-controls','checkpoint_controls.py',[BASE/'rsa-profile/M3Checkpoint-byteMultiple-BRANCH-1',BASE/'rsa-controls'],800)
step('wrapper-controls','checkpoint_controls.py',[BASE/'wrapper-profile/M3WrapperMath-integerReturn-BRANCH-1',BASE/'wrapper-controls'],800)
step('cfg-controls','test_cfg_evidence.py',[BASE/'m2-regression-v2/matrix',BASE/'cfg-controls'],800)
step('mcdc-controls','test_mcdc_evidence.py',[BASE/'m2-regression-v2/matrix',BASE/'mcdc-controls'],400)
step('extractor-controls-final','test_experience_evidence.py',[BASE/'m2-regression-v2/matrix',BASE/'extractor-controls-final'],250)
step('bounded-extractor-final','experience_bounded_gate.py',[build,BASE/'bounded-extractor-final'],400)
step('wrapper-typed-controls','test_wrapper_replay_contract.py',[],120)
step('bounded-source','checkpoint_bounded_oracle.py',[BASE/'bounded-source'],150)
step('reference-array-codecs','checkpoint_graph_witness.py',[build,BASE/'reference-array-codecs'],200)
step('wrapper-codecs','wrapper_graph_witness.py',[build,BASE/'wrapper-codecs'],200)
step('reference-source-witness','checkpoint_reference_witness.py',[build,BASE/'reference-source-witness'],350)
step('m2-source-witness','checkpoint_source_witness.py',[build,BASE/'m2-source-witness'],650)
status='PASS' if all(x['exitCode']==0 and x['captureStatus']=='CAPTURED' for x in checks) else 'BLOCKED'
h.write(BASE/'final-gate-summary.json',dict(schemaVersion=1,status=status,build=str(build),checks=checks,
    fullJUnitReceiptSha256=h.sha(build/'tests/receipt.json'),sourceInventorySha256=h.sha(build/'source-hashes.json'),
    mandatoryProfiles=dict(m2Primitive=176,m2Supplements=84,referenceStringArray=154,wrapperMath=138,newApi=32),
    policy='UNFILTERED_FULL_JUNIT_EXACT_BUILD;RAW_PARTIAL_UNCHANGED;ALL_PROFILES_AND_NEGATIVE_CONTROLS;NOT_MILESTONE_ACCEPTANCE'))
print('FINAL_GATE',status,flush=True);sys.exit(status!='PASS')
