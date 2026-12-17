# M3 checkpoint — reference codec và String encoding probe (chưa đóng)

Ngày 28/09/2026. Đây là change note cho lát cắt đầu của
[checkpoint](M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md), không phải
báo cáo so sánh String/array cho List, A05/A06 pass, hay M3 closure.

## Authority, đầu vào và dữ liệu được giữ nguyên

- Mức A cho M0–M5: `FINAL_APPROVAL.md`, lời user nguyên văn tại log gốc dòng 1047,
  2026-09-03T08:15:18.974Z. Workflow M3 được duyệt bằng lời `approve` tại log
  gốc dòng 76, 2026-09-27T18:39:13.839Z; phạm vi và giới hạn ở
  `FINAL_APPROVAL.md` và `M3_WORKFLOW.md`. Yêu cầu hiện tại đặt thứ tự reference,
  String, array trước List.
- Checkout `main`, HEAD `a2f60aeb7a076585248bc4ed4331cd469724590f`, ahead 1 và 288
  dirty/untracked entries lúc bắt đầu. Dirty tracked patch, status và docs delta
  ở [run mới](runs/m3-checkpoint-ref-20260928-01/). Các thay đổi có sẵn được giữ.
- Java 11.0.27, Maven 3.9.11; Z3 jar SHA-256
  `7cae02802e29e4a523433f629f27a19dd4fb1c9b2ec1255fc46100f623e3841d`,
  JNI `fecc8c48ee6e6ae1fde11b21fad7b50cacebd10ddb1e397d2d57d7dc9643e014`,
  libz3 `752e7241ea570da619daf1fd4e5974c2638f5e83a2c19977ac2aa622bcc139c2`.
  POM `370292c72d3f10f0a59492439cbdfc760944646eecda66451c80b2c6f5d72ccc`;
  oracle fixture `b2c4fe832f3477bcdfa858a1c16cdddac3063e9ed15fbdbb0c7bb81a2deb21f5`;
  approval sidecar `60fe4839e8e6dbca9ec812138d392cc85414310bf71a852f2f86c9b168b27d62`.
  Mỗi command capture có declared input hashes, stdout/stderr, exit và thời gian.
- Tám protected snapshots trước run và verify cuối đều `UNCHANGED`:
  `corpus/`, `spike-results/`, `CORPUS_MANIFEST.md`, legacy CFG source,
  các saved M2 runs được workflow liệt kê và reference cache v3. Cache verify
  15/15 nguồn đạt byte integrity; đó không phải semantic verdict.

## Kết quả đúng phạm vi đã chạy

- `ValueGraphCodecTest`: 3/3 trên build copy mới. Runtime/source/JSON round-trip
  giữ alias và distinct cùng content cho String và `int[]`; null khác empty;
  `$outcome` là derived String node có content riêng. Source emitter được
  `javac --release 11 -proc:none` compile và Java chạy, rồi JSON được decode.
  Negative controls bác dangling ID, wrong type, unreachable node, malformed
  JSON và giá trị vượt bound. Đây là graph/codec fixture, chưa là object heap
  hay array-write proof. Raw: `reference-codec-test/`, build và surefire report
  cùng prefix trong run mới.
- `ReferenceSliceTest#stringInputPoolKeepsAliasDistinctContentAndNullSeparate`:
  1/1. Input pool giữ hai String cùng content với hai ID, alias một ID,
  null bằng reference variant khác empty; graph JSON round-trip và model ID
  ngoài pool bị từ chối. Raw: `reference-pool-focused/`.
- Hai focused original-source replays String/array hiện hành: 2/2, gồm UTF-16,
  String bounds/null/substring/equals và 1D array length/read/null/index/order
  từ fixture `M3References.java`. Raw: `reference-string-array-replay/`.
  Test này không chạy symbolic solver hoặc instrumented branch trace.
- Standalone Z3 4.16.0 `Seq<BV16>` probe Java 11: empty, ASCII, NUL, quote,
  backslash, BMP, unpaired surrogate, surrogate pair, length 16, `nth`,
  `extract`, typed model decode đều SAT và khớp Java UTF-16 units. Unconstrained
  symbolic sequence với hai `nth` constraints được model-decode thành
  `[0xd800, 0]`; signed BV32 → Int giữ `-1` và `MAX_VALUE`, negative/large
  index guards UNSAT. Query/model/elapsed và receipts ở `string-probe-run-v5/`.
  Hai run lỗi trước đó được giữ: thiếu native loading đúng cách, và pinned
  Java API `mkEmptySeq(BV16)` ném sort mismatch; workaround probe truyền
  `SeqSort<BV16>` với cast. Chưa chọn backend sản phẩm chỉ từ probe này.
- Domain lexical boundary scan không thấy direct JDT/Z3 references; scan không
  chứng minh correctness hoặc transitive isolation. `git diff --check` đạt.

## Stage verdicts và việc còn thiếu

Các lệnh focused trên có process `PASS`. String probe có solver `PASS` và typed
model decode `PASS` **chỉ cho probe**; graph codec có materialization/source
replay `PASS` **chỉ cho graph fixture**. Original Java replay selected methods
`PASS`. Product stage report của từng String/array path, solver constraints/model
cho bốn methods và array write, instrumented trace và coverage witness chưa được
emit trong run này: `NOT_RUN`/`MISSING`, không nâng thành semantic pass.

Chưa tách identity pool khỏi typed content terms, chưa có `StringTerm` backend
trong product, chưa có 1D array allocation/write/`Select`–`Store`/fork proof,
chưa kiểm đủ four-method solver/model/replay/stage slices và chưa chạy full M2
primitive + M3 String/array checkpoint profile từ một tested build. Saved
`m3-20260928/reference-focused` có List-focused failure và solver replay error;
đó là saved result, không phải failure mới hoặc List verdict của run này.
Không sửa List, boxed `Integer` hay oracle List.

Checkpoint hiện `PARTIAL`. Chỉ lập báo cáo phần reference/codec có thể dùng
chung với List sau khi String và array 1D có đủ evidence cùng tầng để so sánh.
