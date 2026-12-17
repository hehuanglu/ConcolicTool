(declare-fun |LConditionConsumers;.incompleteDecision(I)I#x#0#0|
             ()
             (_ BitVec 32))
(assert (bvsgt |LConditionConsumers;.incompleteDecision(I)I#x#0#0| #x00000000))
(assert (bvsgt |LConditionConsumers;.incompleteDecision(I)I#x#0#0| #x00000000))
(assert (let ((a!1 (not (not (= (bvsub |LConditionConsumers;.incompleteDecision(I)I#x#0#0|
                               #x00000001)
                        #x00000000)))))
  (not a!1)))
