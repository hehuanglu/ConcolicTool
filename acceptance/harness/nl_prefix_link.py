"""Independent rejected-prefix model/typed-input/heap and SMT satisfaction join.

Does not invent a matching Java replay for the rejected candidate.
"""
import re
from nl_model_link import LinkError,expressions
from nl_smt_check import BV,model,check,sort,typed as has_sort
from nl_assignment_link import default,join_graph

def verify(root,prefix,read_json):
    q=prefix.get('queryId')
    if not isinstance(q,str) or not re.fullmatch(r'query-[0-9]+',q): raise LinkError('invalid raw model query')
    path=root/q
    for name in ('model.txt','constraints.smt2','status.txt'):
        p=path/name
        if not p.is_file() or p.is_symlink(): raise LinkError('missing raw model/query artifact: '+name)
    if (path/'status.txt').read_text().splitlines()[0]!='SAT': raise LinkError('raw model query not SAT')
    raw=(path/'model.txt').read_text();smt=(path/'constraints.smt2').read_text()
    env,_=model(raw);values=prefix.get('typedModel');concrete=prefix.get('concreteInput')
    if not isinstance(values,dict) or not values: raise LinkError('missing typed model')
    if not isinstance(concrete,dict) or set(values)!=set(concrete): raise LinkError('typed model/concrete input keys differ')
    decoded={};completion=[];sequence_carriers=[]
    for name,value in values.items():
        if not isinstance(value,dict): raise LinkError('typed model schema')
        kind=value.get('sort')
        if kind=='STRING_SEQ':
            units=value.get('units')
            if set(value)!={'sort','units'} or not isinstance(units,list) or len(units)>16 or any(type(u)!=int or not 0<=u<=65535 for u in units): raise LinkError('typed model UTF16')
            wanted=('SEQ16',);v=tuple(BV(16,u) for u in units)
            # Historical concreteInput carries a scalar0 placeholder. Content
            # evidence is the typed units+raw model+graph, not STRING_SEQ:0.
            if concrete[name]!='STRING_SEQ:0': raise LinkError('sequence carrier disagreement')
            sequence_carriers.append(name)
        else:
            if set(value)!={'sort','bits'} or kind not in ('BOOL','INT32','INT64','CHAR16','REFERENCE'): raise LinkError('unsupported typed model linkage: '+name)
            bits=value.get('bits')
            if not isinstance(bits,str) or not re.fullmatch(r'-?(0|[1-9][0-9]*)',bits): raise LinkError('typed model bits invalid: '+name)
            number=int(bits)
            if kind=='BOOL':
                if number not in (0,1): raise LinkError('typed Bool range')
                wanted='Bool';v=bool(number)
            else:
                width=64 if kind=='INT64' else 16 if kind=='CHAR16' else 32;wanted=('BV',width)
                if not (0<=number<65536 if kind=='CHAR16' else -(1<<(width-1))<=number<(1<<(width-1))): raise LinkError('typed BV range')
                v=BV(width,number&((1<<width)-1))
            if concrete[name]!=kind+':'+bits: raise LinkError('typed model/concrete input disagreement: '+name)
        if name in env:
            if not has_sort(env[name],wanted) or env[name]!=v: raise LinkError('raw model/typed model disagreement: '+name)
        elif v!=default(wanted): raise LinkError('raw model variable missing/nonzero completion: '+name)
        else: completion.append(name)
        decoded[name]=v
    for name,v in env.items():
        if name!='seq.nth_u' and name not in decoded: raise LinkError('raw model variable missing from typed model: '+name)
    input_path=root/'prefix-input-graph.json'
    if not input_path.is_file() or input_path.is_symlink(): raise LinkError('missing input graph')
    try:heap=join_graph(read_json(input_path),decoded)
    except (OSError,AssertionError,ValueError,KeyError,TypeError) as e: raise LinkError('typed model/input graph disagreement: '+str(e))
    declared={n[1]:sort(n[3]) for n in expressions(smt) if isinstance(n,list) and n and n[0]=='declare-fun' and len(n)==4}
    if not set(declared)<=set(decoded): raise LinkError('SMT symbol missing from typed model')
    satisfaction,_=check(smt,raw,decoded)
    return {'status':'RAW_TYPED_REFERENCE_HEAP_AND_SMT_LINKED','queryId':q,'variables':len(decoded),
            'decoderZeroCompletion':sorted(completion),'sequenceScalarCarrierPlaceholders':sequence_carriers,
            'heap':heap,'assignment':satisfaction,'javaJoin':'NOT_PRODUCED_FOR_REJECTED_CANDIDATE',
            'scope':'NO_CONSTRAINT_SOURCE_EQUIVALENCE_OR_JAVA_CORRECTNESS_CLAIM'}
