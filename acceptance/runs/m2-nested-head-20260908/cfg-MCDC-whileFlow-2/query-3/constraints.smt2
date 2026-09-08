(assert (bvslt #x00000000 #x00000003))
(assert (bvslt #x00000000 #x00000003))
(assert (not (= (bvadd #x00000000 #x00000001) #x00000002)))
(assert (not (not (= (bvadd #x00000000 #x00000001) #x00000002))))
