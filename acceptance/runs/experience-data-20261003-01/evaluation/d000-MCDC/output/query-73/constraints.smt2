(declare-fun |LBinarySearch;.binarySearch([II)I#arr#0#0| () (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I#x#0#1| () (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|
             ()
             (_ BitVec 32))
(declare-fun |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|
             ()
             (_ BitVec 32))
(assert (or (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)
    (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)))
(assert (bvsge |LBinarySearch;.binarySearch([II)I/reference-pool/1/length| #x00000000))
(assert (bvsle |LBinarySearch;.binarySearch([II)I/reference-pool/1/length| #x00000008))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (bvsle #x00000000
       (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000)
              #x00000001)))
(assert (bvsle #x00000000
       (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000)
              #x00000001)))
(assert (not (= #x00000002 #x00000000)))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
  (and (bvsge (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000000)
       (bvslt (bvadd #x00000000 (bvsdiv a!1 #x00000002))
              (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|)))
(let ((a!4 (= (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                              #x00000001)
                           (store a!2
                                  #x00000007
                                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 (bvsdiv a!3 #x00000002)))
              |LBinarySearch;.binarySearch([II)I#x#0#1|)))
  (not a!4)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|)))
(let ((a!4 (= (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                              #x00000001)
                           (store a!2
                                  #x00000007
                                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 (bvsdiv a!3 #x00000002)))
              |LBinarySearch;.binarySearch([II)I#x#0#1|)))
  (not a!4)))))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
  (and (bvsge (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000000)
       (bvslt (bvadd #x00000000 (bvsdiv a!1 #x00000002))
              (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|)))
(let ((a!4 (bvslt (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                  #x00000001)
                               (store a!2
                                      #x00000007
                                      |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                               ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                 #x00000000))
                          (bvadd #x00000000 (bvsdiv a!3 #x00000002)))
                  |LBinarySearch;.binarySearch([II)I#x#0#1|)))
  (not a!4)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|)))
(let ((a!4 (bvslt (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                  #x00000001)
                               (store a!2
                                      #x00000007
                                      |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                               ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                 #x00000000))
                          (bvadd #x00000000 (bvsdiv a!3 #x00000002)))
                  |LBinarySearch;.binarySearch([II)I#x#0#1|)))
  (not a!4)))))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
  (bvsle #x00000000
         (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001))))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
  (bvsle #x00000000
         (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001))))
(assert (not (= #x00000002 #x00000000)))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
  (and (bvsge (bvadd #x00000000 (bvsdiv a!2 #x00000002)) #x00000000)
       (bvslt (bvadd #x00000000 (bvsdiv a!2 #x00000002))
              (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000))))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!5 (= (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                              #x00000001)
                           (store a!2
                                  #x00000007
                                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 (bvsdiv a!4 #x00000002)))
              |LBinarySearch;.binarySearch([II)I#x#0#1|)))
  (not a!5)))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!5 (= (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                              #x00000001)
                           (store a!2
                                  #x00000007
                                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                           ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                             #x00000000))
                      (bvadd #x00000000 (bvsdiv a!4 #x00000002)))
              |LBinarySearch;.binarySearch([II)I#x#0#1|)))
  (not a!5)))))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
  (and (bvsge (bvadd #x00000000 (bvsdiv a!2 #x00000002)) #x00000000)
       (bvslt (bvadd #x00000000 (bvsdiv a!2 #x00000002))
              (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000))))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
  (bvslt (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                      (store a!2
                             #x00000007
                             |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                      ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                        #x00000000))
                 (bvadd #x00000000 (bvsdiv a!4 #x00000002)))
         |LBinarySearch;.binarySearch([II)I#x#0#1|))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
  (bvslt (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                      (store a!2
                             #x00000007
                             |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                      ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                        #x00000000))
                 (bvadd #x00000000 (bvsdiv a!4 #x00000002)))
         |LBinarySearch;.binarySearch([II)I#x#0#1|))))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
  (bvsle (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
         (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)))))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
  (bvsle (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
         (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)))))
(assert (not (= #x00000002 #x00000000)))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!3 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001))))
(let ((a!4 (bvadd (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
                  (bvsdiv a!3 #x00000002))))
  (and (bvsge a!4 #x00000000)
       (bvslt a!4
              (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000))))))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!5 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001))))
(let ((a!6 (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                           #x00000001)
                        (store a!2
                               #x00000007
                               |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                        ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                          #x00000000))
                   (bvadd (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001)
                          (bvsdiv a!5 #x00000002)))))
  (not (= a!6 |LBinarySearch;.binarySearch([II)I#x#0#1|)))))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!5 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001))))
(let ((a!6 (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                           #x00000001)
                        (store a!2
                               #x00000007
                               |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                        ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                          #x00000000))
                   (bvadd (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001)
                          (bvsdiv a!5 #x00000002)))))
  (not (= a!6 |LBinarySearch;.binarySearch([II)I#x#0#1|)))))))
(assert (not (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000000)))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!3 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001))))
(let ((a!4 (bvadd (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
                  (bvsdiv a!3 #x00000002))))
  (and (bvsge a!4 #x00000000)
       (bvslt a!4
              (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0| #x00000001)
                   |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                   #x00000000))))))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!5 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001))))
(let ((a!6 (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                           #x00000001)
                        (store a!2
                               #x00000007
                               |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                        ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                          #x00000000))
                   (bvadd (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001)
                          (bvsdiv a!5 #x00000002)))))
  (not (bvslt a!6 |LBinarySearch;.binarySearch([II)I#x#0#1|)))))))
(assert (let ((a!1 (store (store (store ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                                  #x00000000)
                                #x00000000
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/0|)
                         #x00000001
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/1|)
                  #x00000002
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/2|))
      (a!3 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (store (store (store (store a!1
                                       #x00000003
                                       |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/3|)
                                #x00000004
                                |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/4|)
                         #x00000005
                         |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/5|)
                  #x00000006
                  |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/6|))
      (a!4 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!5 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!3 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001))))
(let ((a!6 (select (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                           #x00000001)
                        (store a!2
                               #x00000007
                               |LBinarySearch;.binarySearch([II)I/reference-pool/1/element/7|)
                        ((as const (Array (_ BitVec 32) (_ BitVec 32)))
                          #x00000000))
                   (bvadd (bvadd #x00000000 (bvsdiv a!4 #x00000002) #x00000001)
                          (bvsdiv a!5 #x00000002)))))
  (not (bvslt a!6 |LBinarySearch;.binarySearch([II)I#x#0#1|)))))))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!3 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001))))
(let ((a!4 (bvsub (bvadd (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
                         (bvsdiv a!3 #x00000002))
                  #x00000001)))
  (not (bvsle (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001) a!4)))))))
(assert (let ((a!1 (bvsub (bvsub (ite (= |LBinarySearch;.binarySearch([II)I#arr#0#0|
                                 #x00000001)
                              |LBinarySearch;.binarySearch([II)I/reference-pool/1/length|
                              #x00000000)
                         #x00000001)
                  #x00000000)))
(let ((a!2 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  #x00000000)))
(let ((a!3 (bvsub (bvsub (bvadd #x00000000 (bvsdiv a!1 #x00000002)) #x00000001)
                  (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001))))
(let ((a!4 (bvsub (bvadd (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
                         (bvsdiv a!3 #x00000002))
                  #x00000001)))
(let ((a!5 (not (bvsle (bvadd #x00000000 (bvsdiv a!2 #x00000002) #x00000001)
                       a!4))))
  (not a!5)))))))
