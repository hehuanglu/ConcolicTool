(declare-fun |LM3References;.array([II)I#a#0#0| () (_ BitVec 32))
(declare-fun |LM3References;.array([II)I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(assert (or (= |LM3References;.array([II)I#a#0#0| #x00000000)
    (= |LM3References;.array([II)I#a#0#0| #x00000001)))
(assert (bvsge |LM3References;.array([II)I/reference-pool/1/length| #x00000000))
(assert (bvsle |LM3References;.array([II)I/reference-pool/1/length| #x00000008))
(assert (not (not (not (= |LM3References;.array([II)I#a#0#0| #x00000000)))))
