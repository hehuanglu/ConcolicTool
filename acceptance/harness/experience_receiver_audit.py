"""Supplement full survey with exact resolved expression identities; no targets run."""
from pathlib import Path
import json,os,sys
import run_m0 as h
from experience_session import ROOT,BASE

build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip();classes=out/'classes'
r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,
    ROOT/'acceptance/harness/ExperienceInventory.java',ROOT/'acceptance/harness/ExperienceReceiverAudit.java'],ROOT,out/'compile',60)
assert not r['exitCode'] and not r['timedOut']
calls=[];fields=[]
for group in sorted((BASE/'data-copy').iterdir()):
    if not (group/'java').is_dir():continue
    r=h.command(['java','-cp',str(classes)+os.pathsep+cp,'jcat.frontend.ExperienceReceiverAudit',BASE/'data-copy',group/'java',out/group.name],ROOT,out/('capture-'+group.name),120)
    assert not r['exitCode'] and not r['timedOut']
    data=json.loads((out/group.name/'identities.json').read_text());calls.extend(data['calls']);fields.extend(data['fieldUsesIncludingInitialization'])
initial=json.loads((BASE/'capability-matrix-v1.json').read_text());old={(r['declarationId'].rsplit(':',1)[0],r['start'],r['bindingId']) for r in initial['exactApiMatrix']}
new={(r['file'],r['start'],r.get('bindingId')) for r in calls};assert old<=new,'INITIAL_CALL_SITES_MISSING'
h.write(out/'summary.json',dict(revision='experience-receiver-binding-v2',calls=calls,fieldUsesIncludingInitialization=fields,
    allInitialCallSitesJoined=True,additionalInitializationCalls=len(new-old),initialMatrixSha256=h.sha(BASE/'capability-matrix-v1.json'),
    exactBuildSourceInventorySha256=h.sha(build/'source-hashes.json'),policy='BINDING_AND_EXPRESSION_IDS;NO_TARGET_INVOCATION;NO_UNSUPPORTED_MOCK_OR_ALIAS_PROOF'))
print('BOUND_RECEIVER_CALLS',len(calls),'FIELD_USES',len(fields))
