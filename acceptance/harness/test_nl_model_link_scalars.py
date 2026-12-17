"""Independent raw syntax/signed-scalar controls; no solver execution or DGN upgrade."""
import unittest
from nl_model_link import scalar_models, LinkError

class Scalars(unittest.TestCase):
 def test_signed_minima_and_quoted_binding_names(self):
  raw="(model (define-fun |LType;.f(JI)Z#x#0| () (_ BitVec 64) #x8000000000000000) (define-fun y () (_ BitVec 32) (_ bv4294967295 32)) (define-fun z () Bool true))"
  self.assertEqual({"LType;.f(JI)Z#x#0":("INT64",-2**63),"y":("INT32",-1),"z":("BOOL",1)},scalar_models(raw))
 def test_unsigned_maxima_and_binary(self):
  raw="(define-fun x () (_ BitVec 64) (_ bv18446744073709551615 64)) (define-fun y () (_ BitVec 32) #b10000000000000000000000000000000) (define-fun z () Bool false)"
  self.assertEqual({"x":("INT64",-1),"y":("INT32",-2**31),"z":("BOOL",0)},scalar_models(raw))
 def test_duplicate_and_wrong_width_are_rejected(self):
  for raw in ["(define-fun x () Bool true) (define-fun x () Bool false)","(define-fun x () (_ BitVec 32) #xff)","(define-fun x () (_ BitVec 64) (_ bv1 32))","(define-fun |bad () Bool true)","(define-fun x () (_ BitVec 32) (_ bv4294967296 32))"]:
   with self.subTest(raw=raw),self.assertRaises(LinkError):scalar_models(raw)
 def test_unsupported_sorts_never_claim_scalar_value(self):
  self.assertEqual({"x":("UNSUPPORTED",None)},scalar_models("(define-fun x () (Seq (_ BitVec 16)) seq.empty)"))

if __name__=="__main__":unittest.main()
