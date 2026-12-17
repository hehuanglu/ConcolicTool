"""Read-only same-run prefix incident packets; never executes saved commands."""
import json,hashlib,re
from pathlib import Path
from validate_replay_contract import read,graph
from source_spans import source_span

def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def local(root,name):
 p=Path(name)
 assert name and not p.is_absolute() and '..' not in p.parts and '\\' not in name,'PACKET_PATH'
 dest=root/p
 assert not any(x.is_symlink() for x in [dest,*dest.parents] if x.is_relative_to(root)),'PACKET_SYMLINK'
 return dest

def divergence(expected,actual):
 def events(lines):
  counts={};out=[]
  for line in lines:
   node,taken=line.rsplit('=',1);assert node and taken in {'true','false'},'PACKET_DECISION'
   counts[node]=counts.get(node,0)+1;out.append(dict(node=node,occurrence=counts[node],taken=taken))
  return out
 e,a=events(expected),events(actual)
 for i,wanted in enumerate(e):
  seen=a[i] if i<len(a) else None
  if wanted!=seen:return dict(index=i,expected=wanted,actual=seen)
 raise ValueError('NO_REQUESTED_PREFIX_DIVERGENCE')

def build(root):
 root=Path(root).resolve();status=read(root/'run-status.json');prefix=read(root/'prefix-replay.json')
 events=[json.loads(line) for line in (root/'failure-events.jsonl').read_text().splitlines() if line]
 event=next(e for e in events if e['code']=='SOL-005')
 query=event['queryId'];assert re.fullmatch(r'query-[0-9]+',query) and prefix['queryId']==query,'PACKET_QUERY_JOIN'
 assert event['runId']==status['runId'] and any(q['id']==query and q['status']=='SAT' for q in status['queries']),'PACKET_RUN_QUERY_JOIN'
 assert (root/query/'status.txt').read_text().splitlines()[0]=='SAT','PACKET_SAT'
 hashes={};missing=[]
 names=['producer-bundle.json','producer-source.json','producer-config.json','producer-toolchain.json','structured-ir.txt','cfg-source-map.txt','prefix-replay.json','prefix-input-graph.json',query+'/status.txt',query+'/constraints.smt2',query+'/constraints-requested.txt',query+'/model.txt']
 for name in names:
  p=local(root,name)
  if p.is_file():hashes[name]=sha(p)
  else:missing.append(name)
 if (root/'producer-bundle.json').is_file():
  seal=read(root/'producer-bundle.json');assert seal['runId']==event['runId'],'PACKET_SEAL_RUN'
  for name,digest in hashes.items():
   if name!='producer-bundle.json':assert seal['artifacts'][name]['sha256']==digest,'PACKET_SEAL_HASH'
 input_graph=graph(read(root/'prefix-input-graph.json')) if (root/'prefix-input-graph.json').is_file() else None
 typed=prefix.get('typedModel')
 if typed is None:missing.append('prefix-replay.json#typedModel')
 else:
  for symbol,value in typed.items():
   if value['sort']=='STRING_SEQ':assert set(value)=={'sort','units'} and len(value['units'])<=16 and all(type(u)==int and 0<=u<=65535 for u in value['units']),'PACKET_UTF16'
   else:assert set(value)=={'sort','bits'} and str(int(value['bits']))==value['bits'],'PACKET_MODEL_BITS'
  if input_graph:
   for symbol,v in input_graph['roots'].items():
    assert symbol in typed,'PACKET_MODEL_ROOT_MISSING'
    bits='0' if v['kind']=='NULL' else v.get('bits',v.get('id','').removeprefix('pool:'))
    assert typed[symbol].get('bits')==bits,'PACKET_MODEL_GRAPH_JOIN'
   for ident,n in input_graph['nodes'].items():
    if n['type']=='java.lang.String':
     slot=ident.removeprefix('pool:');matching=[v for s,v in typed.items() if s.endswith('/reference-pool/'+slot+'/content')]
     assert len(matching)==1 and matching[0].get('units')==n['units'],'PACKET_STRING_CONTENT_JOIN'
 first=divergence(prefix['expected'],prefix['actual']);node=first['expected']['node']
 mappings=[]
 if (root/'cfg-source-map.txt').is_file():
  for line in (root/'cfg-source-map.txt').read_text().splitlines():
   cols=line.split('\t')
   if len(cols)==7 and cols[0]==node:
    text=source_span(root,cols[4],node,int(cols[5]),int(cols[6]),snapshot=cols[3])
    mappings.append(dict(node=node,origin=cols[1],role=cols[2],path=cols[4],start=int(cols[5]),length=int(cols[6]),text=text))
 if not mappings:missing.append('sourceMapping#'+node)
 first['source']=mappings
 from nl_model_link import validate as link_model
 try:model_link=link_model(root,prefix,read)
 except (OSError,ValueError,KeyError,TypeError) as failure:
  model_link=dict(status='UNLINKED_OR_UNSUPPORTED',reason=str(failure))
  missing.append('query/raw-model-to-typed-input-linkage')
 # Candidate was rejected by the interpreter before Java replay. Other accepted
 # input traces are explicitly not evidence of this candidate's Java behavior.
 java={kind:dict(status='NOT_PRODUCED',reason='Rejected candidate has no matching invocation/trace') for kind in ['JAVA_ORIGINAL','JAVA_INSTRUMENTED']}
 missing.extend(['candidate/JAVA_ORIGINAL','candidate/JAVA_INSTRUMENTED'])
 return dict(schema='jcat-diagnostic-packet',schemaVersion=1,runId=event['runId'],eventId=event['eventId'],queryId=query,replayKind=prefix.get('replayKind','INTERPRETER'),buildIdentity=hashes.get('producer-toolchain.json'),sourceIdentity=hashes.get('producer-source.json'),configIdentity=hashes.get('producer-config.json'),evidenceHashes=hashes,inputGraph=input_graph,typedModel=typed,modelLinkage=model_link,firstDivergence=first,termsProvenance=dict(status='LINKED' if query+'/constraints-requested.txt' in hashes else 'NOT_PRODUCED',path=query+'/constraints-requested.txt'),java=java,rootCause=dict(status='SUSPECTED',reason='SAT candidate contradicts interpreter prefix; stage alone does not identify defect'),missing=missing,diagnosis='DIA-002' if missing else 'CONSISTENT_NOT_CERTIFIED',nextProbe='Replay this exact typed graph independently; compare seed-derived term with candidate interpreter decisions.')

def write(root,out,java_sidecar=None):
 packet=build(root);out=Path(out)
 if java_sidecar is not None:
  from nl_saved_java_link import attach
  packet=attach(Path(root).resolve(),packet,java_sidecar)
 assert not out.resolve().is_relative_to(Path(root).resolve()),'OUTPUT_MUST_BE_OUTSIDE_SEALED_RUN'
 out.mkdir(parents=True,exist_ok=False)
 (out/'packet.json').write_text(json.dumps(packet,indent=2,ensure_ascii=True)+'\n')
 d=packet['firstDivergence'];wanted=d['expected'];actual=d['actual']
 (out/'incident.md').write_text(f"# Prefix incident {packet['runId']} / {packet['queryId']}\n\nInterpreter divergence at {wanted['node']}, occurrence {wanted['occurrence']}, index {d['index']}. Expected {wanted['taken']}; observed {actual}.\n\nRoot cause SUSPECTED. Missing: {', '.join(packet['missing'])}.\n\n{packet['nextProbe']}\n")
 return packet
if __name__=='__main__':
 import sys
 p=write(sys.argv[1],sys.argv[2],sys.argv[3] if len(sys.argv)>3 else None);print(json.dumps({k:p[k] for k in ['runId','queryId','diagnosis','missing']}))
