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
(assert (not (= #xffffffff #x00000000)))
(assert (let ((a!1 ((_ int_to_bv 32)
             (seq.len (ite (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0|
                              #x00000001)
                           |LSearchCli;.startsAt(Ljava/lang/String;I)Z/reference-pool/1/content|
                           (as seq.empty (Seq (_ BitVec 16))))))))
(let ((a!2 (ite (bvslt (bvsub a!1
                              |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|)
                       #x00000000)
                (- (ubv_to_int (bvsub a!1
                                      |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|))
                   4294967296)
                (ubv_to_int (bvsub a!1
                                   |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|)))))
(let ((a!3 (seq.extract (ite (= |LSearchCli;.startsAt(Ljava/lang/String;I)Z#text#0#0|
                                #x00000001)
                             |LSearchCli;.startsAt(Ljava/lang/String;I)Z/reference-pool/1/content|
                             (as seq.empty (Seq (_ BitVec 16))))
                        (ite (bvslt |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|
                                    #x00000000)
                             (- (ubv_to_int |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|)
                                4294967296)
                             (ubv_to_int |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|))
                        a!2)))
(let ((a!4 (and (bvsle |LSearchCli;.startsAt(Ljava/lang/String;I)Z#offset#0#1|
                       a!1)
                (seq.prefixof (seq.++ (as seq.empty (Seq (_ BitVec 16)))
                                      (seq.unit #x0061))
                              a!3))))
  (not (not a!4)))))))
