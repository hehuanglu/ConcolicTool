(declare-fun |LCfgControls;.shortCircuit(I)I#x#0#0| () (_ BitVec 32))
(assert (bvsgt |LCfgControls;.shortCircuit(I)I#x#0#0| #x00000000))
(assert (bvsgt |LCfgControls;.shortCircuit(I)I#x#0#0| #x00000000))
(assert (not (bvsgt (bvadd #x00000000 #x00000001) #x00000000)))
