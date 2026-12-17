(declare-fun |LCfgControls;.noDefault(I)I#x#0#0| () (_ BitVec 32))
(assert (= |LCfgControls;.noDefault(I)I#x#0#0| #x00000001))
(assert (let ((a!1 (not (and true
                     (not (= |LCfgControls;.noDefault(I)I#x#0#0| #x00000001))))))
  (not a!1)))
