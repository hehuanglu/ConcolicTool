(declare-fun |LNarrowingExpressions;.shortBranch(I)I#x#0#0| () (_ BitVec 32))
(assert (not (bvslt ((_ sign_extend 16)
              ((_ extract 15 0) |LNarrowingExpressions;.shortBranch(I)I#x#0#0|))
            #x00000000)))
