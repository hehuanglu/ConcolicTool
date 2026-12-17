(declare-fun |LConditionConsumers;.logicalNegation(I)I#x#0#0| () (_ BitVec 32))
(assert (bvsgt |LConditionConsumers;.logicalNegation(I)I#x#0#0| #x00000000))
(assert (not (not (bvsgt |LConditionConsumers;.logicalNegation(I)I#x#0#0| #x00000000))))
(assert (not (not (not (bvsgt |LConditionConsumers;.logicalNegation(I)I#x#0#0|
                      #x00000000)))))
