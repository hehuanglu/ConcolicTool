"""Synthetic integrity controls, not Java or solver semantic certification."""
import copy,json,tempfile,unittest
from pathlib import Path
import diagnostic_packet as p

class PacketControls(unittest.TestCase):
 def test_occurrences_identify_same_node_on_different_iteration(self):
  d=p.divergence(['loop=true','loop=true','loop=false'],['loop=true','loop=false'])
  self.assertEqual(1,d['index']);self.assertEqual(2,d['expected']['occurrence']);self.assertEqual('loop',d['actual']['node'])
  with self.assertRaises(ValueError):p.divergence(['loop=true'],['loop=true','other=false'])
 def test_same_query_typed_graph_and_missing_java(self):
  with tempfile.TemporaryDirectory() as tmp:
   root=Path(tmp)
   status={'runId':'r','queries':[{'id':'query-0','status':'SAT'}]}
   event={'runId':'r','eventId':'r/e','queryId':'query-0','code':'SOL-005'}
   (root/'run-status.json').write_text(json.dumps(status));(root/'failure-events.jsonl').write_text(json.dumps(event)+'\n')
   (root/'query-0').mkdir()
   for name in ['status.txt','constraints.smt2','model.txt','constraints-requested.txt']:(root/'query-0'/name).write_text('SAT\n')
   for units in [[],[0],[0xd800,0xdc00],[65535]]:
    g={'schemaVersion':1,'roots':{'a':{'type':'java.lang.String','kind':'REFERENCE','id':'pool:1'},'b':{'type':'java.lang.String','kind':'REFERENCE','id':'pool:1'},'nil':{'type':'java.lang.String','kind':'NULL'}},'nodes':{'pool:1':{'type':'java.lang.String','units':units}}}
    prefix={'queryId':'query-0','expected':['node=true','node=false'],'actual':['node=true','node=true'],'typedModel':{'a':{'sort':'REFERENCE','bits':'1'},'b':{'sort':'REFERENCE','bits':'1'},'nil':{'sort':'REFERENCE','bits':'0'},'m/reference-pool/1/content':{'sort':'STRING_SEQ','units':units}}}
    (root/'prefix-input-graph.json').write_text(json.dumps(g));(root/'prefix-replay.json').write_text(json.dumps(prefix))
    packet=p.build(root);self.assertEqual(g,packet['inputGraph']);self.assertEqual(2,packet['firstDivergence']['expected']['occurrence'])
    self.assertEqual('NOT_PRODUCED',packet['java']['JAVA_INSTRUMENTED']['status']);self.assertEqual('DIA-002',packet['diagnosis'])
    for key,value in [('queryId','query-1'),('typedModel',{'a':{'sort':'REFERENCE','bits':'2'}})]:
     bad=copy.deepcopy(prefix);bad[key]=value;(root/'prefix-replay.json').write_text(json.dumps(bad))
     with self.assertRaises((AssertionError,KeyError)):p.build(root)
    (root/'prefix-replay.json').write_text(json.dumps(prefix))
    bad=copy.deepcopy(g);bad['nodes']['pool:1']['units']=[65];(root/'prefix-input-graph.json').write_text(json.dumps(bad))
    with self.assertRaises(AssertionError):p.build(root)
    (root/'prefix-input-graph.json').unlink();prefix.pop('typedModel');(root/'prefix-replay.json').write_text(json.dumps(prefix))
    incomplete=p.build(root)
    self.assertIsNone(incomplete['inputGraph']);self.assertIsNone(incomplete['typedModel'])
    self.assertIn('prefix-input-graph.json',incomplete['missing'])
if __name__=='__main__':unittest.main()
