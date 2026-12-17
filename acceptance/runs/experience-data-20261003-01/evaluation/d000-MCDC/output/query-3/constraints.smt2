(declare-fun |LBinarySearch;.binarySearch([II)I#arr#0#0| () (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(assert (or (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)
    (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)))
(assert (bvsge |LBinarySearch;.binarySearch([II)I/reference-pool/1/length| #x00000000))
(assert (bvsle |LBinarySearch;.binarySearch([II)I/reference-pool/1/length| #x00000008))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsle #x00000000
                  (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001))))
  (not a!1)))
(assert (let ((a!1 (bvsle #x00000000
                  (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001))))
  (not (not a!1))))
