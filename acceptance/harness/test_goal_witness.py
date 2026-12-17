"""Synthetic witness-link controls; no invented product witness or closure."""
import copy,json,tempfile,unittest
from pathlib import Path
from goal_witness import validate
from diagnostic_packet import sha
from validate_replay_contract import expected
class WitnessControls(unittest.TestCase):
 def test_positive_and_adjacent_missing_proofs(self):
  with tempfile.TemporaryDirectory() as tmp:
   root=Path(tmp);folder=root/'witness';folder.mkdir()
   def write(name,value):(root/name).write_text(json.dumps(value)+'\n')
   for name in ['source.java','config.json']:(root/name).write_text('control\n')
   goal='node/edge/TRUE/0';(root/'cfg.txt').write_text('DECISION_SITE\tnode\tsite\nEDGE\t'+goal+'\tnode\texit\tTRUE\tnull\tgoal=true\tdecisionOutcome=true\n')
   g={'schemaVersion':1,'roots':{},'nodes':{}}
   for name,value in [('pre-input-graph.json',g),('expected-post-graph.json',g),('pre-input-contract.json',expected(g,[],'')),('actual-pre-state.json',expected(g,[],'')),('replay-contract.json',expected(g,[],'','void')),('actual-post-state.json',expected(g,[],'','void'))]:write('witness/'+name,value)
   (folder/'post-state-verdict.txt').write_text('PASS_TYPED_POST_STATE_AND_SUPPORTED_ALIAS\n')
   for stage in ['compile','replay']:(folder/(stage+'-receipt.txt')).write_text('exit=0\nfinished=true\n')
   (folder/'branch-trace.txt').write_text('site=true\n')
   evidence={'missingGoal':goal,'javaWitness':{'goal':goal,'proof':'proof.json','receipt':'witness/replay-receipt.txt'}}
   proof={'schemaVersion':1,'runId':'run','goal':goal,'replayFolder':'witness','tracePath':'witness/branch-trace.txt'}
   for kind,path in [('source','source.java'),('config','config.json'),('cfg','cfg.txt')]:evidence.update({kind+'Path':path,kind+'Hash':sha(root/path)});proof[kind+'Hash']=sha(root/path)
   write('proof.json',proof);validate(root,evidence,'run')
   for key,value in [('runId','other'),('goal','other'),('sourceHash','0'*64),('tracePath','../escape')]:
    bad=copy.deepcopy(proof);bad[key]=value;write('proof.json',bad)
    with self.subTest(key=key),self.assertRaises((AssertionError,ValueError,KeyError)):validate(root,evidence,'run')
   write('proof.json',proof)
   (folder/'branch-trace.txt').write_text('site=false\n')
   with self.assertRaises(AssertionError):validate(root,evidence,'run')
   (folder/'branch-trace.txt').write_text('site=true\n');(folder/'replay-receipt.txt').write_text('exit=137\nfinished=false\n')
   with self.assertRaises(AssertionError):validate(root,evidence,'run')
   (folder/'actual-post-state.json').unlink()
   with self.assertRaises(OSError):validate(root,evidence,'run')
if __name__=='__main__':unittest.main()
