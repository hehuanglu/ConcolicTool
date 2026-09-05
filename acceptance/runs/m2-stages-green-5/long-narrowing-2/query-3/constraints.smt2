(declare-fun |LLongExpressions;.narrowing(J)I#x#0#0| () (_ BitVec 64))
(assert (bvslt ((_ extract 31 0) |LLongExpressions;.narrowing(J)I#x#0#0|) #x00000000))
(assert (not (bvslt ((_ extract 31 0) |LLongExpressions;.narrowing(J)I#x#0#0|)
            #x00000000)))
