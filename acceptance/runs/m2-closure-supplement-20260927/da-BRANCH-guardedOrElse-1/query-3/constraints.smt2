(declare-fun |LDefiniteAssignment;.guardedOrElse(I)I#x#0#0| () (_ BitVec 32))
(assert (not (bvsgt |LDefiniteAssignment;.guardedOrElse(I)I#x#0#0| #x00000000)))
(assert (not (bvsgt |LDefiniteAssignment;.guardedOrElse(I)I#x#0#0| #x00000000)))
(assert (not (bvsgt (bvsub |LDefiniteAssignment;.guardedOrElse(I)I#x#0#0| #x00000001)
            #x00000000)))
(assert (not (not (bvsgt (bvsub |LDefiniteAssignment;.guardedOrElse(I)I#x#0#0|
                        #x00000001)
                 #x00000000))))
