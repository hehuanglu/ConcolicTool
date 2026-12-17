(declare-fun |LInsertionSort;.sort([I)[I#arr#0#0| () (_ BitVec 32))
(declare-fun |LInsertionSort;.sort([I)[I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(assert (or (= |LInsertionSort;.sort([I)[I#arr#0#0| #x00000000)
    (= |LInsertionSort;.sort([I)[I#arr#0#0| #x00000001)))
(assert (bvsge |LInsertionSort;.sort([I)[I/reference-pool/1/length| #x00000000))
(assert (bvsle |LInsertionSort;.sort([I)[I/reference-pool/1/length| #x00000008))
(assert (not (= |LInsertionSort;.sort([I)[I#arr#0#0| #x00000000)))
(assert (not (bvslt #x00000001
            (ite (= |LInsertionSort;.sort([I)[I#arr#0#0| #x00000001)
                 |LInsertionSort;.sort([I)[I/reference-pool/1/length|
                 #x00000000))))
(assert (let ((a!1 (not (bvslt #x00000001
                       (ite (= |LInsertionSort;.sort([I)[I#arr#0#0| #x00000001)
                            |LInsertionSort;.sort([I)[I/reference-pool/1/length|
                            #x00000000)))))
  (not a!1)))
