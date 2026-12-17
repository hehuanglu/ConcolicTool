"""Read-only v1 scheduling/provenance consistency. Historical absence stays implicit prefix."""
import json,re
PREFIX='prefix-negation';DIRECTED='legacy-coverage-directed'
def validate(folder,read,sha):
 config=read(folder/'producer-config.json');report=read(folder/'run-status.json')
 if 'explorationSchemaVersion' not in config:
  assert 'explorationAlgorithm' not in config and not any(key in report for key in ['explorationSchemaVersion','explorationAlgorithm','algorithmRevision']),'PARTIAL_ALGORITHM_METADATA'
  return {'algorithm':PREFIX,'metadata':'HISTORICAL_IMPLICIT_DEFAULT'}
 assert config['explorationSchemaVersion']==report.get('explorationSchemaVersion')==1,'EXPLORATION_SCHEMA'
 algorithm=config['explorationAlgorithm'];assert algorithm in [PREFIX,DIRECTED],'UNKNOWN_EXPLORATION_ALGORITHM'
 assert report.get('explorationAlgorithm')==algorithm,'ALGORITHM_REPORT_OWNERSHIP'
 assert config['explorationArtifact']=='producer-exploration.json','EXPLORATION_ARTIFACT'
 metadata=read(folder/'producer-exploration.json');assert metadata['schemaVersion']==1 and metadata['explorationAlgorithm']==algorithm,'ALGORITHM_POLICY_OWNERSHIP'
 revision='prefix-negation-v1' if algorithm==PREFIX else 'legacy-directed-v1'
 assert config['algorithmRevision']==report.get('algorithmRevision')==metadata['algorithmRevision']==revision,'ALGORITHM_REVISION'
 assert config['explorationPolicySha256']==sha(folder/'producer-exploration.json'),'EXPLORATION_POLICY_HASH'
 policy=metadata['policy'];assert policy['schemaVersion']==1 and policy['revision']==revision and policy['seed']==0 and policy['seedInput']=='ReferenceInputs.seed' and policy['boundedExpansion'] is False,'EXPLORATION_POLICY'
 if algorithm==PREFIX:return {'algorithm':algorithm,'metadata':'EXPLICIT_V1'}
 expected=dict(schemaVersion=1,revision=revision,seed=0,randomPercent=20,weight='1/(1+penalty)',successorOrder='EDGE_ID_ASCENDING_BEFORE_SEEDED_PERMUTATION',retryQueriesPerGoalRound=5,maxPlannerSteps=10000,seedInput='ReferenceInputs.seed',boundedExpansion=False,constraints='INPUT_DOMAIN_AND_VERIFIED_OBSERVED_PREFIX_NEGATION')
 assert policy==expected,'DIRECTED_POLICY'
 def unique(pairs):
  value={}
  for key,item in pairs:
   if key in value:raise ValueError('DUPLICATE_DIRECTED_EVENT_KEY')
   value[key]=item
  return value
 events=[json.loads(line,object_pairs_hook=unique,parse_constant=lambda x:(_ for _ in ()).throw(ValueError('NONFINITE_DIRECTED_EVENT'))) for line in (folder/'directed-events.jsonl').read_text().splitlines()]
 assert [e['sequence'] for e in events]==list(range(len(events))),'DIRECTED_EVENT_ORDER'
 edges={};nodes={};entry=None
 cfg=next(folder.glob('cfg-BRANCH.txt'),None) or next(folder.glob('cfg-MCDC.txt'),None)
 if cfg:
  for line in cfg.read_text().splitlines():
   f=line.split('\t')
   if line.startswith('entry='):entry=line.split('=',1)[1]
   if f[0]=='EDGE':edges[f[1]]=dict(source=f[2],target=f[3],kind=f[4],goal=f[6]=='goal=true')
   elif f[0]=='NODE':nodes[f[1]]=dict(kind=f[2],start=int(f[4]))
 verified=set();requested={};results={};finishes=[]
 for event in events:
  kind=event['event']
  if kind=='START':assert event['sequence']==0 and event['policy']==policy,'DIRECTED_START_POLICY'
  elif kind=='VERIFIED':
   i=event['input'];assert i==len(verified),'DIRECTED_VERIFIED_ORDER'
   path=folder/f'input-{i}';assert (path/'branch-replay/trace-verdict.txt').is_file(),'DIRECTED_UNVERIFIED_SOURCE'
   assert event['cfgEdges']==(path/'cfg-edge-trace.txt').read_text().splitlines(),'DIRECTED_ACTUAL_EDGES'
   verified.add(i)
  elif kind=='QUERY_REQUEST':
   q=event['query'];assert q==len(requested),'DIRECTED_QUERY_ORDER'
   assert event['sourceInput'] in verified,'DIRECTED_UNVERIFIED_FRONTIER'
   path=folder/f"input-{event['sourceInput']}";source=next(x for x in report['inputs'] if x['id']==path.name)
   assert source['producer']==('seed' if event['sourceProducerQuery']==-1 else 'query-'+str(event['sourceProducerQuery'])),'DIRECTED_SOURCE_PROVENANCE'
   decisions=[]
   for line in (path/'model-trace.txt').read_text().splitlines():
    match=re.match(r'^(.*)=(true|false):(.*)$',line)
    if match:decisions.append((match[1],match[2]=='true',match[3]))
   index=event['decisionIndex'];assert 0<=index<len(decisions),'DIRECTED_DECISION_INDEX'
   site,taken,term=decisions[index];assert site==event['site'],'DIRECTED_SITE'
   assert event['occurrence']==sum(d[0]==site for d in decisions[:index]),'DIRECTED_OCCURRENCE'
   prefix=[site+'='+str((not taken) if i==index else taken).lower() for i,(site,taken,term) in enumerate(decisions[:index+1])]
   assert event['expectedPrefix']==prefix,'DIRECTED_PREFIX_DIRECTION'
   constraints=[term if taken else '(BOOL ! ['+term+'])' for site,taken,term in decisions[:index]]
   current=term if taken else '(BOOL ! ['+term+'])';constraints.append('(BOOL ! ['+current+'])')
   query=folder/f'query-{q}/constraints-requested.txt'
   if query.exists():assert query.read_text().strip().endswith(', '.join(constraints)+']'),'DIRECTED_PREFIX_CONSTRAINTS'
   elif report['stages']['process']=='PASS':raise AssertionError('DIRECTED_QUERY_NOT_PRODUCED')
   route=event['route'];assert route,'DIRECTED_ROUTE_REQUIRED'
   assert edges.get(route[0],{}).get('source')==entry,'DIRECTED_ROUTE_ENTRY'
   previous=None;loop_counts={};bounds=read(folder/'producer-execution-bounds.json')
   for edge_id in route:
    assert edge_id in edges,'DIRECTED_ROUTE_EDGE';edge=edges[edge_id]
    if previous is not None:assert previous==edge['source'],'DIRECTED_ROUTE_CONTINUITY'
    previous=edge['target'];node=nodes[edge['source']]
    if node['kind'] in ['LOOP','DO_LOOP'] and edge['kind']=='TRUE':
     count=loop_counts.get(edge['source'],1 if node['kind']=='DO_LOOP' else 0)+1;loop_counts[edge['source']]=count
     assert count<=bounds['loopLimitsBySourceStart'].get(str(node['start']),3),'DIRECTED_ROUTE_LOOP_BOUND'
   target=event['target']
   assert (target in edges and edges[target]['goal'] and route[-1]==target) or ('|' in target and previous==target.split('|',1)[1]),'DIRECTED_ROUTE_TARGET'
   requested[q]=event
  elif kind=='QUERY_RESULT':
   q=event['query'];assert q in requested and q not in results,'DIRECTED_RESULT_OWNERSHIP'
   actual=next(x for x in report['queries'] if x['id']=='query-'+str(q))
   assert actual['status']==event['status'],'DIRECTED_SOLVER_STATUS';results[q]=event['status']
  elif kind=='BOUNDED':
   assert any(x['producer']==('seed' if event['producerQuery']==-1 else 'query-'+str(event['producerQuery'])) for x in report['boundedPaths']),'DIRECTED_BOUNDED_PROVENANCE'
  elif kind=='FINISH':finishes.append(event)
 if report['stages']['process']=='PASS':
  assert len(finishes)==1 and finishes[0]==read(folder/'directed-goals.json'),'DIRECTED_GOAL_LEDGER'
  finish=finishes[0];assert finish['stopReason']==report['explorationStopReason'],'DIRECTED_STOP_OWNERSHIP'
  assert set(requested)==set(results)==set(range(len(report['queries']))),'DIRECTED_QUERY_INVENTORY'
  ledger={g['goal']:g for g in finish['goals']};actual_goals={}
  for line in (folder/'cfg-goals.txt').read_text().splitlines():
   f=line.split('\t')
   if len(f)==2:actual_goals[f[0]]=f[1]
  if config['coverage']=='MCDC':
   for line in (folder/'mcdc-witnesses.txt').read_text().splitlines():
    f=line.split('\t')
    if f[0] in ['WITNESS','NOT_WITNESSED']:actual_goals[f[1]+'|'+f[2]]='WITNESSED' if f[0]=='WITNESS' else 'NOT_WITNESSED'
  attempts={}
  for q,event in requested.items():attempts[event['target']]=attempts.get(event['target'],0)+1
  for goal,row in ledger.items():assert row['attempts']==attempts.get(goal,0) and row['round']==row['attempts']//5,'DIRECTED_RETRY_ACCOUNTING'
  cache={(folder/f'query-{q}/constraints-requested.txt').read_text().strip():results[q] for q in requested}
  assert finish['queryCache']==cache,'DIRECTED_QUERY_CACHE_STATUS'
  assert {k:v['status'] for k,v in ledger.items()}==actual_goals,'DIRECTED_FAKE_COVERAGE_OR_MISSING_GOAL'
  if finish['stopReason']=='GOALS_WITNESSED':assert all(g['status']=='WITNESSED' for g in ledger.values()),'DIRECTED_PREMATURE_STOP'
 return {'algorithm':algorithm,'metadata':'EXPLICIT_V1','events':len(events),'queries':len(requested)}
