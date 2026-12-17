"""Transparent synthetic SOL005 linkage controls, not a real solver incident."""
import copy,json,tempfile,unittest
from pathlib import Path
from nl_model_link import LinkError
from nl_prefix_link import verify
from validate_replay_contract import read

class PrefixControls(unittest.TestCase):
    def test_reference_utf16_assignment_controls(self):
        binding='LFixture;.f(Ljava/lang/String;Ljava/lang/String;)Z'
        a=binding+'#a#0#0';b=binding+'#b#0#1';content=binding+'/reference-pool/1/content'
        query=f'(declare-fun |{a}| () (_ BitVec 32))(declare-fun |{b}| () (_ BitVec 32))(declare-fun |{content}| () (Seq (_ BitVec 16))) (assert (= |{a}| #x00000001))(assert (= |{b}| |{a}|))(assert (= |{content}| (seq.++ (seq.unit #xd800) (seq.unit #x0000))))'
        model=f'(define-fun |{a}| () (_ BitVec 32) #x00000001)(define-fun |{b}| () (_ BitVec 32) #x00000001)(define-fun |{content}| () (Seq (_ BitVec 16)) (seq.++ (seq.unit #xd800) (seq.unit #x0000)))'
        prefix={'queryId':'query-0','typedModel':{a:{'sort':'REFERENCE','bits':'1'},b:{'sort':'REFERENCE','bits':'1'},content:{'sort':'STRING_SEQ','units':[0xd800,0]}},
            'concreteInput':{a:'REFERENCE:1',b:'REFERENCE:1',content:'STRING_SEQ:0'}}
        graph={'schemaVersion':1,'roots':{a:{'type':'java.lang.String','kind':'REFERENCE','id':'pool:1'},b:{'type':'java.lang.String','kind':'REFERENCE','id':'pool:1'}},'nodes':{'pool:1':{'type':'java.lang.String','units':[0xd800,0]}}}
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp);q=root/'query-0';q.mkdir()
            (q/'model.txt').write_text(model);(q/'constraints.smt2').write_text(query);(q/'status.txt').write_text('SAT\n')
            (root/'prefix-input-graph.json').write_text(json.dumps(graph))
            linked=verify(root,prefix,read);self.assertEqual(linked['assignment']['assertions'],3)
            self.assertEqual(linked['heap']['aliasClasses']['pool:1'],[a,b])
            self.assertEqual(linked['javaJoin'],'NOT_PRODUCED_FOR_REJECTED_CANDIDATE')
            wrong=copy.deepcopy(prefix);wrong['typedModel'][content]['units'][0]=0xdc00
            with self.assertRaisesRegex(LinkError,'raw model/typed model'):verify(root,wrong,read)
            wrong=copy.deepcopy(graph);wrong['nodes']['pool:1']['units'][0]=0xdc00
            (root/'prefix-input-graph.json').write_text(json.dumps(wrong))
            with self.assertRaisesRegex(LinkError,'input graph'):verify(root,prefix,read)
            (root/'prefix-input-graph.json').write_text(json.dumps(graph))
            (q/'constraints.smt2').write_text(query.replace('#x00000001','#x00000002'))
            with self.assertRaisesRegex(LinkError,'violates SMT'):verify(root,prefix,read)
            (q/'constraints.smt2').write_text(query);(q/'model.txt').unlink()
            with self.assertRaisesRegex(LinkError,'missing raw model'):verify(root,prefix,read)
    def test_zero_completion_is_explicit(self):
        name='LF;.f(I)I#x#0#0'
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp);q=root/'query-0';q.mkdir()
            (q/'model.txt').write_text('; empty model\n');(q/'constraints.smt2').write_text('(assert true)');(q/'status.txt').write_text('SAT\n')
            prefix={'queryId':'query-0','typedModel':{name:{'sort':'INT32','bits':'0'}},'concreteInput':{name:'INT32:0'}}
            (root/'prefix-input-graph.json').write_text(json.dumps({'schemaVersion':1,'roots':{name:{'type':'int','kind':'PRIMITIVE','bits':'0'}},'nodes':{}}))
            self.assertEqual(verify(root,prefix,read)['decoderZeroCompletion'],[name])
            prefix['typedModel'][name]['bits']='1';prefix['concreteInput'][name]='INT32:1'
            with self.assertRaisesRegex(LinkError,'nonzero completion'):verify(root,prefix,read)

if __name__=='__main__':unittest.main()
