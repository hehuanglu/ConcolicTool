(declare-fun |LLongExpressions;.overflow(J)Z#x#0#0| () (_ BitVec 64))
(assert (let ((a!1 (not (bvslt (bvadd |LLongExpressions;.overflow(J)Z#x#0#0|
                              ((_ sign_extend 32) #x00000001))
                       |LLongExpressions;.overflow(J)Z#x#0#0|))))
  (not a!1)))
