"""Independent wrapper graph/replay contract controls; Java semantics are separate."""
import unittest,copy
import validate_replay_contract as v
class Controls(unittest.TestCase):
 def graph(self,t='java.lang.Integer',component='int',bits='7'):
  return {'schemaVersion':1,'roots':{'a':{'type':t,'kind':'REFERENCE','id':'i'},'b':{'type':t,'kind':'REFERENCE','id':'i'}},'nodes':{'i':{'type':t,'elements':[{'type':component,'kind':'PRIMITIVE','bits':bits}]}}}
 def test_wrapper_types_and_aliases(self):
  for t,p,b in [('java.lang.Integer','int','-2147483648'),('java.lang.Boolean','boolean','0'),('java.lang.Character','char','65535')]:
   g=self.graph(t,p,b);d=v.expected(g,[],'');self.assertEqual('a',d['roots']['b']['alias']);self.assertEqual([b],d['roots']['a']['elements'])
 def test_wrong_payload_null_default_and_identity_masks(self):
  cases=[self.graph('java.lang.Boolean','int','1'),self.graph('java.lang.Character','char','65536'),self.graph('java.lang.Integer','int','2147483648')]
  for g in cases:
   with self.assertRaises((ValueError,AssertionError)):v.graph(g)
  for g in [self.graph(),self.graph('java.lang.Boolean','boolean','1')]:
   with self.assertRaises((ValueError,AssertionError,KeyError)):v.expected(g,['a'],'')
 def test_dangling_wrong_type_and_unreachable(self):
  for kind in ['dangling','wrong-type','unreachable']:
   g=self.graph()
   if kind=='dangling':g['roots']['b']['id']='missing'
   elif kind=='wrong-type':g['nodes']['i']['type']='java.lang.Boolean'
   else:g['nodes']['extra']=copy.deepcopy(g['nodes']['i'])
   with self.assertRaises((ValueError,AssertionError)):v.graph(g)
if __name__=='__main__':unittest.main()
