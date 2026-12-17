"""Require executed, typed instrumented goal evidence for EXP-005 confirmation."""
from pathlib import Path
from validate_replay_contract import check,read
from diagnostic_packet import local,sha

def validate(root,evidence,run_id):
 root=Path(root);witness=evidence['javaWitness'];proof=read(local(root,witness['proof']))
 assert proof['schemaVersion']==1 and proof['runId']==run_id and proof['goal']==evidence['missingGoal'],'WITNESS_RUN_GOAL_JOIN'
 for kind in ['source','config','cfg']:
  assert proof[kind+'Hash']==evidence[kind+'Hash']==sha(local(root,evidence[kind+'Path'])),'WITNESS_IDENTITY_JOIN'
 folder=local(root,proof['replayFolder']);check(folder,required_schema=3)
 assert witness['receipt']==str((folder/'replay-receipt.txt').relative_to(root)),'WITNESS_RECEIPT_JOIN'
 for stage in ['compile','replay']:
  receipt=dict(line.split('=',1) for line in (folder/(stage+'-receipt.txt')).read_text().splitlines())
  assert receipt['exit']=='0' and receipt['finished']=='true','WITNESS_PROCESS_INCOMPLETE'
 cfg=local(root,evidence['cfgPath']).read_text().splitlines()
 edge=next(line.split('\t') for line in cfg if line.startswith('EDGE\t'+proof['goal']+'\t'))
 decision=next(line.split('\t')[2] for line in cfg if line.startswith('DECISION_SITE\t'+edge[2]+'\t'))
 assert edge[4] in {'TRUE','FALSE'} and 'goal=true' in edge,'WITNESS_NOT_BOOLEAN_GOAL'
 wanted=decision+'='+edge[4].lower()
 trace=local(root,proof['tracePath']);assert trace==folder/'branch-trace.txt','WITNESS_TRACE_FOLDER'
 assert wanted in trace.read_text().splitlines(),'WITNESS_GOAL_NOT_TRAVERSED'
 return dict(goal=proof['goal'],event=wanted,verdict='EXECUTION_LINK_CONSISTENT_NOT_SEMANTIC_CERTIFICATION')
