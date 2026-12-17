"""Independent algebra, missing-evidence and resealed corruption controls."""
import copy,json,hashlib,shutil
import tempfile
import unittest
from pathlib import Path
from nl_model_link import LinkError
from nl_smt_check import BV, Unsupported, evaluate, expressions, check, model
from nl_assignment_link import join_graph, validate
from validate_replay_contract import read

ROOT=Path(__file__).resolve().parents[2]
SAVED=ROOT/'acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/p7-gates/rsa'

class Algebra(unittest.TestCase):
    def ev(self,s,env=None): return evaluate(expressions(s)[0],env or {})
    def test_integral(self):
        examples={'(bvadd #x7fffffff #x00000001)':BV(32,0x80000000),
            '(bvsdiv #x80000000 #xffffffff)':BV(32,0x80000000),
            '(bvsrem #xfffffff9 #x00000003)':BV(32,0xffffffff),
            '(bvashr #x80000000 #x00000020)':BV(32,0xffffffff),
            '(bvlshr #x80000000 #x00000020)':BV(32,0),
            '((_ sign_extend 32) #xffffffff)':BV(64,0xffffffffffffffff),
            '((_ zero_extend 16) #xffff)':BV(32,65535),
            '((_ extract 7 0) #xffffff80)':BV(8,128),
            '(bvslt #xffffffff #x00000000)':True,
            '(bvult #xffffffff #x00000000)':False}
        for s,wanted in examples.items():
            with self.subTest(s=s): self.assertEqual(self.ev(s),wanted)
    def test_let_parallel(self):
        self.assertEqual(self.ev('(let ((x #x00000001) (y x)) y)',{'x':BV(32,2)}),BV(32,2))
    def test_integer_bridge_and_euclidean_division(self):
        examples={'(div (- 7) 3)':-3,'(mod (- 7) 3)':2,'(div 7 (- 3))':-2,'(mod 7 (- 3))':1,
            '(ubv_to_int #xffffffff)':4294967295,'(sbv_to_int #xffffffff)':-1,
            '((_ int_to_bv 16) (- 1))':BV(16,65535)}
        for s,wanted in examples.items():
            with self.subTest(s=s): self.assertEqual(self.ev(s),wanted)
        with self.assertRaises(Unsupported): self.ev('(bv2int #xffffffff)')
    def test_associative_bv_printer(self):
        self.assertEqual(self.ev('(bvadd #x7fffffff #x00000001 #x00000001)'),BV(32,0x80000001))
        self.assertEqual(self.ev('(bvmul #x00000002 #x00000003 #x00000004)'),BV(32,24))
    def test_sequence_auxiliary_model(self):
        raw='(define-fun s () (Seq (_ BitVec 16)) (seq.unit #xd800)) (define-fun seq.nth_u ((a (Seq (_ BitVec 16))) (i Int)) (_ BitVec 16) #xdc00)'
        query='(declare-fun s () (Seq (_ BitVec 16))) (assert (= (seq.nth s 0) #xd800)) (assert (= (seq.nth s (- 1)) #xdc00))'
        self.assertEqual(check(query,raw)[0]['assertions'],2)
        with self.assertRaises(Unsupported): check(query,raw.split('(define-fun seq.nth_u')[0])
        healthy_query='(declare-fun s () (Seq (_ BitVec 16))) (assert (= (seq.nth s 0) #xd800))'
        with self.assertRaises((Unsupported,LinkError)): check(healthy_query,raw.replace('#xdc00)','(unknown))'))
        table=raw.replace('#xdc00)','(ite (and (= a (seq.unit #xd800)) (= i (- 1))) #xdc00 #x0000))')
        self.assertEqual(check(query,table)[0]['assertions'],2)
        with self.assertRaises(LinkError):check(healthy_query,table.replace('(= i (- 1))','(= i #x00000001)'))
    def test_sequence(self):
        sequence='(seq.++ (seq.unit #xd800) (seq.unit #xdc00) (seq.unit #x0000))'
        self.assertEqual(self.ev('(seq.len '+sequence+')'),3)
        self.assertEqual(self.ev('(seq.nth '+sequence+' 0)'),BV(16,0xd800))
        self.assertEqual(self.ev('(seq.extract '+sequence+' 1 8)'),(BV(16,0xdc00),BV(16,0)))
        self.assertEqual(self.ev('(seq.extract '+sequence+' (- 1) 2)'),())
        with self.assertRaises(Unsupported): self.ev('(seq.nth '+sequence+' 3)')
    def test_array_store_latest(self):
        self.assertEqual(self.ev('(select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000) #x00000001 #x00000002) #x00000001 #x00000003) #x00000001)'),BV(32,3))
    def test_fail_closed(self):
        for s in ['(evil #x00)','(bvsdiv #x00000001 #x00000000)','(ite true #x00000000 (evil))']:
            with self.subTest(s=s),self.assertRaises(Unsupported): self.ev(s)
        for s in ['(not #x01)','(and 1 true)','(bvadd #x00 #x0000)','(let ((x 1) (x 2)) x)']:
            with self.subTest(s=s),self.assertRaises(LinkError): self.ev(s)
    def test_satisfaction_healthy_wrong_missing(self):
        query='(declare-fun x () (_ BitVec 32)) (assert (bvslt x #x00000000))'
        self.assertEqual(check(query,'(define-fun x () (_ BitVec 32) #xffffffff)')[0]['assertions'],1)
        with self.assertRaisesRegex(LinkError,'violates'): check(query,'(define-fun x () (_ BitVec 32) #x00000001)')
        with self.assertRaisesRegex(Unsupported,'completion unavailable'): check(query,'; missing')
        with self.assertRaisesRegex(LinkError,'missing SMT assertions'): check('(declare-fun x () Bool)','(define-fun x () Bool true)')
    def test_duplicate_model(self):
        with self.assertRaises(LinkError): model('(define-fun x () Bool true)(define-fun x () Bool false)')
    def test_equality_width_is_a_sort(self):
        for s in ['(= #x00 #x0000)','(distinct #x00 #x0000)']:
            with self.subTest(s=s),self.assertRaises(LinkError): self.ev(s)

class SavedEvidence(unittest.TestCase):
    def test_completed_input_of_failed_job_is_separate_from_job_gate(self):
        root=SAVED.parent/'m2/matrix/primitive-overflow-2'
        self.assertEqual(read(root/'run-status.json')['stages']['process'],'FAIL')
        linked=validate(root,'input-1')
        self.assertEqual(linked['status'],'SCOPED_SAT_HEAP_JAVA_JOIN')
        self.assertEqual(linked['savedRunStages']['process'],'FAIL')
        self.assertIn('cfg-goals.txt',linked['missingFinalRunArtifacts'])
    def test_utf16_alias_raw_join(self):
        root=SAVED/'M3References-equalsText-BRANCH-1';p=root/'input-2'
        env,_=model((root/'query-2/model.txt').read_text());data=read(p/'pre-input-graph.json')
        linked=join_graph(data,env);self.assertEqual(len(linked['aliasClasses']['pool:2']),2)
        bad=copy.deepcopy(data);bad['nodes']['pool:2']['units']=[0xd800]
        with self.assertRaisesRegex(LinkError,'UTF16'): join_graph(bad,env)
        bad=copy.deepcopy(data);next(iter(bad['roots'].values()))['id']='pool:1';bad['nodes']['pool:1']=bad['nodes']['pool:2']
        with self.assertRaisesRegex(LinkError,'root disagreement'): join_graph(bad,env)
    def test_array_payload_length(self):
        root=SAVED/'M3References-array-BRANCH-1';env,_=model((root/'query-2/model.txt').read_text());data=read(root/'input-2/pre-input-graph.json')
        self.assertEqual(len(join_graph(data,env)['decoderZeroCompletion']),8)
        bad=copy.deepcopy(data);bad['nodes']['pool:1']['elements'][0]['bits']='1'
        with self.assertRaisesRegex(LinkError,'element'): join_graph(bad,env)
        bad=copy.deepcopy(data);bad['nodes']['pool:1']['elements'].pop()
        with self.assertRaisesRegex(LinkError,'length'): join_graph(bad,env)
    def test_full_saved_join(self):
        for name,input_id in [('M3References-array-BRANCH-1','input-2'),('M3References-equalsText-BRANCH-1','input-2')]:
            with self.subTest(name=name): self.assertEqual(validate(SAVED/name,input_id)['status'],'SCOPED_SAT_HEAP_JAVA_JOIN')
    def test_missing_model_no_seed_substitution(self):
        root=SAVED/'M3References-equalsText-BRANCH-1'
        with self.assertRaises(Unsupported): validate(root,'input-0')
        # Empty raw model is distinguishable from a fully declared constant-zero model.
        data=read(root/'input-2/pre-input-graph.json')
        with self.assertRaisesRegex(LinkError,'root disagreement'): join_graph(data,{})
    def test_saved_join_fault_adjacent_missing_controls(self):
        root=SAVED/'M3References-array-BRANCH-1'
        controls=[('missing-model','query-2/model.txt',None,'missing/unsealed'),
            ('missing-original-post','input-2/actual-post-state.json',None,'missing/unsealed'),
            ('missing-instrumented-trace','input-2/branch-replay/branch-trace.txt',None,'missing/unsealed'),
            ('false-sat','query-2/model.txt',lambda s:s.replace('#x00000006','#xffffffff'),'violates SMT'),
            ('wrong-pre-array','input-2/pre-input-graph.json',lambda s:s.replace('"bits":"0"','"bits":"1"',1),'element/input heap'),
            ('wrong-exact-exception','input-2/actual-post-state.json',lambda s:s.replace('"exception":""','"exception":"java.lang.NullPointerException"'),'POST_STATE'),
            ('wrong-trace','input-2/branch-replay/trace-verdict.txt',lambda s:'FAIL\n',''),
            ('unfinished-replay','input-2/replay-receipt.txt',lambda s:s.replace('finished=true','finished=false'),'receipt not complete')]
        for label,path,mutation,needle in controls:
            with self.subTest(label=label),tempfile.TemporaryDirectory() as tmp:
                target=Path(tmp)/'run';shutil.copytree(root,target)
                artifact=target/path
                if mutation is None: artifact.unlink()
                else:
                    artifact.write_text(mutation(artifact.read_text()))
                    # Reseal changed payload: prove content checks, not just hash checks.
                    seal=read(target/'producer-bundle.json');seal['artifacts'][path]['sha256']=hashlib.sha256(artifact.read_bytes()).hexdigest()
                    (target/'producer-bundle.json').write_text(json.dumps(seal))
                with self.assertRaises((LinkError,AssertionError,OSError)) as caught: validate(target,'input-2')
                self.assertIn(needle,str(caught.exception));print(label,str(caught.exception))

if __name__=='__main__': unittest.main()
