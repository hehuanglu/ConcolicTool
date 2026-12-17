"""Identity reuse for complete exact-build API runs and reviewed source arguments."""
from pathlib import Path
import json,sys
import run_m0 as h
from experience_session import ROOT,BASE

build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
phase=BASE/'new-api-profile';raw=BASE/'new-api-validation-red';proof=BASE/'constant-source-argument-green'
profile=ROOT/'acceptance/profiles/experience-small-v1.json'
for label in ['new-api-profile','new-api-validation-red','constant-source-argument-green']:
    capture=json.loads((BASE/(label+'-capture')/'phase.json').read_text())
    assert capture['status']=='CAPTURED' and not capture['changedDuringRun']
    assert capture['process']['exitCode']==(1 if label=='new-api-validation-red' else 0)
    # Presentation/orchestration additions are independent; semantic inputs remain exact.
    for name,sha in capture['before'].items():
        if name.startswith(('finaltool/','acceptance/fixtures/','acceptance/profiles/')) or name=='JAVA_SEMANTICS_PROFILE.md':assert h.sha(ROOT/name)==sha,'REUSED_SEMANTIC_INPUT_CHANGED'
identity=json.loads((phase/'identity.json').read_text());assert identity['build']==str(build) and identity['eligibleForFinalGate']
assert identity['sourceInventorySha256']==h.sha(build/'source-hashes.json') and identity['profileSha256']==h.sha(profile)
summary=json.loads((proof/'summary.json').read_text());assert summary['status']=='SCOPED_GATE_PASS_WITH_REVIEWED_SOURCE_ARGUMENTS'
assert summary['rawProfileValidationExitCode']==1 and summary['rawProfileReportSha256']==h.sha(raw/'profile.json')
assert summary['proofCheckerSha256']==h.sha(ROOT/'acceptance/harness/experience_constant_dispositions.py')
assert summary['bindingCheckerSha256']==h.sha(ROOT/'acceptance/harness/ExperienceConstantGoalProof.java')
assert len(summary['controls'])==8 and all(c['rejected'] for c in summary['controls'])
assert len(summary['resolvedSourceArguments'])==3 and summary['originalGoalInventoryAndRawPartialPreserved']
checks=json.loads((raw/'summary.json').read_text());assert all(c['exitCode']==(1 if c['label']=='profile' else 0) and not c.get('timedOut') for c in checks['checks'])
assert checks['validatorHashes']=={n:h.sha(ROOT/'acceptance/harness'/n) for n in checks['validatorHashes']}
assert len(json.loads((phase/'summary.json').read_text())['checks'])==32
h.write(out/'summary.json',dict(status='SCOPED_VALIDATED_WITH_SOURCE_GOAL_DISPOSITIONS',build=str(build),
    completeJobs=32,rawProfileExitCode=1,rawProfileValidation=str(raw),sourceArguments=str(proof),
    sourceArgumentSummarySha256=h.sha(proof/'summary.json'),rawValidatorSummarySha256=h.sha(raw/'summary.json'),
    identityReuse='PRODUCT_FIXTURE_PROFILE_ORACLE_AND_REPLAY_CONTRACT_IDENTICAL;DOC_CHECKER_ONLY_DISPOSITION_ADDITION',
    policy='NO_GOAL_REMOVAL_NO_RAW_REWRITE_NO_ENGINE_INFEASIBILITY_PROOF_NO_SELECTED_TEST_SUBSTITUTION'))
print('COMPLETE_NEW_API_PROFILE_REUSED;STRUCTURAL_CHECKS_AND_SOURCE_DISPOSITIONS_VALID')
