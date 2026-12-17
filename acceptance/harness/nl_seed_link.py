"""Saved seed observation/source/trace validation. No SMT or coverage credit."""
from pathlib import Path
import hashlib,re
from nl_model_link import LinkError
from validate_replay_contract import read,graph,check as replay_check
from nl_trace_link import verify as trace_verify

def validate(root,input_id):
    root=Path(root);status=read(root/'run-status.json')
    if not re.fullmatch(r'input-[0-9]+',input_id):raise LinkError('seed input id')
    matches=[i for i in status['inputs'] if i['id']==input_id]
    if len(matches)!=1 or matches[0]['producer']!='seed':raise LinkError('seed provenance')
    seal=read(root/'producer-bundle.json')
    if seal.get('runId')!=status.get('runId') or seal.get('stageReport')!=status:raise LinkError('seed run/stage join')
    required=['run-status.json','producer-source.json','producer-config.json','method.txt','coverage-config.txt','cfg-source-map.txt']
    required += [n for n in seal['artifacts'] if n.startswith((input_id+'/', 'snapshot/','instrumented-source/','cfg-'))]
    for name in set(required):
        p=root/name;entry=seal['artifacts'].get(name)
        if Path(name).is_absolute() or '..' in Path(name).parts or '\\' in name:raise LinkError('seed artifact path')
        if not entry or entry.get('path')!=name or entry.get('runId')!=status['runId'] or not p.is_file() or any(x.is_symlink() for x in [p,*p.parents] if x.is_relative_to(root)):raise LinkError('seed missing/unsealed artifact: '+name)
        if entry.get('sha256')!=hashlib.sha256(p.read_bytes()).hexdigest():raise LinkError('seed artifact hash: '+name)
    for name,digest in read(root/'producer-source.json')['files'].items():
        p=root/'snapshot'/name
        if not p.is_file() or hashlib.sha256(p.read_bytes()).hexdigest()!=digest:raise LinkError('seed source closure hash')
    path=root/input_id;pre=graph(read(path/'pre-input-graph.json'))
    if pre['nodes'] or any(v['kind'] not in ('PRIMITIVE','NULL') or v['kind']=='PRIMITIVE' and v['bits']!='0' for v in pre['roots'].values()):raise LinkError('seed must be typed zero/null input')
    original=replay_check(path,required_schema=3);instrumented=replay_check(path/'branch-replay',required_schema=3)
    if read(path/'branch-replay/pre-input-graph.json')!=pre or read(path/'actual-post-state.json')!=read(path/'branch-replay/actual-post-state.json'):raise LinkError('seed original/instrumented disagreement')
    for invocation in (path,path/'branch-replay'):
        for stage in ('compile','replay'):
            receipt=dict(line.split('=',1) for line in (invocation/(stage+'-receipt.txt')).read_text().splitlines() if '=' in line)
            if receipt.get('exit')!='0' or receipt.get('finished')!='true' or receipt.get('failureKind')!='NONE':raise LinkError('seed unfinished invocation')
    trace=trace_verify(root,path,read(path/'replay-contract.json')['outcomeKind'])
    return dict(status='SCOPED_SEED_JAVA_SOURCE_TRACE_JOIN',inputId=input_id,original=original,instrumented=instrumented,cfg=trace,savedRunStages=status['stages'],
        assignment='NOT_APPLICABLE_SEED',coverage='NO_NEW_CREDIT',limits=['Saved observations only','No source/query equivalence or source-goal completeness proof','No run-stage upgrade'])
