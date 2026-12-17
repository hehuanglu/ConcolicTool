(declare-fun |LConditionConsumers;.selector(I)I#x#0#0| () (_ BitVec 32))
(assert (bvsgt |LConditionConsumers;.selector(I)I#x#0#0| #x00000000))
(assert (bvsgt |LConditionConsumers;.selector(I)I#x#0#0| #x00000000))
(assert (bvsgt |LConditionConsumers;.selector(I)I#x#0#0| #x00000000))
(assert (bvsgt |LConditionConsumers;.selector(I)I#x#0#0| #x00000000))
(assert (not (= (bvadd |LConditionConsumers;.selector(I)I#x#0#0| #x00000001 #x00000001)
        #x00000003)))
(assert (let ((a!1 (and true
                (not (= (bvadd |LConditionConsumers;.selector(I)I#x#0#0|
                               #x00000001
                               #x00000001)
                        #x00000003)))))
  (not a!1)))
