(declare-fun |LNarrowingExpressions;.charBranch(I)I#x#0#0| () (_ BitVec 32))
(assert (not (bvsgt ((_ zero_extend 16)
              ((_ extract 15 0) |LNarrowingExpressions;.charBranch(I)I#x#0#0|))
            #x00007fff)))
