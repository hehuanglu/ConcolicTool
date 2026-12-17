(declare-fun |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0|
             ()
             (_ BitVec 32))
(declare-fun |LSearchCli;.indexAt(Ljava/lang/String;I)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(assert (or (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)
    (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0| #x00000001)))
(assert (<= (seq.len |LSearchCli;.indexAt(Ljava/lang/String;I)Z/reference-pool/1/content|)
    16))
(assert (not (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)))
(assert (not (not (= #xffffffff #x00000000))))
