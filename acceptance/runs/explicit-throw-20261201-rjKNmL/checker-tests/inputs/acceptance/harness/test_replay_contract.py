"""Corruption controls for the independently joined replay graph contract."""
import copy,json,tempfile,unittest
from pathlib import Path
import validate_replay_contract as v
class Controls(unittest.TestCase):
 def test_v3_value_void_exception_and_missing_actual(self):
  with tempfile.TemporaryDirectory() as tmp:
   folder=Path(tmp);pre={'schemaVersion':1,'roots':{},'nodes':{}}
   for t,bits,exc in [('long','-9223372036854775808',''),('long','9223372036854775807',''),('char','65535',''),('boolean','1',''),('void',None,''),('int',None,'java.lang.IndexOutOfBoundsException'), ('int',None,'java.io.IOException'), ('void',None,'java.lang.IllegalArgumentException')]:
    post=copy.deepcopy(pre)
    if bits is not None:post['roots']['$outcome']={'type':t,'kind':'PRIMITIVE','bits':bits}
    contract=v.expected(post,[],exc,t)
    good={'pre-input-graph.json':pre,'expected-post-graph.json':post,'pre-input-contract.json':v.expected(pre,[],''),'actual-pre-state.json':v.expected(pre,[],''),'replay-contract.json':contract,'actual-post-state.json':contract}
    def write():
     for name,x in good.items():(folder/name).write_text(json.dumps(x))
     (folder/'post-state-verdict.txt').write_text('PASS_TYPED_POST_STATE_AND_SUPPORTED_ALIAS\n')
    write();v.check(folder,required_schema=3)
    bad=copy.deepcopy(contract);bad['outcomeKind']='VOID' if bits is not None else 'VALUE'
    (folder/'actual-post-state.json').write_text(json.dumps(bad))
    with self.assertRaises(AssertionError):v.check(folder,required_schema=3)
    write();(folder/'actual-post-state.json').unlink()
    with self.assertRaises(OSError):v.check(folder,required_schema=3)
    write();(folder/'actual-post-state.json').write_text('{')
    with self.assertRaises(ValueError):v.check(folder,required_schema=3)
 def test_alias_labels_are_root_equivalence_classes(self):
  g={'schemaVersion':1,'roots':{'a':{'type':'int[]','kind':'REFERENCE','id':'900'},'b':{'type':'int[]','kind':'REFERENCE','id':'900'}},'nodes':{'900':{'type':'int[]','elements':[{'type':'int','kind':'PRIMITIVE','bits':'1'}]}}}
  relabel=copy.deepcopy(g);relabel['nodes']['else']=relabel['nodes'].pop('900')
  for r in relabel['roots'].values():r['id']='else'
  self.assertEqual(v.expected(g,[],''),v.expected(relabel,[],''))
  copied=copy.deepcopy(g);copied['nodes']['copy']=copy.deepcopy(copied['nodes']['900']);copied['roots']['b']['id']='copy'
  self.assertNotEqual(v.expected(g,[],''),v.expected(copied,[],''))
 def test_corruption_controls(self):
  pre={'schemaVersion':1,'roots':{'a':{'type':'int[]','kind':'REFERENCE','id':'input'}},'nodes':{'input':{'type':'int[]','elements':[{'type':'int','kind':'PRIMITIVE','bits':'1'}]}}}
  post=copy.deepcopy(pre);post['nodes']['input']['elements'][0]['bits']='2';post['roots']['$outcome']={'type':'int[]','kind':'REFERENCE','id':'input'}
  with tempfile.TemporaryDirectory() as tmp:
   folder=Path(tmp);good={'pre-input-graph.json':pre,'expected-post-graph.json':post,'pre-input-contract.json':v.expected(pre,[],''),'actual-pre-state.json':v.expected(pre,[],''),'replay-contract.json':v.expected(post,[],''),'actual-post-state.json':v.expected(post,[],'')}
   def write(data):
    for name,x in data.items():(folder/name).write_text(json.dumps(x))
    (folder/'post-state-verdict.txt').write_text('PASS_TYPED_POST_STATE_AND_SUPPORTED_ALIAS\n')
   write(good);v.check(folder)
   for field,path,value in [('actual-pre-state.json',['roots','a','elements'],['2']),('actual-post-state.json',['roots','a','elements'],['1']),('actual-post-state.json',['roots','$outcome','alias'],'corrupt-copy'),('expected-post-graph.json',['roots','$outcome','id'],'dangling'),('replay-contract.json',['exception'],'java.lang.ArithmeticException'),('replay-contract.json',['uncheckedAliasRoots'],['a'])]:
    changed=copy.deepcopy(good);target=changed[field]
    for p in path[:-1]:target=target[p]
    target[path[-1]]=value;write(changed)
    with self.subTest(field=field,path=path),self.assertRaises((AssertionError,ValueError,KeyError)):v.check(folder)
   write(good);(folder/'actual-post-state.json').unlink()
   with self.assertRaises(OSError):v.check(folder)
if __name__=='__main__':unittest.main()
