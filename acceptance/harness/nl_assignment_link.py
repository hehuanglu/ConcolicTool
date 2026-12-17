"""Raw SAT assignment -> immutable pre-input heap -> saved Java observations.

Accepted inputs only. Never attaches an unrelated accepted Java trace to a
rejected prefix candidate. Missing evidence remains missing, not a seed.
"""
from pathlib import Path
import re,hashlib
from nl_model_link import LinkError, expressions
from nl_smt_check import BV, Unsupported, check, model, sort
from validate_replay_contract import graph, read, check as replay_check, expected

def default(wanted):
    if wanted=='Bool': return False
    if wanted=='Int': return 0
    if wanted==('SEQ16',): return ()
    if isinstance(wanted,tuple) and wanted[0]=='BV': return BV(wanted[1],0)
    raise Unsupported('decoder completion sort')

def join_graph(data, env):
    graph(data)
    completed=[];checked=[]
    def fetch(name,wanted):
        if name not in env:
            completed.append(name);return default(wanted)
        value=env[name]
        from nl_smt_check import typed
        if not typed(value,wanted): raise LinkError('model/heap sort: '+name)
        checked.append(name);return value
    prefixes=set()
    for name,v in data['roots'].items():
        if '#' not in name: raise LinkError('missing binding identity')
        prefixes.add(name.split('#',1)[0])
        wanted='Bool' if v['type']=='boolean' else ('BV',64 if v['type']=='long' else 32)
        value=fetch(name,wanted)
        bits=int(value) if type(value)==bool else value.signed
        expected_bits=0 if v['kind']=='NULL' else int(v['bits']) if v['kind']=='PRIMITIVE' else int(v['id'].removeprefix('pool:'))
        if bits!=expected_bits: raise LinkError('model/input root disagreement: '+name)
    if len(prefixes)!=1: raise LinkError('mixed method binding roots')
    prefix=next(iter(prefixes))+'/reference-pool/'
    for ident,node in data['nodes'].items():
        if not re.fullmatch(r'pool:[1-9][0-9]*',ident): raise LinkError('input object identity')
        key=prefix+ident[5:]+'/'
        if node['type']=='java.lang.String':
            value=fetch(key+'content',('SEQ16',))
            if [v.bits for v in value]!=node['units']: raise LinkError('raw UTF16/input heap disagreement: '+ident)
        elif node['type'] in ('java.lang.Integer','java.lang.Boolean','java.lang.Character'):
            wanted='Bool' if node['type']=='java.lang.Boolean' else ('BV',16 if node['type']=='java.lang.Character' else 32)
            value=fetch(key+'payload',wanted)
            bits=int(value) if type(value)==bool else value.bits if value.width==16 else value.signed
            if str(bits)!=node['elements'][0]['bits']: raise LinkError('boxed payload/input heap disagreement: '+ident)
        elif node['type'].endswith('[]'):
            length=fetch(key+'length',('BV',32)).signed
            if length!=len(node['elements']): raise LinkError('raw length/input heap disagreement: '+ident)
            for i,element in enumerate(node['elements']):
                value=fetch(key+'element/'+str(i),('BV',64 if element['type']=='long' else 32))
                if str(value.signed)!=element['bits']: raise LinkError('raw element/input heap disagreement: '+ident+'/'+str(i))
        else: raise Unsupported('List linkage development paused')
    return {'status':'RAW_ASSIGNMENT_PRE_INPUT_HEAP_LINKED','checkedVariables':sorted(set(checked)),
            'decoderZeroCompletion':sorted(set(completed)),'aliasClasses':{
                ident:sorted(n for n,v in data['roots'].items() if v.get('id')==ident) for ident in data['nodes']}}

def validate(root,input_id):
    root=Path(root);status=read(root/'run-status.json')
    if not re.fullmatch(r'input-[0-9]+',input_id): raise LinkError('input id')
    matches=[i for i in status['inputs'] if i['id']==input_id]
    if len(matches)!=1: raise LinkError('input provenance missing/duplicate')
    item=matches[0];query=item['producer']
    if not re.fullmatch(r'query-[0-9]+',query): raise Unsupported('seed has no raw SAT assignment')
    # Check the actual bytes that this join consumes; this is intentionally
    # narrower than the separate all-artifact producer validator.
    seal=read(root/'producer-bundle.json')
    if seal.get('runId')!=status.get('runId') or seal.get('stageReport')!=status: raise LinkError('producer run/stage join')
    prefixes=(query+'/',input_id+'/', 'snapshot/', 'instrumented-source/')
    required=['run-status.json','producer-source.json','producer-config.json','method.txt','coverage-config.txt','cfg-source-map.txt']
    required += [name for name in seal['artifacts'] if name.startswith(prefixes) or name.startswith('cfg-')]
    for name in set(required):
        path=Path(name)
        if path.is_absolute() or '..' in path.parts or '\\' in name: raise LinkError('artifact path')
        p=root/path;entry=seal['artifacts'].get(name)
        if not entry or entry.get('path')!=name or entry.get('runId')!=status['runId'] or not p.is_file() or any(x.is_symlink() for x in [p,*p.parents] if x.is_relative_to(root)): raise LinkError('missing/unsealed artifact: '+name)
        if entry.get('sha256')!=hashlib.sha256(p.read_bytes()).hexdigest(): raise LinkError('artifact hash mismatch: '+name)
    sources=read(root/'producer-source.json')
    for name,digest in sources['files'].items():
        p=root/'snapshot'/name
        if not p.is_file() or hashlib.sha256(p.read_bytes()).hexdigest()!=digest: raise LinkError('source closure hash')
    q=root/query;p=root/input_id
    if (q/'status.txt').read_text().splitlines()[0]!='SAT' or not any(i['id']==query and i['status']=='SAT' for i in status['queries']): raise LinkError('producer not SAT')
    smt=(q/'constraints.smt2').read_text();raw=(q/'model.txt').read_text()
    completion={n[1]:default(sort(n[3])) for n in expressions(smt) if isinstance(n,list) and n and n[0]=='declare-fun' and len(n)==4}
    satisfaction,env=check(smt,raw,completion)
    pre=read(p/'pre-input-graph.json');heap=join_graph(pre,env)
    original=replay_check(p,required_schema=3);instrumented=replay_check(p/'branch-replay',required_schema=3)
    if read(p/'branch-replay/pre-input-graph.json')!=pre: raise LinkError('original/instrumented input differs')
    if read(p/'actual-post-state.json')!=read(p/'branch-replay/actual-post-state.json'): raise LinkError('original/instrumented outcome differs')
    for invocation in (p,p/'branch-replay'):
        for stage in ('compile','replay'):
            receipt=dict(line.split('=',1) for line in (invocation/(stage+'-receipt.txt')).read_text().splitlines() if '=' in line)
            if receipt.get('exit')!='0' or receipt.get('finished')!='true' or receipt.get('failureKind')!='NONE': raise LinkError('invocation receipt not complete')
    from nl_trace_link import verify as trace_verify
    cfg=trace_verify(root,p,read(p/'replay-contract.json')['outcomeKind'])
    return {'status':'SCOPED_SAT_HEAP_JAVA_JOIN','queryId':query,'inputId':input_id,
            'assignment':satisfaction,'heap':heap,'original':original,'instrumented':instrumented,
            'cfg':cfg,'savedRunStages':status['stages'],
            'missingFinalRunArtifacts':[name for name in ('cfg-goals.txt','mcdc-witnesses.txt','result.txt') if not (root/name).is_file()],
            'limits':['Per-input linkage never upgrades a failed or partial run or missing goal accounting',
                'No independent constraint-to-source equivalence proof',
                'No false-UNSAT proof','Selected trace scope only; no rejected-candidate Java join']}
