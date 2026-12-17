# Kế hoạch khảo sát, điều chỉnh và chạy experienceData

Revision: `experience-data-plan-v1`, ngày 03/10/2026. Repository:
`/Users/hahoangloc/Working/ConcolicTool`.

Đích là đánh giá **engine `finaltool/`** trên source trong
`original-tool/experienceData` (gọi là **data**). Legacy chỉ là nơi lưu data
và nguồn tham khảo implementation; không dùng kết quả legacy làm oracle.
Lượt lập kế hoạch này chỉ đọc/quét tĩnh và tạo tài liệu. Chưa chạy Java của
data, chưa sửa engine, chưa chứng minh method nào trong data chạy thành công.
Prompt thực thi được lưu riêng, không nằm trong kế hoạch này.

## 1. Kết quả cần giao khi thực thi

Một báo cáo Markdown duy nhất: `acceptance/EXPERIENCE_DATA_RUN_REPORT_<session>.md`,
viết tiếng Việt, gồm khảo sát, quyết định sửa/bỏ qua, thay đổi đã thực hiện,
lỗi của lượt chạy cuối và bảng `% BRANCH` / `% MCDC` của các mode không lỗi.
Raw source, receipts, logs, JSON, CFG, queries, models, drivers, traces và
checker outputs vẫn lưu riêng và được liên kết từ báo cáo. “Một file Markdown”
nghĩa là một báo cáo cho người đọc, không phải xóa bằng chứng kỹ thuật.

Không đưa thời gian chạy, số paths, số tests/queries, solver throughput hoặc
chỉ số khác vào các dòng kết quả thành công. Metadata, hashes, kiểm định engine
và nguyên nhân lỗi có phần riêng, đủ truy nguyên nhưng không biến thành bảng
benchmark thêm chỉ số. Không tạo một báo cáo Markdown phụ cho từng dataset.

## 2. Snapshot khảo sát ban đầu

[Inventory và SHA-256 của từng file](plans/experience-data-20261003-01/static-audit.json)
ghi nhận 163 files, trong đó 141 Java files:

| Nhóm | Java files |
|---|---:|
| Array.GeeksForGeeks | 5 |
| Array.LeetCode | 7 |
| Array.TheAlgorithms | 35 |
| String.GeeksForGeeks | 12 |
| String.LeetCode | 40 |
| String.TheAlgorithms | 42 |

Không tìm thấy `pom.xml`, `AGENTS.md` hoặc token Mockito trong Java source của
data. Các file `.idea`, `.DS_Store`, README được bảo toàn nhưng không là target.
141 files **không phải** 141 methods; số methods và selectors chính xác phải
được lấy từ AST/bindings ở pha khảo sát khi thực thi.

Quét lexical đã đọc toàn bộ Java files, che comments/string/char literals.
Các số dưới đây là candidates theo text, chưa phân giải owner/overload:

- Math: `min` 18 occurrences, `max` 26, `abs` 2; `sqrt` 4, `pow` 1,
  `random` 1 vượt profile integral hiện tại.
- Integer: `compare` 2, `valueOf` 1, `toString` 1. `prob_0091` gọi
  `Integer.valueOf(String)`, không thuộc `valueOf(int)` đã triển khai.
- Character có classification/case conversion, ví dụ `isLetterOrDigit`,
  `isDigit`, `toLowerCase`; đây không phải API wrapper Character đã hỗ trợ.
- Dot-call candidates xuất hiện trong 79 files với tên `length`, 73 `charAt`,
  14 `substring`, 16 `isEmpty`, 15 `toCharArray`. Các tên này có thể thuộc
  receiver khác String; không dùng thống kê text làm kết luận support.

Các trường hợp nên dùng làm mốc khảo sát:

| Source / method | Điều cần xác minh |
|---|---|
| `String.LeetCode/java/prob_0521.java#findLUSlength` | String.equals/length, Math.max(int,int), instance không fields; candidate thuận lợi |
| `Array.TheAlgorithms/java/MinSumKSizeSubarray.java#minSumKSizeSubarray` | int[] read, loops, Math.min(int,int); giữ loop/length bounds |
| `String.LeetCode/java/prob_0008.java#myAtoi` | Tự xử lý ký tự và `Integer.MIN_VALUE/MAX_VALUE`; method tên myAtoi không tự đồng nghĩa với gọi parseInt |
| `String.LeetCode/java/prob_0161.java` | `substring(int)` khác `substring(int,int)` |
| `String.LeetCode/java/prob_0091.java` | `Integer.valueOf(String)`; dự kiến bỏ qua |
| `String.TheAlgorithms/.../CheckVowels.java#hasVowels` | static final Set field, isEmpty, lower-case, toCharArray, enhanced-for, contains |
| `String.TheAlgorithms/.../HorspoolSearch.java` | mutable static fields, helper calls, HashMap, Character case conversion |
| `Array.TheAlgorithms/java/Correlation.java` | double và Math.sqrt; dự kiến bỏ qua |

Các ví dụ chưa có binding/compile/replay verdict; không ghi chúng là PASS.
Source/profile/approval docs đã đối chiếu với closure gần nhất; các hashes
có trong inventory. Báo cáo closure là snapshot để kiểm tra, không thay thế
source hiện tại hoặc full gate khi có sửa code.

[Kiểm tra tài liệu kế hoạch](plans/experience-data-20261003-01/plan-validation.json)
xác nhận 255 files source/data/tài liệu được fingerprint trong lượt này không
đổi; 80 files `finaltool/src` khớp source inventory của eligible build
`final-full-v3`, saved full-test receipt không timeout/interruption và exit 0.
Đây là kiểm tra bytes/receipt đã lưu, không phải một lượt test hoặc data run mới.

## 3. Năng lực hiện tại và giới hạn

Đối chiếu `LibraryRegistry`, `PrimitiveLowerer`, `JdtFrontend`, codecs và
[closure wrapper/Math](INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md):

| Năng lực | Độ trưởng thành đã biết | Điều cần kiểm tra trên data |
|---|---|---|
| Primitive integral / boolean / char, CFG, assignments, loops | Đã có full scoped regression và Java replay | Mỗi declaration/expression/loop có thuộc profile không |
| String | Đã kiểm định 4 signatures | length(), charAt(int), substring(int,int), equals(Object); null, UTF-16, identity guards |
| Integer / Boolean / Character | Typed heap, 3 codecs, scoped boxing/unboxing và exact API đã kiểm định | Overload, conversion context, null NPE, cache/identity exclusions |
| Math integral | 12 overloads đã kiểm định | abs/min/max/addExact/subtractExact/multiplyExact, chỉ int/long |
| Arrays | 1D byte/short/char/int/long, typed graph/replay đã kiểm định | Không gồm boolean[], String[], object[], nhiều chiều |
| List<Integer> | size/get, value/null và sửa dependency unboxing đã kiểm định | Không mở rộng mutation hoặc element identity/cross-root aliases |
| Instance entry method | Có lát cắt không fields/calls và constructor không tham số truy cập được | Không suy ra hỗ trợ mọi receiver/constructor body/class initializer |
| Project-local helper calls / object fields / Mockito | Kiến trúc/policy có hướng thiết kế; chưa có pipeline tương ứng được kiểm định trong finaltool | Phân loại riêng, mặc định gap khó |
| UI/web frontend | Eligibility còn hẹp hơn CLI | Dùng CLI; không lấy nút Run của UI làm năng lực engine |

Whitelist wrappers hiện tại: Integer `valueOf(int), intValue(), byteValue(),
shortValue(), longValue(), equals(Object), compare(int,int)`; Boolean
`valueOf(boolean), booleanValue(), equals(Object), compare(boolean,boolean)`;
Character `valueOf(char), charValue(), equals(Object), compare(char,char)`.
Matrix thực thi phải ghi cả JVM descriptor, invocation kind và receiver type,
không chỉ liệt kê tên API. General Object declarations/fields, wrapper
constructors, parseInt/valueOf(String), formatting, reflection, float/double,
Unicode classification/case conversion và collections rộng là các gap bỏ qua
mặc định của lượt này.

`finaltool/pom.xml` hiện không khai báo Mockito và `finaltool/src` không có
Mockito pipeline. Legacy cfg khai báo `mockito-inline:4.11.0` và có code sinh
`MockedStatic`; đây là bằng chứng implementation legacy tồn tại, **chưa phải**
bằng chứng mock hoạt động đúng hoặc có thể chuyển trực tiếp sang finaltool.

## 4. Quyền và ranh giới của lượt thực thi

Đọc `FINAL_APPROVAL.md` trước mọi hành động; dùng hai skill JCAT và references
bắt buộc. Lượt mới cần prompt thực thi của người dùng, không tự coi file kế hoạch
là approval. Không thêm user quote/timestamp/identity giả vào ledger hoặc manifests.

Prompt riêng giới hạn quyền vào các bản sao local benchmark files của data và
các sửa engine/harness nhỏ cần cho lượt đó. Không chạy upstream project thật,
services, network/filesystem dependencies ngoài policy; không mở M6–M7,
nghiệm thu milestone, handoff M4, merge/deploy/cutover. Nếu phát hiện case thực sự
đòi chạy project thật, chỉ defer case đó theo D17 và tiếp tục phần độc lập.

Bounds cố định: String <=16 UTF-16 units; arrays/containers <=8; loop=3,
depth=3, paths=100, query=5000ms, job=60000ms, seed=0. Không thêm ASCII-only
restriction, bỏ null hoặc giới hạn input theo đề bài để làm đẹp coverage.
Tiền điều kiện đã được source/oracle chứng minh phải công bố riêng.

## 5. Pha A — preflight và một lượt khảo sát đầy đủ

1. Tạo session output mới dưới `acceptance/runs/experience-data-<id>/` với
   exclusive creation. Ghi HEAD, dirty patch, tracked/untracked inventory;
   phân biệt thay đổi có sẵn và thay đổi do session tạo.
2. Một bộ protected before snapshots cho data nguyên bản, corpus, spike-results,
   CORPUS_MANIFEST, reference cache, legacy source/driver/trace và saved evidence.
   Output nằm ngoài protected roots. Sau cùng verify cùng bộ before snapshots.
   Không chạy legacy runner để đọc kết quả cũ hoặc tái dựng artifact thiếu.
3. Đọc approval, AGENTS, index/profile/toolchain/references, acceptance,
   architecture phần calls/heap/mock/driver, M2/M3 workflows và closure gần nhất.
   Mỗi revision đọc một lần; tiếp tục bằng hashes/deltas. Pin JDK11/JDT/Z3/JNI,
   Maven/dependency bytes. Chưa tải/nâng dependency hoặc chạy reference-cache code.
4. Copy data bytes nguyên vẹn sang workspace khảo sát. Tách 6 source roots,
   package/default package, tên class trùng và helper dependencies. Không gom
   mọi file vào một classpath rồi coi lỗi duplicate class là lỗi từng thuật toán.
5. Dùng JDT batch parse/binding trên bản sao, không thực thi target code. Lấy
   tất cả method declarations, kể cả private/helper/constructor/abstract/native;
   constructor/main/không body vẫn có disposition rõ, không biến mất khỏi inventory.
6. Với từng method, ghi source path/hash/span, binding ID, owner/name/descriptor,
   static/instance/access, params/return, fields read/write, constructor/initializer
   prerequisites, conversions, calls + exact resolved signatures, unsupported
   AST/type và dependency closure. Binding thiếu được ghi UNRESOLVED, không đoán.
   Kiểm tra cả reachable constructor/class initializer: case đòi I/O, network,
   process, randomness hoặc side effects ngoài policy phải defer trước replay,
   dù entry method có vẻ thuần hoặc không trực tiếp dùng fields.
7. Tạo `capability-matrix.json` versioned: declaration × conversion context ×
   API descriptor × receiver/qualification form × graph/codec/replay readiness.
   Áp dụng dispatch thật, không nhận custom same-name hoặc overload sai.
8. Mỗi method có quyết định sơ bộ `RUN_CANDIDATE`, `ADAPT_SMALL`, `SKIP_HARD`,
   `INPUT_ERROR` hoặc `UNRESOLVED`. Thêm lý do và gap cụ thể. Với lỗi cùng source
   root, chỉ quy lỗi cho dependency closure thực sự bị ảnh hưởng.

Không chạy toàn bộ data để “thử rồi xem” trong pha A. Đây là scan để chọn sửa,
khác lượt đánh giá cuối. Có thể dùng focused synthetic fixtures để kiểm tra gap.

## 6. Matrix mock và fields bắt buộc

Không hỏi chung “Mockito có hoạt động không”. Khảo sát từng dòng dưới đây;
không có case tương ứng trong data thì ghi `NOT_PRESENT`, không tạo kết quả giả.

| Dạng | Contract phải xác định | Cách kiểm tra / quyết định mặc định |
|---|---|---|
| Parameter / local input | Typed graph, null, alias, immutable pre-input | Materialization, không phải Mockito |
| Compile-time primitive constant field | Resolved binding, constant value/type, qualification evaluation | Candidate sửa nhỏ; không suy ra hỗ trợ mutable global |
| Mutable static field | FieldId, initial state, writes/post-state, reset/isolation | Field-state capability gap; Mockito không tự mock variable |
| Instance field | ObjectId + FieldId, aliases, constructor/init, writes | Heap-state capability gap; không biến field thành fake parameter |
| Instance call | Exact owner/descriptor, receiver identity, args/order, typed result/exception | Cần explicit mock rule + domain/driver contract; mặc định defer nếu phải xây pipeline mới |
| Static call | Owner/descriptor, call site/occurrence, qualification evaluation, scoped lifetime | Kiểm tra strategy riêng; `MockedStatic` legacy không chứng minh support |
| Nested/repeated calls | Left-to-right, count/sequence, short-circuit, argument side effects | Phải có trace và negative controls; không dùng any() che matcher sai |
| Object/wrapper/array result | Runtime type/payload/null/alias và codecs | Chỉ nhận kiểu/graph trong profile; không return default khi materialization lỗi |
| Constructor/final/reflection/dynamic call | Strategy ngoài profile hoặc thiếu contract | Bỏ qua, không port tự động |

Policy: library model → project-local inline thuộc capability set → explicit
mock rule → UNSUPPORTED. Không mock String/Math API thiếu để che gap semantics;
không mock algorithm helper chứa logic quyết định kết quả rồi báo coverage như
đã kiểm tra helper đó. Nếu dùng mock boundary được phép, báo coverage chỉ của
entry method với mock policy đã pin, phân biệt rõ với replay không mock.

Chỉ thử runtime Mockito bằng synthetic fixtures riêng khi thực sự chọn một
lát cắt mock nhỏ và đã có rule/oracle rõ. Pin **4.11.0** cùng Byte Buddy/agent,
Objenesis và runtime identities nếu sử dụng dependency đã có; không tự nâng
version/tải tool mới. Kiểm tra JDK11 attachment/inline runtime, driver compile,
static scope close/reset, receiver distinction, null matchers và throwing result.
Fail probe là dependency/runtime gap, không sửa expectation. Nếu thiếu pipeline
finaltool hiện tại, ghi `DESIGN_ONLY/DEFERRED` và bỏ các case phụ thuộc đó;
không bắt buộc hoàn thiện M4/M5 để chạy data.

## 7. Pha B — chốt sửa nhỏ và thực hiện trước lượt cuối

Chọn theo số methods được mở khóa **sau khi xét toàn bộ dependency closure**,
độ nhỏ của thay đổi và khả năng chứng minh Java11. Không chọn chỉ vì một API
có nhiều token trong data.

| Nhóm sửa | Quyết định mặc định | Điều kiện đủ |
|---|---|---|
| Harness/source roots/selector/access mapping, receipt/report extractor | Ưu tiên | Không đổi thuật toán hoặc giấu compile errors |
| Regression trong capability đã có: conversion/dispatch/codec/replay/CFG | Sửa trước lượt cuối | Runtime red đúng nguyên nhân, oracle độc lập, negatives + neighbors |
| Primitive compile-time constants như Integer.MIN_VALUE/MAX_VALUE | Candidate nhỏ | Binding constant thật; không chạy class init hoặc bỏ side effects của expression qualification |
| String.isEmpty() và substring(int) | Hai API mở rộng nhỏ được đề xuất cho prompt mới | Exact signatures, reuse shared infrastructure, Java11 null/bounds/UTF-16/identity semantics; matrix + full relevant gate |
| Một source/package adapter cho compile/replay | Candidate nhỏ | Giữ nguyên target body; AST/binding rewrite nếu cần, có original/instrumented replay |
| Fields, arbitrary helpers, Mockito pipeline mới, rộng collections | Defer mặc định | Không biến lượt data thành dự án kiến trúc M4/M5 |
| FP, Unicode classification/case, parse/format, StringBuilder, regex, multidimensional/reference arrays, recursive expansion | SKIP_HARD | Lý do + affected methods, không giả kết quả |

Hai String APIs và constant fields trên **chưa được triển khai/duyệt bằng kế hoạch
này**. Prompt mới có quyền rõ cho lát cắt đó; chỉ mở khi khảo sát chứng minh cần.
Nếu không mở khóa method nào vì blocker khác, bỏ qua thay vì mở API vô ích.

Mỗi sửa semantic có invariant, Java11 JLS/API/source authority và candidate
oracle review theo quyền hiện có. Dùng một change session: capture draft code,
tests/checkers/profile trước first red; runtime red → fix → green → relevant
neighbors; raw failed phase bất biến. Domain vẫn không phụ thuộc JDT/Z3.
Không sửa data body, oracle hoặc bounds để làm xanh.

Phần khó có thể bỏ qua nếu cần một type/heap/call strategy mới, dependency
không có trong môi trường pin, thiếu oracle/identity proof, hoặc một sửa nhỏ
phát hiện phải mở kiến trúc lớn. Không chạy vòng sửa vô hạn để đạt toàn bộ data.
Mỗi skip phải ghi affected selectors và lý do kỹ thuật, không dùng “khó” chung chung.

## 8. Pha C — gate và đóng băng build

Nếu sửa product semantics: full unfiltered JUnit, domain compile/boundary;
full M2 primitive + applicable supplements; complete reference/String/array
checkpoint và wrapper/Math profile, cộng focused profile của API mới đã review.
Dùng exact final eligible tested build, offline Maven, Java11 `-proc:none`,
pin JNI/classpath. Repeats/CFG/stage/producer/evaluation validators và corruption
controls áp dụng cho gate engine; không gọi chúng là M6 five-run determinism.
Selected tests chỉ là feedback. Không skip/suppress test hoặc sửa raw PARTIAL.

Nếu chỉ sửa docs/report/harness không ảnh hưởng semantics, xác minh identities
và controls tương ứng để tái sử dụng build/gate cũ; không tự chạy lại mọi Java
case chỉ vì đổi cách trình bày. Nếu hash/source/contract khác, gate liên quan hết
hiệu lực. Gate blocked: giữ full failure, tiếp tục phần độc lập có build đủ điều
kiện; không dùng failed build rồi quảng bá kết quả là validated coverage.

Trước data evaluation, đóng băng `execution-manifest.json`: immutable source
copies, exact selectors, classpaths, mock rules nếu có, dispositions, bounds,
engine/config/toolchain/profile/oracle/checker hashes và denominator policy.
Một method entry × hai modes BRANCH/MCDC; mỗi mode tối đa một attempt cuối.
Không có helper đó trong denominator của entry nếu không inline đúng semantics.

Template CLI đã có (điền paths/selector từ manifest, không đoán descriptor):

```sh
java -cp "<eligible-build-classes>:<pinned-classpath>" jcat.cli.PrimitiveCheck \
  "<copied-project-root>" "<copied-source-root>" \
  '<owner>#<method><descriptor>' "<exclusive-new-output>" \
  "<pinned-native-directory>" BRANCH
```

Mode thứ hai là `MCDC`, output khác. Wrapper harness dùng structured argument
lists, receipts và capture đúng draft; không ghép shell text từ source/selector.
Không dùng `run_m2.py` mặc định làm runner data: nó chạy profile corpus của nó;
`--build-only` là gate build riêng, output direct child mới dưới acceptance/runs.

## 9. Pha D — một lượt evaluation, ghi lỗi và không sửa

Từ thời điểm freeze, **không sửa engine/data/mock rules/oracle để đáp ứng lỗi
data, không retry methods lỗi, không chạy vòng evaluation thứ hai**. Pha B/C
có red/green và repeats riêng; không trộn các lần đó vào kết quả data cuối.

1. Đi hết frozen manifest theo thứ tự ổn định. Tất cả Java files và declarations
   có disposition; skip đã quyết định không bị loại khỏi báo cáo inventory.
2. Với RUN, thực hiện một BRANCH job và một MCDC job, workspace/output/JVM riêng,
   serial mặc định. Một mode lỗi vẫn thử mode còn lại nếu môi trường còn dùng
   được. Bound/timeout giữ receipt, không âm thầm tăng limit hoặc chạy lại.
3. Runtime/source/JSON preserve type/null/alias. Retain immutable pre-input
   riêng expected post-state. Mỗi replay invokes Java một lần, thu actual typed
   outcome/caller post-state/alias classes độc lập. Không so numeric ID labels
   giữa các graphs hoặc khởi tạo actual từ expected post-state.
4. Original và instrumented replay trên cùng inputs/state/mock plan; đối chiếu
   source-ID branch traces, typed outcomes và state. Crash/compile mismatch,
   bad model/materialization hoặc corrupted producer là lỗi, không default value.
5. Chạy read-only validators trên outputs mới. Nếu checker phát hiện lỗi hoặc
   tự lỗi, giữ nguyên artifact và ghi `EVIDENCE_ERROR`; không sửa rồi thay lượt
   cuối. Lỗi infrastructure toàn cục có thể dừng các jobs tiếp theo, ghi
   `NOT_RUN_INFRASTRUCTURE` cho từng entry còn lại; không fabricate phần thiếu.
6. Ledger tách SAT/UNSAT/UNKNOWN/ERROR và process/solver/materialization/driver/
   oracle verdicts. UNKNOWN hoặc query error không thành UNSAT hoặc coverage 0.
   Raw oracle PARTIAL vẫn là PARTIAL; coverage chỉ là observed witnesses trong
   bounded profile, không chứng nhận thuật toán đúng với mọi input.

Exception Java đúng và được replay xác nhận là target outcome, không tự coi là
lỗi tool. Coverage thiếu hoặc bound hit có thể là `BOUNDED_PARTIAL`, không
đồng nghĩa engine lỗi. Wrong exception hoặc replay mismatch là lỗi.

## 10. Quy tắc tính hai phần trăm

BRANCH lấy từ **BRANCH job**: `100 × witnessedEdgeGoals / totalEdgeGoals`,
theo source-mapped CFG TRUE/FALSE/CASE/DEFAULT goals của policy hiện tại.
Không lấy percentage edge trong MCDC graph thay cho BRANCH.

MCDC lấy từ **MCDC job**: `100 × số condition goals có valid witness pair /
(số condition goals có witness + số NOT_WITNESSED condition goals)` trong
`mcdc-witnesses.txt`, join đúng decision/condition/source IDs. Policy là
`MASKING_SHORT_CIRCUIT`; không coi edge coverage là MCDC. Short-circuit
`NOT_EVALUATED` không được đổi thành false; cặp phải thỏa checker hiện tại.

Giữ denominator của frozen CFG/profile, kể cả goals bị bounds hoặc chưa có
witness. Không xóa hard/unreachable goals để tăng %. Zero denominator → `N/A`,
không 100%; missing/corrupt artifact → `ERROR`, không 0% hoặc N/A. Round 2
decimal places khi hiển thị, raw numerator/denominator/goal IDs giữ trong evidence.

Chỉ hiển thị % cho mode có process/materialization/driver/trace/coverage evidence
hợp lệ và không solver ERROR/UNKNOWN ảnh hưởng exploration. Bound hit mà
receipts/goals/witnesses còn hợp lệ có % observed và nhãn BOUNDED_PARTIAL.
Nếu không đủ evidence để tính, đưa mode vào bảng lỗi/inconclusive. Không biến
exitCode=0 hoặc oracle PARTIAL thành semantic PASS.

Không tính trung bình % giữa methods. Mặc định không thêm overall coverage;
nếu cần group summary sau này phải dùng weighted goal sums và công bố excluded
methods, không đánh đồng skipped với 0% của toàn dataset.

## 11. Báo cáo duy nhất và điều kiện kết thúc

Bố cục báo cáo cuối:

1. Scope/source/build/config hashes, bounds, phase freeze và giới hạn Java/mock.
2. Khảo sát toàn bộ data: capability/API/conversion/mock matrix, file/method
   inventory và maturity `VALIDATED_SCOPED / VERIFIED_ON_DATA / DESIGN_ONLY /
   UNSUPPORTED / UNVERIFIED`, kèm evidence cụ thể.
3. Sửa trước evaluation: invariant, changed files, raw red/green/gate links;
   phần bỏ qua: selectors và lý do. Không thêm một closure Markdown khác.
4. Kết quả mode không lỗi: bảng `Nhóm | File + owner#method(descriptor) |
   BRANCH % | MCDC % | Nhãn phạm vi`. Nhãn chỉ NONE/BOUNDED_PARTIAL/NO_GOALS/
   MOCKED_BOUNDARY cần thiết; không thêm thông số performance/test/solver.
   Mode lỗi để `—`; mode còn lại được hiển thị nếu hợp lệ, chi tiết lỗi ở mục 5.
5. Lỗi/inconclusive: file/selector/mode/stage, mã lỗi, message ngắn, nguyên nhân
   xác nhận hoặc nghi vấn, raw receipt/log/query/model/graph/trace links.
   Không đưa patch “đã sửa sau lượt cuối”.
6. SKIP_HARD / INPUT_ERROR / UNRESOLVED / NOT_RUN: không bỏ methods im lặng.
7. Before/after preservation, exact artifact/checker identities, missing evidence
   và các dependency còn mở. Các status source giữ nguyên.

Kết thúc khi mọi frozen entry có kết quả hoặc disposition rõ, report links tồn
tại, mỗi con số % truy được đến valid goals/witnesses, before snapshots không
bị thay thế và protected data/evidence không đổi. Nếu có preservation mismatch,
ghi violation và đường dẫn thật; không repair evidence cho khớp snapshot.

Update `VALIDATION_INDEX.md` / handoff bằng một link đến báo cáo duy nhất và
trạng thái data run; không tự ghi M3 complete hoặc milestone acceptance.
Trong thực thi, báo tiến độ tiếng Việt theo capability đã khảo sát/đã sửa/đã
kiểm định/bị bỏ qua, không chỉ nói PASS/PARTIAL.
