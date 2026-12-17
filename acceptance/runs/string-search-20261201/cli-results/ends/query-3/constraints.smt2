(declare-fun |LSearchCli;.ends(Ljava/lang/String;)Z#text#0#0| () (_ BitVec 32))
(declare-fun |LSearchCli;.ends(Ljava/lang/String;)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(assert (or (= |LSearchCli;.ends(Ljava/lang/String;)Z#text#0#0| #x00000000)
    (= |LSearchCli;.ends(Ljava/lang/String;)Z#text#0#0| #x00000001)))
(assert (<= (seq.len |LSearchCli;.ends(Ljava/lang/String;)Z/reference-pool/1/content|)
    16))
(assert (not (= |LSearchCli;.ends(Ljava/lang/String;)Z#text#0#0| #x00000000)))
(assert (not (= #xffffffff #x00000000)))
(assert (let ((a!1 (not (seq.suffixof (seq.++ (as seq.empty (Seq (_ BitVec 16)))
                                      (seq.unit #x0061))
                              (ite (= |LSearchCli;.ends(Ljava/lang/String;)Z#text#0#0|
                                      #x00000001)
                                   |LSearchCli;.ends(Ljava/lang/String;)Z/reference-pool/1/content|
                                   (as seq.empty (Seq (_ BitVec 16))))))))
  (not a!1)))
