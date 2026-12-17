(declare-fun |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0|
             ()
             (_ BitVec 32))
(declare-fun |LSearchCli;.startsAt(Ljava/lang/String;I)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(assert (or (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)
    (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0| #x00000001)))
(assert (<= (seq.len |LSearchCli;.startsAt(Ljava/lang/String;I)Z/reference-pool/1/content|)
    16))
(assert (not (not (not (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0|
                  #x00000000)))))
