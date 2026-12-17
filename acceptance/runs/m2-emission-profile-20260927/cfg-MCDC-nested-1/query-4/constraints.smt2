(declare-fun |LCfgControls;.nested(I)I#x#0#0| () (_ BitVec 32))
(assert (= |LCfgControls;.nested(I)I#x#0#0| #x00000001))
(assert (not (and true (not (= |LCfgControls;.nested(I)I#x#0#0| #x00000001)))))
(assert (not (= (bvadd |LCfgControls;.nested(I)I#x#0#0| #x00000001) #x00000002)))
