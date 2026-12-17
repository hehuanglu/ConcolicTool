(declare-fun |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0|
             ()
             (_ BitVec 32))
(declare-fun |LSearchCli;.startsAt(Ljava/lang/String;I)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(declare-fun |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|
             ()
             (_ BitVec 32))
(assert (or (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)
    (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0| #x00000001)))
(assert (<= (seq.len |LSearchCli;.startsAt(Ljava/lang/String;I)Z/reference-pool/1/content|)
    16))
(assert (not (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)))
(assert (not (bvslt |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1| #x00000000)))
(assert (not (not (= #xffffffff #x00000000))))
