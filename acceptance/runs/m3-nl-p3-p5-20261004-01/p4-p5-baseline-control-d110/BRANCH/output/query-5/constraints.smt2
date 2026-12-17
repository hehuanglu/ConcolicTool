(declare-fun |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#haystack#0#0|
             ()
             (_ BitVec 32))
(declare-fun |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#needle#0#1|
             ()
             (_ BitVec 32))
(declare-fun |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I/reference-pool/1/content|
             ()
             (Seq (_ BitVec 16)))
(declare-fun |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I/reference-pool/2/content|
             ()
             (Seq (_ BitVec 16)))
(assert (or (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#haystack#0#0|
       #x00000000)
    (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#haystack#0#0|
       #x00000001)
    (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#haystack#0#0|
       #x00000002)))
(assert (or (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#needle#0#1|
       #x00000000)
    (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#needle#0#1|
       #x00000001)
    (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#needle#0#1|
       #x00000002)))
(assert (<= (seq.len |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I/reference-pool/1/content|)
    16))
(assert (<= (seq.len |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I/reference-pool/2/content|)
    16))
(assert (not (= #xffffffff #x00000000)))
(assert (not false))
(assert (not false))
(assert (not (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#haystack#0#0|
        #x00000000)))
(assert (not (not (not (= |Lprob_0028;.strStr(Ljava/lang/String;Ljava/lang/String;)I#needle#0#1|
                  #x00000000)))))
