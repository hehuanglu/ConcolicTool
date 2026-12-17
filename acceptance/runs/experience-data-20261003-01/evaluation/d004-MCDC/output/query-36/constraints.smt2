(declare-fun |LLinearSearch;.search([II)I#arr#0#0| () (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I#x#0#1| () (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/7|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/6|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/5|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/4|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/3|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/2|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/1|
             ()
             (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/element/0|
             ()
             (_ BitVec 32))
(assert (or (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)
    (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)))
(assert (bvsge |LLinearSearch;.search([II)I/reference-pool/1/length| #x00000000))
(assert (bvsle |LLinearSearch;.search([II)I/reference-pool/1/length| #x00000008))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (bvslt #x00000000
       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
            |LLinearSearch;.search([II)I/reference-pool/1/length|
            #x00000000)))
(assert (bvslt #x00000000
       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
            |LLinearSearch;.search([II)I/reference-pool/1/length|
            #x00000000)))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (and (bvsge #x00000000 #x00000000)
     (bvslt #x00000000
            (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                 |LLinearSearch;.search([II)I/reference-pool/1/length|
                 #x00000000))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LLinearSearch;.search([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LLinearSearch;.search([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LLinearSearch;.search([II)I/reference-pool/1/element/2|)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LLinearSearch;.search([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LLinearSearch;.search([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LLinearSearch;.search([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LLinearSearch;.search([II)I/reference-pool/1/element/6|)))
(let ((a!3 (= (select (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                           (store a!2
                                  #x00000007
                                  |LLinearSearch;.search([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      #x00000000)
              |LLinearSearch;.search([II)I#x#0#1|)))
  (not a!3)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LLinearSearch;.search([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LLinearSearch;.search([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LLinearSearch;.search([II)I/reference-pool/1/element/2|)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LLinearSearch;.search([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LLinearSearch;.search([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LLinearSearch;.search([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LLinearSearch;.search([II)I/reference-pool/1/element/6|)))
(let ((a!3 (= (select (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                           (store a!2
                                  #x00000007
                                  |LLinearSearch;.search([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      #x00000000)
              |LLinearSearch;.search([II)I#x#0#1|)))
  (not a!3)))))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (bvslt (bvadd #x00000000 #x00000001)
       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
            |LLinearSearch;.search([II)I/reference-pool/1/length|
            #x00000000)))
(assert (bvslt (bvadd #x00000000 #x00000001)
       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
            |LLinearSearch;.search([II)I/reference-pool/1/length|
            #x00000000)))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (and (bvsge (bvadd #x00000000 #x00000001) #x00000000)
     (bvslt (bvadd #x00000000 #x00000001)
            (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                 |LLinearSearch;.search([II)I/reference-pool/1/length|
                 #x00000000))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LLinearSearch;.search([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LLinearSearch;.search([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LLinearSearch;.search([II)I/reference-pool/1/element/2|)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LLinearSearch;.search([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LLinearSearch;.search([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LLinearSearch;.search([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LLinearSearch;.search([II)I/reference-pool/1/element/6|)))
(let ((a!3 (= (select (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                           (store a!2
                                  #x00000007
                                  |LLinearSearch;.search([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 #x00000001))
              |LLinearSearch;.search([II)I#x#0#1|)))
  (not a!3)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LLinearSearch;.search([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LLinearSearch;.search([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LLinearSearch;.search([II)I/reference-pool/1/element/2|)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LLinearSearch;.search([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LLinearSearch;.search([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LLinearSearch;.search([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LLinearSearch;.search([II)I/reference-pool/1/element/6|)))
(let ((a!3 (= (select (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                           (store a!2
                                  #x00000007
                                  |LLinearSearch;.search([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 #x00000001))
              |LLinearSearch;.search([II)I#x#0#1|)))
  (not a!3)))))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (bvslt (bvadd #x00000000 #x00000001 #x00000001)
       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
            |LLinearSearch;.search([II)I/reference-pool/1/length|
            #x00000000)))
(assert (bvslt (bvadd #x00000000 #x00000001 #x00000001)
       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
            |LLinearSearch;.search([II)I/reference-pool/1/length|
            #x00000000)))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (and (bvsge (bvadd #x00000000 #x00000001 #x00000001) #x00000000)
     (bvslt (bvadd #x00000000 #x00000001 #x00000001)
            (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                 |LLinearSearch;.search([II)I/reference-pool/1/length|
                 #x00000000))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LLinearSearch;.search([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LLinearSearch;.search([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LLinearSearch;.search([II)I/reference-pool/1/element/2|)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LLinearSearch;.search([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LLinearSearch;.search([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LLinearSearch;.search([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LLinearSearch;.search([II)I/reference-pool/1/element/6|)))
(let ((a!3 (= (select (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                           (store a!2
                                  #x00000007
                                  |LLinearSearch;.search([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 #x00000001 #x00000001))
              |LLinearSearch;.search([II)I#x#0#1|)))
  (not a!3)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LLinearSearch;.search([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LLinearSearch;.search([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LLinearSearch;.search([II)I/reference-pool/1/element/2|)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LLinearSearch;.search([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LLinearSearch;.search([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LLinearSearch;.search([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LLinearSearch;.search([II)I/reference-pool/1/element/6|)))
(let ((a!3 (= (select (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                           (store a!2
                                  #x00000007
                                  |LLinearSearch;.search([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 #x00000001 #x00000001))
              |LLinearSearch;.search([II)I#x#0#1|)))
  (not a!3)))))
(assert (not (= |LLinearSearch;.search([II)I#arr#0#0| #x00000000)))
(assert (not (bvslt (bvadd #x00000000 #x00000001 #x00000001 #x00000001)
            (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                 |LLinearSearch;.search([II)I/reference-pool/1/length|
                 #x00000000))))
(assert (let ((a!1 (not (bvslt (bvadd #x00000000 #x00000001 #x00000001 #x00000001)
                       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                            |LLinearSearch;.search([II)I/reference-pool/1/length|
                            #x00000000)))))
  (not a!1)))
