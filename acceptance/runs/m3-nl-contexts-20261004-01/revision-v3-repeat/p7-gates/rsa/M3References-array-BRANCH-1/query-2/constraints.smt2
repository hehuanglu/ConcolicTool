(declare-fun |LM3References;.array([II)I#a#0#0| () (_ BitVec 32))
(declare-fun |LM3References;.array([II)I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(declare-fun |LM3References;.array([II)I#i#0#1| () (_ BitVec 32))
(assert (or (= |LM3References;.array([II)I#a#0#0| #x00000000)
    (= |LM3References;.array([II)I#a#0#0| #x00000001)))
(assert (bvsge |LM3References;.array([II)I/reference-pool/1/length| #x00000000))
(assert (bvsle |LM3References;.array([II)I/reference-pool/1/length| #x00000008))
(assert (not (= |LM3References;.array([II)I#a#0#0| #x00000000)))
(assert (let ((a!1 (and (bvsge |LM3References;.array([II)I#i#0#1| #x00000000)
                (bvslt |LM3References;.array([II)I#i#0#1|
                       (ite (= |LM3References;.array([II)I#a#0#0| #x00000001)
                            |LM3References;.array([II)I/reference-pool/1/length|
                            #x00000000)))))
  (not (not a!1))))
