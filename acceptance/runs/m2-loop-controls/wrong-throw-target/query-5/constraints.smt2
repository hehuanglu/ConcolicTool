(declare-fun |LCfgControls;.selectorException(I)I#x#0#0| () (_ BitVec 32))
(assert (not (= |LCfgControls;.selectorException(I)I#x#0#0| #x00000000)))
(assert (= (bvsdiv #x0000000a |LCfgControls;.selectorException(I)I#x#0#0|) #x00000001))
(assert (let ((a!1 (and true
                (not (= (bvsdiv #x0000000a
                                |LCfgControls;.selectorException(I)I#x#0#0|)
                        #x00000001)))))
  (not (not a!1))))
