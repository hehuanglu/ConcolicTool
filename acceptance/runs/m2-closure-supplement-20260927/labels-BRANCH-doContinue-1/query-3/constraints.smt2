(assert (bvslt (bvadd #x00000000 #x00000001) #x00000002))
(assert (bvslt (bvadd #x00000000 #x00000001) #x00000002))
(assert (not (bvslt (bvadd #x00000000 #x00000001 #x00000001) #x00000002)))
(assert (not (not (bvslt (bvadd #x00000000 #x00000001 #x00000001) #x00000002))))
