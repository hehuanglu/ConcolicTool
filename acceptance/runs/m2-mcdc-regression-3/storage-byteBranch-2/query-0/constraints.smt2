(declare-fun |LNarrowStorage;.byteBranch(B)I#x#0#0| () (_ BitVec 32))
(assert (bvsge |LNarrowStorage;.byteBranch(B)I#x#0#0| #xffffff80))
(assert (bvsle |LNarrowStorage;.byteBranch(B)I#x#0#0| #x0000007f))
(assert (not (not (bvsgt |LNarrowStorage;.byteBranch(B)I#x#0#0| #x0000007f))))
