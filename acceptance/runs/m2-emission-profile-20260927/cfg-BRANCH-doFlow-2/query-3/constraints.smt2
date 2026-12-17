(assert (bvslt (bvadd #x00000000 #x00000001) #x00000003))
(assert (bvslt (bvadd #x00000000 #x00000001) #x00000003))
(assert (bvslt (bvadd #x00000000 #x00000001 #x00000001) #x00000003))
(assert (not (bvslt (bvadd #x00000000 #x00000001 #x00000001) #x00000003)))
