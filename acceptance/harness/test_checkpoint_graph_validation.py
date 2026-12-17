"""Strict malformed-graph controls for the independent replay checker."""
import unittest
import validate_replay_contract as v
class Controls(unittest.TestCase):
 def test_reference_type_cannot_be_a_component_name_with_arbitrary_suffix(self):
  graph={'schemaVersion':1,'roots':{'a':{'type':'intXX','kind':'REFERENCE','id':'r'}},'nodes':{'r':{'type':'intXX','elements':[]}}}
  with self.assertRaises((AssertionError,ValueError)):v.graph(graph)
 def test_boolean_is_not_graph_schema_version(self):
  with self.assertRaises((AssertionError,ValueError)):v.graph({'schemaVersion':True,'roots':{},'nodes':{}})
 def test_null_string_result_cannot_have_an_unchecked_identity_mask(self):
  graph={'schemaVersion':1,'roots':{'$outcome':{'type':'java.lang.String','kind':'NULL'}},'nodes':{}}
  with self.assertRaises((AssertionError,ValueError)):v.expected(graph,['$outcome'],'')
if __name__=='__main__':unittest.main()
