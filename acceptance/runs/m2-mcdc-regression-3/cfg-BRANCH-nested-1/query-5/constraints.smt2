(declare-fun |LCfgControls;.nested(I)I#x#0#0| () (_ BitVec 32))
(assert (= |LCfgControls;.nested(I)I#x#0#0| #x00000001))
(assert (not (and true (not (= |LCfgControls;.nested(I)I#x#0#0| #x00000001)))))
(assert (= (bvadd |LCfgControls;.nested(I)I#x#0#0| #x00000001) #x00000002))
(assert (let ((a!1 (and true
                (not (= (bvadd |LCfgControls;.nested(I)I#x#0#0| #x00000001)
                        #x00000002)))))
  (not (not a!1))))
