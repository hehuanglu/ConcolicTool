"""Proof matching must retain feasible goals and the enclosing decision identity."""
import unittest
import m2_gap_disposition as d

class ProofControls(unittest.TestCase):
    def test_constant_proof_rejects_feasible_true_edge(self):
        self.assertTrue(d.proof_allowed('BranchControls#constants','EDGE','flag?1:2','FALSE'))
        self.assertFalse(d.proof_allowed('BranchControls#constants','EDGE','flag?1:2','TRUE'))
    def test_byte_proof_rejects_feasible_false_edge(self):
        self.assertTrue(d.proof_allowed('NarrowStorage#byteBranch','EDGE','if (x > 127) return 9;','TRUE'))
        self.assertFalse(d.proof_allowed('NarrowStorage#byteBranch','EDGE','if (x > 127) return 9;','FALSE'))
    def test_unreachable_operand_retains_both_unreachable_edges(self):
        for edge in ['TRUE','FALSE']:self.assertTrue(d.proof_allowed('BranchControls#nested','EDGE','++a>5',edge))
    def test_overall_constant_decision_does_not_prove_inner_decision_constant(self):
        overall=d.PROOFS['CfgControls#shortCircuit'][1][0]
        self.assertTrue(d.proof_allowed('CfgControls#shortCircuit','MCDC','x>0',group_text=overall))
        self.assertFalse(d.proof_allowed('CfgControls#shortCircuit','MCDC','x>0',group_text='x>0 && ++r>0'))
        self.assertFalse(d.proof_allowed('CfgControls#shortCircuit','EDGE','x>0','FALSE'))
    def test_final_boolean_true_edge_is_impossible_false_edge_is_feasible(self):
        self.assertTrue(d.proof_allowed('DefiniteAssignment#falseAssignment','EDGE','b?2:0','TRUE'))
        self.assertFalse(d.proof_allowed('DefiniteAssignment#falseAssignment','EDGE','b?2:0','FALSE'))
    def test_unknown_construct_is_unresolved(self):
        self.assertFalse(d.proof_allowed('BranchControls#constants','EDGE','unknown','FALSE'))

if __name__=='__main__':unittest.main()
