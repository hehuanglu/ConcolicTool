(declare-fun |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| () (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/length|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/0|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/1|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/2|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/3|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/4|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/5|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/6|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/7|
             ()
             (_ BitVec 32))
(declare-fun |LM3Checkpoint;.byteGuard([BI)Z#i#0#1| () (_ BitVec 32))
(assert (or (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000000)
    (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000001)))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/length| #x00000000))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/length| #x00000008))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/0| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/0| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/1| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/1| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/2| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/2| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/3| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/3| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/4| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/4| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/5| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/5| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/6| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/6| #x0000007f))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/7| #xffffff80))
(assert (bvsle |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/element/7| #x0000007f))
(assert (not (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000000)))
(assert (not (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000000)))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z#i#0#1| #x00000000))
(assert (bvsge |LM3Checkpoint;.byteGuard([BI)Z#i#0#1| #x00000000))
(assert true)
(assert true)
(assert true)
(assert (not (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000000)))
(assert (bvslt |LM3Checkpoint;.byteGuard([BI)Z#i#0#1|
       (ite (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000001)
            |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/length|
            #x00000000)))
(assert (bvslt |LM3Checkpoint;.byteGuard([BI)Z#i#0#1|
       (ite (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000001)
            |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/length|
            #x00000000)))
(assert true)
(assert true)
(assert true)
(assert (not (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0| #x00000000)))
(assert (let ((a!1 (and (bvsge |LM3Checkpoint;.byteGuard([BI)Z#i#0#1| #x00000000)
                (bvslt |LM3Checkpoint;.byteGuard([BI)Z#i#0#1|
                       (ite (= |LM3Checkpoint;.byteGuard([BI)Z#a#0#0|
                               #x00000001)
                            |LM3Checkpoint;.byteGuard([BI)Z/reference-pool/1/length|
                            #x00000000)))))
  (not a!1)))
