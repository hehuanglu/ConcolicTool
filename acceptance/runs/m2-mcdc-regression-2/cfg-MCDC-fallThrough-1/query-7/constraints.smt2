(declare-fun |LCfgControls;.fallThrough(I)I#x#0#0| () (_ BitVec 32))
(assert (not (= |LCfgControls;.fallThrough(I)I#x#0#0| #x00000001)))
(assert (= |LCfgControls;.fallThrough(I)I#x#0#0| #x00000002))
(assert (let ((a!1 (not (and true
                     (not (= |LCfgControls;.fallThrough(I)I#x#0#0| #x00000001))
                     (not (= |LCfgControls;.fallThrough(I)I#x#0#0| #x00000002))))))
  (not a!1)))
