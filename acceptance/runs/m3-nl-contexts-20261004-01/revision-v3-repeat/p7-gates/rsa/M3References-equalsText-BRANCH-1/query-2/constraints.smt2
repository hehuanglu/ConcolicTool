(declare-fun |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
             ()
             (_ BitVec 32))
(declare-fun |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
             ()
             (_ BitVec 32))
(declare-fun |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(declare-fun |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/2/content|
             ()
             (Seq (_ BitVec 16)))
(assert (or (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
       #x00000000)
    (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
       #x00000001)
    (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
       #x00000002)))
(assert (or (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
       #x00000000)
    (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
       #x00000001)
    (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
       #x00000002)))
(assert (<= (seq.len |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/1/content|)
    16))
(assert (<= (seq.len |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/2/content|)
    16))
(assert (not (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
        #x00000000)))
(assert (let ((a!1 (= (ite (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
                      #x00000002)
                   |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/2/content|
                   (ite (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#a#0#0|
                           #x00000001)
                        |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/1/content|
                        (as seq.empty (Seq (_ BitVec 16)))))
              (ite (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
                      #x00000002)
                   |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/2/content|
                   (ite (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
                           #x00000001)
                        |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z/reference-pool/1/content|
                        (as seq.empty (Seq (_ BitVec 16))))))))
(let ((a!2 (not (and (not (= |LM3References;.equalsText(Ljava/lang/String;Ljava/lang/String;)Z#b#0#1|
                             #x00000000))
                     a!1))))
  (not a!2))))
