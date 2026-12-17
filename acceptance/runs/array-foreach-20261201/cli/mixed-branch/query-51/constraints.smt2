(declare-fun |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0| () Bool)
(assert (not (= #xfffe7960 #x00000000)))
(assert (bvslt #x00000000 #x00000002))
(assert (bvslt #x00000000 #x00000002))
(assert (not (= #xfffe7960 #x00000000)))
(assert (and (bvsge #x00000000 #x00000000) (bvslt #x00000000 #x00000002)))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (bvslt #x00000000
         (ite (= a!1 #xfffe795e)
              #x00000002
              (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (bvslt #x00000000
         (ite (= a!1 #xfffe795e)
              #x00000002
              (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (bvslt #x00000000
                  (ite (= a!1 #xfffe795e)
                       #x00000002
                       (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
  (and (bvsge #x00000000 #x00000000) a!2))))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (ite (= a!1 #xfffe795f)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000001)
                       #x00000001
                       #x00000002)
                ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000))))
(let ((a!3 (ite (= a!1 #xfffe795e)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000003)
                       #x00000001
                       #x00000004)
                a!2)))
  (not (= (select a!3 #x00000000) #x00000003))))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (ite (= a!1 #xfffe795f)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000001)
                       #x00000001
                       #x00000002)
                ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000))))
(let ((a!3 (ite (= a!1 #xfffe795e)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000003)
                       #x00000001
                       #x00000004)
                a!2)))
  (not (= (select a!3 #x00000000) #x00000003))))))
(assert (not false))
(assert (not false))
(assert (not false))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (bvslt (bvadd #x00000000 #x00000001)
         (ite (= a!1 #xfffe795e)
              #x00000002
              (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (bvslt (bvadd #x00000000 #x00000001)
         (ite (= a!1 #xfffe795e)
              #x00000002
              (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (bvslt (bvadd #x00000000 #x00000001)
                  (ite (= a!1 #xfffe795e)
                       #x00000002
                       (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
  (and (bvsge (bvadd #x00000000 #x00000001) #x00000000) a!2))))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (ite (= a!1 #xfffe795f)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000001)
                       #x00000001
                       #x00000002)
                ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000))))
(let ((a!3 (ite (= a!1 #xfffe795e)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000003)
                       #x00000001
                       #x00000004)
                a!2)))
  (not (= (select a!3 (bvadd #x00000000 #x00000001)) #x00000003))))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (ite (= a!1 #xfffe795f)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000001)
                       #x00000001
                       #x00000002)
                ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000))))
(let ((a!3 (ite (= a!1 #xfffe795e)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000003)
                       #x00000001
                       #x00000004)
                a!2)))
  (not (= (select a!3 (bvadd #x00000000 #x00000001)) #x00000003))))))
(assert (not false))
(assert (not false))
(assert (not false))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (bvslt (bvadd #x00000000 #x00000001 #x00000001)
                  (ite (= a!1 #xfffe795e)
                       #x00000002
                       (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
  (not a!2))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   #x00000000)))
(let ((a!2 (bvslt (bvadd #x00000000 #x00000001 #x00000001)
                  (ite (= a!1 #xfffe795e)
                       #x00000002
                       (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
  (not a!2))))
(assert (not (= #xfffe7960 #x00000000)))
(assert (bvslt (bvadd #x00000000 #x00000001) #x00000002))
(assert (bvslt (bvadd #x00000000 #x00000001) #x00000002))
(assert (not (= #xfffe7960 #x00000000)))
(assert (and (bvsge (bvadd #x00000000 #x00000001) #x00000000)
     (bvslt (bvadd #x00000000 #x00000001) #x00000002)))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
  (bvslt #x00000000
         (ite (= a!1 #xfffe795e)
              #x00000002
              (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
  (bvslt #x00000000
         (ite (= a!1 #xfffe795e)
              #x00000002
              (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
  (not (= a!1 #x00000000))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
(let ((a!2 (bvslt #x00000000
                  (ite (= a!1 #xfffe795e)
                       #x00000002
                       (ite (= a!1 #xfffe795f) #x00000002 #x00000000)))))
  (and (bvsge #x00000000 #x00000000) a!2))))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (not |LArrayForEachFixture;.cliMixed(Z)I#exhaust#0#0|))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
(let ((a!2 (ite (= a!1 #xfffe795f)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000001)
                       #x00000001
                       #x00000002)
                ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000))))
(let ((a!3 (ite (= a!1 #xfffe795e)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000003)
                       #x00000001
                       #x00000004)
                a!2)))
  (= (select a!3 #x00000000) #x00000003)))))
(assert (let ((a!1 (select (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                   #x00000000)
                                 #x00000000
                                 #xfffe795f)
                          #x00000001
                          #xfffe795e)
                   (bvadd #x00000000 #x00000001))))
(let ((a!2 (ite (= a!1 #xfffe795f)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000001)
                       #x00000001
                       #x00000002)
                ((as const (Array (_ BitVec 32) (_ BitVec 32))) #x00000000))))
(let ((a!3 (ite (= a!1 #xfffe795e)
                (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                #x00000000)
                              #x00000000
                              #x00000003)
                       #x00000001
                       #x00000004)
                a!2)))
  (= (select a!3 #x00000000) #x00000003)))))
(assert true)
(assert true)
(assert (not true))
