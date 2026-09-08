(declare-fun |LCfgControls;.defaults(I)I#x#0#0| () (_ BitVec 32))
(assert (not (= |LCfgControls;.defaults(I)I#x#0#0| #x00000001)))
(assert (and true
     (not (= |LCfgControls;.defaults(I)I#x#0#0| #x00000001))
     (not (= |LCfgControls;.defaults(I)I#x#0#0| #x00000002))))
(assert (not (not (= |LCfgControls;.defaults(I)I#x#0#0| #x00000002))))
