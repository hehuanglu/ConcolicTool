(declare-fun |LNarrowingExpressions;.byteBranch(I)I#x#0#0| () (_ BitVec 32))
(assert (not (bvslt ((_ sign_extend 24)
              ((_ extract 7 0) |LNarrowingExpressions;.byteBranch(I)I#x#0#0|))
            #x00000000)))
