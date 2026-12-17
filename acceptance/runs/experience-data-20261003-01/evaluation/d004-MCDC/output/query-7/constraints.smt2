(declare-fun |LLinearSearch;.search([II)I#arr#0#0| () (_ BitVec 32))
(declare-fun |LLinearSearch;.search([II)I/reference-pool/1/length|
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
(assert (let ((a!1 (and (bvsge #x00000000 #x00000000)
                (bvslt #x00000000
                       (ite (= |LLinearSearch;.search([II)I#arr#0#0| #x00000001)
                            |LLinearSearch;.search([II)I/reference-pool/1/length|
                            #x00000000)))))
  (not a!1)))
