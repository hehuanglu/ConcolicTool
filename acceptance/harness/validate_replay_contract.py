"""Read-only RSA replay oracle integrity. No Java execution or identity-label comparison."""
import json
from pathlib import Path
BOXES={'java.lang.Integer':'int','java.lang.Boolean':'boolean','java.lang.Character':'char'}
LIMITS={'boolean':(0,1),'byte':(-128,127),'short':(-32768,32767),'char':(0,65535),'int':(-2**31,2**31-1),'long':(-2**63,2**63-1)}
TARGET_EXCEPTIONS = {
    'java.io.IOException',
    'java.lang.ArithmeticException',
    'java.lang.ArrayIndexOutOfBoundsException',
    'java.lang.Exception',
    'java.lang.IllegalArgumentException',
    'java.lang.IllegalStateException',
    'java.lang.IndexOutOfBoundsException',
    'java.lang.NegativeArraySizeException',
    'java.lang.NullPointerException',
    'java.lang.NumberFormatException',
    'java.lang.RuntimeException',
    'java.lang.StringIndexOutOfBoundsException',
    'java.lang.UnsupportedOperationException',
    'java.util.NoSuchElementException',
}

def unique(pairs):
 out={}
 for k,v in pairs:
  if k in out:raise ValueError('DUPLICATE_JSON_KEY')
  out[k]=v
 return out
def read(path):
 return json.loads(path.read_text(),object_pairs_hook=unique,parse_constant=lambda x:(_ for _ in ()).throw(ValueError('NONFINITE_JSON')))
def graph(data,purpose="input"):
 assert purpose in {"input","post"},"GRAPH_PURPOSE"
 assert set(data)=={'schemaVersion','roots','nodes'} and type(data['schemaVersion'])==int and data['schemaVersion']==1,'GRAPH_SCHEMA'
 used=set()
 for name,v in data['roots'].items():
  assert name and v['kind'] in {'PRIMITIVE','NULL','REFERENCE'},'GRAPH_ROOT'
  if v['kind']=='PRIMITIVE':
   assert set(v)=={'type','kind','bits'} and v['type'] in LIMITS,'GRAPH_PRIMITIVE'
   n=int(v['bits']);assert str(n)==v['bits'] and LIMITS[v['type']][0]<=n<=LIMITS[v['type']][1],'GRAPH_RANGE'
  elif v['kind']=='NULL':assert set(v)=={'type','kind'} and reference(v['type']),'GRAPH_NULL'
  else:
   assert set(v)=={'type','kind','id'} and reference(v['type']) and v['id'] in data['nodes'],'GRAPH_DANGLING_OR_TYPE'
   node=data['nodes'][v['id']];assert node['type']==v['type'],'GRAPH_TYPE';used.add(v['id'])
 assert used==set(data['nodes']),'GRAPH_UNREACHABLE'
 for node in data['nodes'].values():
  t=node['type']
  if t=='java.lang.String':assert set(node)=={'type','units'} and len(node['units'])<=16 and all(type(x)==int and 0<=x<=65535 for x in node['units']),'GRAPH_UTF16'
  else:
   assert set(node)=={'type','elements'} and len(node['elements'])<=(128 if purpose=="post" and t.endswith("[]") else 8),'GRAPH_CONTAINER'
   component=BOXES[t] if t in BOXES else 'int' if t=='java.util.List<java.lang.Integer>' else t[:-2]
   if t in BOXES:assert len(node['elements'])==1,'GRAPH_BOXED_PAYLOAD_COUNT'
   assert component in LIMITS and (component!='boolean' or t in BOXES),'GRAPH_COMPONENT'
   for e in node['elements']:
    if t=='java.util.List<java.lang.Integer>' and e=={'type':'java.lang.Integer','kind':'NULL'}:continue
    assert set(e)=={'type','kind','bits'} and e['type']==component and e['kind']=='PRIMITIVE','GRAPH_ELEMENT'
    n=int(e['bits']);assert str(n)==e['bits'] and LIMITS[component][0]<=n<=LIMITS[component][1],'GRAPH_ELEMENT_RANGE'
 return data
def reference(t):return t in BOXES or t=='java.lang.String' or t=='java.util.List<java.lang.Integer>' or t.endswith('[]') and t[:-2] in LIMITS and t[:-2]!='boolean'
def expected(g,ignored,exception,return_type=None):
 graph(g,"post");assert len(ignored)==len(set(ignored)) and set(ignored)<={'$outcome'} and (not ignored or g['roots']['$outcome']['kind']=='REFERENCE' and g['roots']['$outcome']['type']=='java.lang.String'),'UNSUPPORTED_ALIAS_MASK'
 representatives={}
 for name,v in sorted(g['roots'].items()):
  if v['kind']=='REFERENCE' and name not in ignored:representatives.setdefault(v['id'],name)
 roots={}
 for name,v in sorted(g['roots'].items()):
  value={'type':v['type'],'kind':v['kind']}
  if v['kind']=='PRIMITIVE':value['bits']=v['bits']
  elif v['kind']=='REFERENCE':
   value['alias']='unchecked:'+name if name in ignored else representatives[v['id']]
   node=g['nodes'][v['id']]
   if v['type']=='java.lang.String':value['units']=node['units']
   else:value['elements']=[None if e['kind']=='NULL' else e['bits'] for e in node['elements']]
  roots[name]=value
 result={'schema':'jcat-replay-observation','schemaVersion':2,'exception':exception,'uncheckedAliasRoots':sorted(ignored),'roots':roots}
 if return_type is not None:
  assert return_type=='void' or return_type in LIMITS or reference(return_type),'INVOCATION_RETURN_TYPE'
  assert exception == '' or isinstance(exception, str) and exception in TARGET_EXCEPTIONS,'INVOCATION_EXCEPTION'
  if exception or return_type=='void':assert '$outcome' not in roots,'INVOCATION_UNEXPECTED_VALUE'
  else:assert '$outcome' in roots and roots['$outcome']['type']==return_type,'INVOCATION_MISSING_OR_WRONG_VALUE'
  result.update(schemaVersion=3,returnType=return_type,outcomeKind='TARGET_EXCEPTION' if exception else 'VOID' if return_type=='void' else 'VALUE')
 return result
def check(folder,require_pre_observation=True,required_schema=None):
 pre=graph(read(folder/'pre-input-graph.json'));post=graph(read(folder/'expected-post-graph.json'),"post");contract=read(folder/'replay-contract.json');actual=read(folder/'actual-post-state.json')
 assert '$outcome' not in pre['roots'],'PRE_INPUT_HAS_OUTCOME'
 assert contract.get('schemaVersion') in {2,3} and (required_schema is None or contract['schemaVersion']==required_schema),'OBSERVATION_SCHEMA'
 assert contract==expected(post,contract['uncheckedAliasRoots'],contract['exception'],contract['returnType'] if contract['schemaVersion']==3 else None),'CONTRACT_GRAPH_JOIN'
 assert actual==contract,'POST_STATE_OR_ALIAS_MISMATCH'
 assert (folder/'post-state-verdict.txt').read_text()=='PASS_TYPED_POST_STATE_AND_SUPPORTED_ALIAS\n','POST_VERDICT'
 assert set(post['roots'])-{'$outcome'}==set(pre['roots']),'PARAMETER_ROOT_LOSS'
 for name,v in pre['roots'].items():
  assert post['roots'][name]==v,'CALLER_ROOT_REBOUND_OR_TYPE_CHANGED'
  if v['kind']=='REFERENCE' and v['type'].endswith('[]'):assert len(pre['nodes'][v['id']]['elements'])==len(post['nodes'][v['id']]['elements']),'ARRAY_LENGTH_CHANGED'
 if require_pre_observation:
  wanted=expected(pre,[],'');assert read(folder/'pre-input-contract.json')==wanted,'PRE_CONTRACT_GRAPH_JOIN'
  assert read(folder/'actual-pre-state.json')==wanted,'PRE_STATE_CORRUPTED'
 return {'folder':str(folder),'roots':len(post['roots']),'uncheckedAliasRoots':contract['uncheckedAliasRoots'],'verdict':'CONSISTENT_TYPED_POST_STATE_AND_SUPPORTED_ALIAS'}
if __name__=='__main__':
 import sys
 try:
  paths=sorted(Path(sys.argv[1]).rglob('replay-contract.json'));assert paths,'MISSING_REPLAY_CONTRACTS'
  result={'schemaVersion':1,'records':[check(p.parent) for p in paths],'verdict':'CONSISTENT_NOT_SEMANTIC_CERTIFICATION'};code=0
 except (ValueError,AssertionError,KeyError,OSError,TypeError) as e:result={'verdict':'INVALID','error':str(e)};code=1
 with Path(sys.argv[2]).open('x') as f:json.dump(result,f,indent=2);f.write('\n')
 print(json.dumps({k:v for k,v in result.items() if k!='records'}));sys.exit(code)
