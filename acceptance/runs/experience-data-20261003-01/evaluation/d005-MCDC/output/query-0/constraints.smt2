(declare-fun |LSelectionSort;.selectionSort([I)[I#arr#0#0| () (_ BitVec 32))
(declare-fun |LSelectionSort;.selectionSort([I)[I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(assert (or (= |LSelectionSort;.selectionSort([I)[I#arr#0#0| #x00000000)
    (= |LSelectionSort;.selectionSort([I)[I#arr#0#0| #x00000001)))
(assert (bvsge |LSelectionSort;.selectionSort([I)[I/reference-pool/1/length| #x00000000))
(assert (bvsle |LSelectionSort;.selectionSort([I)[I/reference-pool/1/length| #x00000008))
(assert (not (not (not (= |LSelectionSort;.selectionSort([I)[I#arr#0#0| #x00000000)))))
