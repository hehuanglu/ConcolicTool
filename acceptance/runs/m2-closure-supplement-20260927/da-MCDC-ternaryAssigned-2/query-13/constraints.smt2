(declare-fun |LDefiniteAssignment;.ternaryAssigned(I)I#x#0#0| () (_ BitVec 32))
(assert (bvsgt |LDefiniteAssignment;.ternaryAssigned(I)I#x#0#0| #x00000000))
(assert (bvsgt |LDefiniteAssignment;.ternaryAssigned(I)I#x#0#0| #x00000000))
(assert (not (bvsgt (bvadd |LDefiniteAssignment;.ternaryAssigned(I)I#x#0#0| #x00000001)
            #x00000001)))
(assert (not (not (bvsgt (bvadd |LDefiniteAssignment;.ternaryAssigned(I)I#x#0#0|
                        #x00000001)
                 #x00000001))))
