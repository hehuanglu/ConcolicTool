(declare-fun |LSearchCli;.starts(Ljava/lang/String;)Z#text#0#0|
             ()
             (_ BitVec 32))
(declare-fun |LSearchCli;.starts(Ljava/lang/String;)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(assert (or (= |LSearchCli;.starts(Ljava/lang/String;)Z#text#0#0| #x00000000)
    (= |LSearchCli;.starts(Ljava/lang/String;)Z#text#0#0| #x00000001)))
(assert (<= (seq.len |LSearchCli;.starts(Ljava/lang/String;)Z/reference-pool/1/content|)
    16))
(assert (not (= |LSearchCli;.starts(Ljava/lang/String;)Z#text#0#0| #x00000000)))
(assert (not (not (= #xffffffff #x00000000))))
