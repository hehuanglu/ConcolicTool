"""Same-candidate historical Java join with wrong-adjacent and missing controls."""
import copy,json,tempfile,unittest
from pathlib import Path
from diagnostic_packet import build
from nl_saved_java_link import attach,ROOT
from nl_model_link import LinkError
from validate_replay_contract import read

BASE=ROOT/'acceptance/runs/m3-nl-p3-p5-20261004-01'
RUN=BASE/'p4-p5-baseline-control-d110/BRANCH/output'
SIDECAR=BASE/'p5-rejected-candidate-java-link.json'

class SavedJava(unittest.TestCase):
    def test_same_source_input_original_instrumented_link(self):
        packet=attach(RUN,build(RUN),SIDECAR)
        self.assertEqual(packet['modelLinkage']['assignment']['status'],'ASSIGNMENT_SATISFIES_EMITTED_SMT')
        self.assertEqual(packet['java']['JAVA_ORIGINAL']['status'],'SAVED_MATCHING_INVOCATION_LINKED')
        self.assertNotIn('candidate/JAVA_ORIGINAL',packet['missing'])
        self.assertIn('candidate/internal-first-divergence-Java-probe',packet['missing'])
        self.assertEqual(packet['diagnosis'],'DIA-002')
    def test_wrong_adjacent_missing_and_unsealed_controls(self):
        original=read(SIDECAR)
        changes=[('run',lambda d:d.update(runId='other')),
            ('query',lambda d:d.update(queryId='query-999')),
            ('input',lambda d:d.update(typedGraphSha256='0'*64)),
            ('source',lambda d:d.update(source={'other.java':'0'*64})),
            ('missing',lambda d:d.update(artifacts={'acceptance/nonexistent.java':'0'*64})),
            ('unsealed',lambda d:d['artifacts'].pop(next(p for p in d['artifacts'] if p.endswith('/java-original/actual-post-state.json')))),
            ('hash',lambda d:d['artifacts'].update({next(iter(d['artifacts'])):'0'*64}))]
        for label,change in changes:
            with self.subTest(label=label),tempfile.TemporaryDirectory() as tmp:
                data=copy.deepcopy(original);change(data);path=Path(tmp)/'sidecar.json';path.write_text(json.dumps(data))
                with self.assertRaises(LinkError) as caught:attach(RUN,build(RUN),path)
                print(label,str(caught.exception))

if __name__=='__main__':unittest.main()
