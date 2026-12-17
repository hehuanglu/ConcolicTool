(declare-fun |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0|
             ()
             (_ BitVec 32))
(declare-fun |LSearchCli;.indexAt(Ljava/lang/String;I)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(declare-fun |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|
             ()
             (_ BitVec 32))
(assert (or (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)
    (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0| #x00000001)))
(assert (<= (seq.len |LSearchCli;.indexAt(Ljava/lang/String;I)Z/reference-pool/1/content|)
    16))
(assert (not (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0| #x00000000)))
(assert (not (= #xffffffff #x00000000)))
(assert (let ((a!1 ((_ int_to_bv 32)
             (seq.len (seq.++ (as seq.empty (Seq (_ BitVec 16)))
                              (seq.unit #x0061)))))
      (a!2 ((_ int_to_bv 32)
             (seq.len (ite (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0|
                              #x00000001)
                           |LSearchCli;.indexAt(Ljava/lang/String;I)Z/reference-pool/1/content|
                           (as seq.empty (Seq (_ BitVec 16)))))))
      (a!4 (- (ubv_to_int (ite (bvslt |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|
                                      #x00000000)
                               #x00000000
                               |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|))
              4294967296)))
(let ((a!3 (ite (bvsgt (ite (bvslt |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|
                                   #x00000000)
                            #x00000000
                            |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|)
                       a!2)
                a!2
                (ite (bvslt |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|
                            #x00000000)
                     #x00000000
                     |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|)))
      (a!5 (ite (bvslt (ite (bvslt |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|
                                   #x00000000)
                            #x00000000
                            |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|)
                       #x00000000)
                a!4
                (ubv_to_int (ite (bvslt |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|
                                        #x00000000)
                                 #x00000000
                                 |LSearchCli;.indexAt(Ljava/lang/String;I)Z#offset#0#1|)))))
(let ((a!6 ((_ int_to_bv 32)
             (seq.indexof (ite (= |LSearchCli;.indexAt(Ljava/lang/String;I)Z#text#0#0|
                                  #x00000001)
                               |LSearchCli;.indexAt(Ljava/lang/String;I)Z/reference-pool/1/content|
                               (as seq.empty (Seq (_ BitVec 16))))
                          (seq.++ (as seq.empty (Seq (_ BitVec 16)))
                                  (seq.unit #x0061))
                          a!5))))
(let ((a!7 (not (= (ite (= a!1 #x00000000) a!3 a!6) #x00000001))))
  (not a!7))))))
