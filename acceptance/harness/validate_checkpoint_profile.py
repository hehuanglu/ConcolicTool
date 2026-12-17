"""Complete profile inventory, query/stage verdicts and every uncovered-goal disposition."""
from pathlib import Path
import json,sys
import run_m0 as h
import validate_a03_profile as a
profile=Path(sys.argv[1]);run=Path(sys.argv[2]);out=Path(sys.argv[3]);data=json.loads(profile.read_text());identity=json.loads((run/'identity.json').read_text());assert identity['profileSha256']==h.sha(profile),'PROFILE_CHANGED'
records=[];query_counts={x:0 for x in ['SAT','UNSAT','UNKNOWN','ERROR']};missing=[];stages={};inputs=0
for case in data['cases']:
 for repeat in [1,2]:
  folder=run/(case['id']+'-'+str(repeat));report=json.loads((folder/'run-status.json').read_text());receipt=json.loads((run/('capture-'+folder.name)/'receipt.json').read_text())
  assert report['method']==case['method'] and receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted'],'FAILED_OR_MISSING_CASE'
  config=json.loads((folder/'producer-config.json').read_text());assert config['coverage']==case['mode'] and config['maxPaths']==100 and config['containerBound']==8 and config['stringUtf16Bound']==16 and config['callDepthBound']==3,'CONFIG_PROFILE_JOIN'
  assert h.sha(folder/'snapshot/src/main/java'/Path(case['fixture']).name)==case['fixtureSha256'],'SOURCE_PROFILE_JOIN'
  inputs+=len(report['inputs'])
  for q in report['queries']:query_counts[q['status']]+=1
  for stage,status in report['stages'].items():stages.setdefault(stage,{}).setdefault(status,0);stages[stage][status]+=1
  if repeat==1:
   nodes,edges,sites=a.read_graph(folder,case['mode']);by_edge={e['id']:e for e in edges}
   for kind,goal in [('EDGE',x) for x in report['coverage']['unwitnessedEdgeIds']]+[('MCDC',x) for x in report['coverage']['missingMcdcConditions']]:
    node=nodes[by_edge[goal]['source']] if kind=='EDGE' else nodes[goal.split('|')[1]]
    # Bound explains incompleteness, never an infeasibility claim.
    disposition='BOUND_NOT_COMPLETION_OR_INFEASIBILITY' if report['coverage']['bounded'] else 'UNRESOLVED_MISSING_WITNESS'
    missing.append(dict(case=case['id'],kind=kind,goal=goal,sourceText=node['text'],disposition=disposition,evidence=str(folder/'run-status.json')))
   if report['coverage']['bounded']:
    for b in report['boundedPaths']:missing.append(dict(case=case['id'],kind='BOUNDED_ATTEMPT',goal=b['boundNode'],disposition='BOUND_NOT_COMPLETION_OR_INFEASIBILITY',reason=b['reason'],evidence=str(folder/b['id']/'bound.txt')))
  records.append(dict(case=case['id'],repeat=repeat,coverage=report['coverage'],stages=report['stages'],inputs=len(report['inputs']),queries=len(report['queries'])))
assert len(records)==len(data['cases'])*2 and records,'INCOMPLETE_PROFILE'
payload=dict(schemaVersion=1,profileSha256=h.sha(profile),configurations=len(data['cases']),runs=len(records),inputs=inputs,queryStatuses=query_counts,stageCounts=stages,records=records,goalDispositions=missing,unresolvedGoals=sum(x['disposition']=='UNRESOLVED_MISSING_WITNESS' for x in missing),mandatoryBuildEligible=identity['eligibleForFinalGate'],checkpoint='PENDING_FULL_JUNIT_GATE' if not identity['eligibleForFinalGate'] else 'REVIEW_PENDING',policy='RAW_PARTIAL_UNCHANGED;NO_GOAL_REMOVAL;NO_M6_DETERMINISM_CLAIM')
h.write(out,payload);print(json.dumps({k:v for k,v in payload.items() if k not in {'records','goalDispositions'}}));sys.exit(bool(payload['unresolvedGoals'] or query_counts['UNKNOWN'] or query_counts['ERROR']))
