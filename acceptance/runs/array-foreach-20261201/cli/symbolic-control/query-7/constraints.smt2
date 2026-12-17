(declare-fun |LArrayForEachFixture;.control([I)I#values#0#0| () (_ BitVec 32))
(declare-fun |LArrayForEachFixture;.control([I)I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(assert (or (= |LArrayForEachFixture;.control([I)I#values#0#0| #x00000000)
    (= |LArrayForEachFixture;.control([I)I#values#0#0| #x00000001)))
(assert (bvsge |LArrayForEachFixture;.control([I)I/reference-pool/1/length| #x00000000))
(assert (bvsle |LArrayForEachFixture;.control([I)I/reference-pool/1/length| #x00000008))
(assert (not (= |LArrayForEachFixture;.control([I)I#values#0#0| #x00000000)))
(assert (bvslt #x00000000
       (ite (= |LArrayForEachFixture;.control([I)I#values#0#0| #x00000001)
            |LArrayForEachFixture;.control([I)I/reference-pool/1/length|
            #x00000000)))
(assert (bvslt #x00000000
       (ite (= |LArrayForEachFixture;.control([I)I#values#0#0| #x00000001)
            |LArrayForEachFixture;.control([I)I/reference-pool/1/length|
            #x00000000)))
(assert (not (= |LArrayForEachFixture;.control([I)I#values#0#0| #x00000000)))
(assert (let ((a!1 (and (bvsge #x00000000 #x00000000)
                (bvslt #x00000000
                       (ite (= |LArrayForEachFixture;.control([I)I#values#0#0|
                               #x00000001)
                            |LArrayForEachFixture;.control([I)I/reference-pool/1/length|
                            #x00000000)))))
  (not a!1)))
