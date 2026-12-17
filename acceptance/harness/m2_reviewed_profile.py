"""Validation producer: attach reviewed specifications before fresh CLI launch.

Keep the CLI's honest NOT_ATTACHED/NOT_CLAIMED policy; the outer producer binds
its independently authored oracle to each immutable CLI bundle without edits.
"""
from pathlib import Path
import json
import shutil
import sys
import run_m0 as h
import change_session as capture
import validate_producer_bundle as bundle

ROOT=h.ROOT;BASE=ROOT/'acceptance/runs/m2-closure-20260927'
BUILD=ROOT/'acceptance/runs/m2-closure-final-v2-20260927'
phase=sys.argv[1]
assert phase in {'matrix','supplement'}
meta=BASE/(phase+'-reviewed-producer')
profile=ROOT/('acceptance/runs/m2-closure-full-profile-20260927' if phase=='matrix' else 'acceptance/runs/m2-closure-supplement-20260927')
if len(sys.argv)==2:
    names=['acceptance/harness/m2_reviewed_profile.py','acceptance/harness/validate_producer_bundle.py',
        'acceptance/harness/m2_closure_session.py','acceptance/harness/m2_closure_supplement.py',
        'acceptance/harness/run_m2_profile.py','acceptance/harness/m2_gap_disposition.py',
        'acceptance/runs/m2-closure-20260927/full-golden-v4.json','acceptance/M2_CLOSURE_CHANGE.md',
        'ACCEPTANCE_CRITERIA.md','FINAL_APPROVAL.md',*capture.TOOLS]
    names += [str(p.relative_to(ROOT)) for p in sorted((ROOT/'acceptance/fixtures').glob('*.java'))]
    names += [str(p.relative_to(ROOT)) for p in sorted((ROOT/'finaltool/src').rglob('*')) if p.is_file()]
    result,code=capture.run(ROOT,str((BASE/(phase+'-reviewed-capture')).relative_to(ROOT)),names,
        [sys.executable,'-B','acceptance/harness/m2_reviewed_profile.py',phase,'child'],1900)
    print(result['status'],code);sys.exit(code)
meta.mkdir();specs=meta/'specifications';specs.mkdir()
for name in ['acceptance/runs/m2-closure-20260927/full-golden-v4.json','acceptance/M2_CLOSURE_CHANGE.md',
             'acceptance/harness/m2_gap_disposition.py','ACCEPTANCE_CRITERIA.md','FINAL_APPROVAL.md']:
    shutil.copyfile(ROOT/name,specs/Path(name).name)
source_assertions=specs/'source-assertions';source_assertions.mkdir()
for name in ['NumericCompositionTest','UninitializedLocalTest','DefiniteAssignmentTraceTest','BooleanTraceTest','ArithmeticTraceTest']:
    shutil.copyfile(ROOT/'finaltool/src/test/java/jcat/domain'/(name+'.java'),source_assertions/(name+'.java'))
frozen=bundle.inventory(specs)
h.write(meta/'launch-specification.json',dict(schema='jcat-m2-reviewed-validation-producer',schemaVersion=1,
    oracleRevision='m2-a03-closure-v4-and-primitive-source-assertions',specifications=frozen,
    reviewer='ASSISTANT_UNDER_RECORDED_USER_TECHNICAL_DELEGATION',userMilestoneSignoff='NOT_CLAIMED',
    sourceInventorySha256=h.sha(BUILD/'source-hashes.json'),testReceiptSha256=h.sha(BUILD/'tests/receipt.json'),
    scope='M2_PRIMITIVE_STRUCTURAL_GOLDEN_AND_SOURCE_REPLAY;NOT_FULL_GRAPH_EQUIVALENCE',
    policy='ATTACH_BEFORE_EXECUTION;PRESERVE_CLI_ORACLE_STATUS'))
args=[sys.executable,'-B','acceptance/harness/m2_closure_session.py','matrix'] if phase=='matrix' else [sys.executable,'-B','acceptance/harness/m2_closure_supplement.py']
r=h.command(args,ROOT,meta/'execution',1800)
assert bundle.inventory(specs)==frozen,'SPECIFICATION_CHANGED_DURING_PROFILE'
records=[]
for folder in sorted(p.parent for p in profile.glob('*/run-status.json')):
    checked=bundle.check(folder);data=bundle.read(folder/'producer-bundle.json')
    records.append(dict(run=folder.name,runId=data['runId'],producerBundleSha256=h.sha(folder/'producer-bundle.json'),
        sourceSha256=h.sha(folder/'producer-source.json'),configSha256=h.sha(folder/'producer-config.json'),
        toolchainSha256=h.sha(folder/'producer-toolchain.json'),oracleSpecificationSha256=h.sha(meta/'launch-specification.json'),
        stages=checked['stages'],oracleVerdict='REQUIRES_SEPARATE_GOLDEN_TRACE_AND_GOAL_REVIEW'))
h.write(meta/'reviewed-bundle.json',dict(schema='jcat-m2-reviewed-validation-bundle',schemaVersion=1,
    specifications=frozen,launchSpecificationSha256=h.sha(meta/'launch-specification.json'),runs=records,
    subprocess=r,scope='OUTER_VALIDATION_PRODUCER_LINKS;CLI_ARTIFACTS_UNMODIFIED',semanticCertification='NOT_CLAIMED'))
print(json.dumps(dict(phase=phase,runs=len(records),producerIntegrity='CONSISTENT',exitCode=r['exitCode'])))
sys.exit(r['exitCode'] or int(r['timedOut'] or r['interrupted']))
