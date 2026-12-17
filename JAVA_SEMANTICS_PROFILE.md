# Java semantics profile — đầu vào cho plan

Target: Java SE 11; quyết định phạm vi là D01–D17 trong [FINAL_APPROVAL.md](FINAL_APPROVAL.md). Đây là bản đồ tham chiếu, không chứng nhận implementation và không thay oracle review. Nguồn cố định trong [manifest](references/cache/2026-09-03-v3/manifest.json).

## Chuẩn và các nhóm fixture cần lập ở M0

- Integral/char: [JLS §4.2](references/cache/2026-09-03-v3/jls-4.html), [§5.1, §5.6](references/cache/2026-09-03-v3/jls-5.html), [§15.17–15.22, §15.26](references/cache/2026-09-03-v3/jls-15.html). Fixture min/max/zero, wrapping overflow, promotion/narrowing, signed/unsigned shifts và masked distance, division/remainder số âm, MIN/-1, chia zero. Không dùng Z3 Int vô hạn như Java int nếu chưa encoding width.
- Evaluation order/CFG: [JLS §15.7, §15.23–15.26](references/cache/2026-09-03-v3/jls-15.html), [§14.12–14.17](references/cache/2026-09-03-v3/jls-14.html). Fixture side effects, short-circuit, ternary, assignment location, break/continue/return, array và Iterable enhanced-for riêng.
- Local declarations/definite assignment: [JLS §14.4](references/cache/2026-09-03-v3/jls-14.html), [Java 11 §16](https://docs.oracle.com/javase/specs/jls/se11/html/jls-16.html). Blank local không có implicit zero; assignment có thể thực hiện sau declaration khi compiler chứng minh definite assignment trước read. Probes giữ facts khi true/false và statement-expression grammar. [M2 evidence](acceptance/M2_CLOSURE_RESULTS_20260927.md) kiểm tra scoped implementation; không refresh reference cache hoặc thay Java 11 oracle.
- Binding/identity: [JLS chương 6](references/cache/2026-09-03-v3/jls-6.html), §15.12 invocation. Fixture shadowing, overload, owner hierarchy, hai receivers cùng type, custom `size/get`; JDT snapshot không thay resolved signature contract.

Hợp đồng reference M3: [M3_REFERENCE_PLAN_20260928.md](acceptance/M3_REFERENCE_PLAN_20260928.md). Local binding trỏ tới Null hoặc typed object ID; StringTerm/ArrayTerm là content, không là identity. Fixture cần tách alias với equal content, input với derived objects, null với empty, array write qua alias và wrong-type/dangling model. String literal/intern và derived identity cần policy Java 11 được chứng minh trước khi claim reference equality; D10/v1 gốc giới hạn mảng ở một chiều.
- Heap/arrays/null: [JLS §4.3](references/cache/2026-09-03-v3/jls-4.html), [chương 10](references/cache/2026-09-03-v3/jls-10.html), §15.10, §15.21.3. Fixture alias vs distinct object, fork writes, 1D integral arrays length/index bounds, null receiver; phân biệt reference equality và value equality.

Kế hoạch Array: [M3 Array plan](acceptance/M3_ARRAY_PLAN_20260928.md) và [báo cáo có evidence](ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md). Trong scope M3, mỗi mảng integral 1D có identity/length/content riêng; symbolic `select/store` phải đi cùng Java order, null/bounds/negative-size paths và typed replay. Mảng nhiều chiều cần outer element là reference/null tới array object con, cho phép jagged length và row alias; xem phần mở rộng mảng `int` bên dưới. JLS §15.10.2/§15.10.4 là nguồn semantics; legacy array handlers chỉ là tư liệu thiết kế.
- String: [API Java 11](references/cache/2026-09-03-v3/String.html), [JLS §3.10](references/cache/2026-09-03-v3/jls-3.html). Pin từng owner/name/descriptor trước khi implement bốn models trong plan; không coi mọi overload/method legacy là đã hỗ trợ. Fixture empty, escaping, UTF-16 surrogate/code units, substring boundaries và charAt invalid index. String length/index đo UTF-16 code units, không tự đổi sang Unicode code points.

Kế hoạch biểu diễn String: [M3 String sequence plan](acceptance/M3_STRING_SEQUENCE_PLAN_20260928.md). Generic Z3 `Seq<BV16>` là candidate để giữ một phần tử cho mỗi UTF-16 code unit; Z3 StringSort Unicode không mặc nhiên tương đương Java String. Probe phải đối chiếu Java 11 với Z3 pin cho surrogate đơn/cặp, NUL, empty, `length/charAt/substring`, giải mã model, signed index và exceptional paths. Đây là yêu cầu chứng minh encoding, không phải kết luận implementation đã đạt.
- List<Integer>/boxing: [List API](references/cache/2026-09-03-v3/List.html), [Integer API](references/cache/2026-09-03-v3/Integer.html), JLS §5.1.7–5.1.8. Profile size/get, hai Lists độc lập và alias, bounds, empty/nonempty, null/unboxing; không dispatch theo tên đơn thuần. List mutable operations không tự được thêm vào scope.

Wrapper plan M3: [M3_WRAPPER_PLAN_20260928.md](acceptance/M3_WRAPPER_PLAN_20260928.md). `Integer` là object có reference/null riêng và signed int32 payload; unbox null ném NPE, boxed `==` và cache cần policy khác với value equality. M3 chứng minh List<Integer> get/size và unboxing trong profile, không coi mọi method `Integer` đã hỗ trợ. `Boolean` payload Bool và `Double` payload FP64/raw bits là định hướng sau review; float/double solving bị loại bởi D01/v1. [JLS Java 11 boxing/unboxing](references/cache/2026-09-03-v3/jls-5.html#jls-5.1.7) và API từng wrapper quyết định semantics, không dùng một Z3 `SimpleType` chung.
- Exceptions: [JLS chương 11](references/cache/2026-09-03-v3/jls-11.html). Target exception hợp lệ phải có expected outcome và replay; lỗi nội bộ materializer/solver không được đổi thành null hoặc target exception. Full try/catch/finally/resources ngoài v1.

## Câu lệnh `throw` — 01/12/2026

`finaltool` hỗ trợ `throw null` và `throw new` với các lớp exception JDK
nằm trong [danh sách hỗ trợ](finaltool/src/main/java/jcat/domain/TargetExceptions.java),
qua constructor không đối số hoặc nhận một `String`. Biểu thức đối số được
tính trước khi ném. Nếu việc tính đối số phát sinh exception thì CFG kết thúc
với exception đó. Java replay đối chiếu chính xác lớp exception và trạng
thái tham số trên source gốc. Chi tiết và kết quả kiểm thử nằm trong
[báo cáo thay đổi](acceptance/runs/explicit-throw-20261201-rjKNmL/RESULTS.md).

## Mảng int nhiều chiều — 01/12/2026

Phần mở rộng D10 theo [chỉ thị triển khai](FINAL_APPROVAL.md#chỉ-thị-triển-khai-mảng-int-nhiều-chiều--01122026).
Phạm vi hỗ trợ gồm giá trị đầu vào, biến cục bộ và kết quả với phần tử cơ sở `int`.
Các phép cấp phát có thể để trống các chiều cuối. Hỗ trợ initializer lồng nhau,
`length`, đọc/ghi phần tử, thay tham chiếu mảng con và so identity trong các kiểu
được hỗ trợ. Mỗi mảng có identity và độ dài riêng. Cạnh tới mảng con giữ hàng
`null`, độ dài lệch nhau và alias qua solver, graph typed, driver và báo cáo.
Phạm vi ban đầu chỉ gồm `int`. Phần bổ sung `long` và `boolean` được ghi bên dưới.
`Object[]`, array covariance và chuyển kiểu qua `Object` nằm ngoài phạm vi.

Các biểu thức kích thước được đánh giá theo thứ tự nguồn trước khi kiểm tra số
âm. Truy cập mỗi cấp áp dụng điều kiện null và bounds của mảng tại cấp đó. Với
simple assignment, đánh giá RHS trước kiểm tra null/bounds của vị trí ghi cuối.
Oracle là replay source gốc với Java 11 và so sánh giá trị, lỗi đích và alias
trước/sau lời gọi. Nguồn [JLS 11 chương 10](references/cache/2026-09-03-v3/jls-10.html),
[§15.10 và §15.26](references/cache/2026-09-03-v3/jls-15.html).

Mỗi mảng đầu vào có độ dài tối đa 8. Mỗi tham số nhiều chiều bổ sung 8 identity
dùng chung cho mỗi kiểu mảng con trong pool của method. Mỗi lần `new` có nhiều
kích thước tường minh giới hạn 256 mảng được tạo. Chạm ngưỡng này được báo là
partial và ghi số lượng mảng yêu cầu. Exploration rẽ theo kích thước các chiều
quyết định số object để mỗi trace giữ đúng identity của các mảng đã cấp phát.

Kiểm thử tập trung trên Java 11.0.27 và Z3 4.16.0. Reproducer trên bản trước
bị từ chối khi lower kiểu `int[][]` và `int[][][]`. Bản triển khai đạt 21 JUnit
trong `MultidimensionalIntArrayTest,IntArraySliceTest,IntegralArrayInitializerTest,ValueGraphCodecTest,ReplayPostStateTest`
và 9 test Python trong `test_typed_display`. Smoke qua frontend cục bộ chạy
`MatrixSmoke.bump([[0]])` và hiển thị `[[1]]`. Process, solver, materialization
và driver ghi PASS. Replay Java xác nhận giá trị và identity trong fixture.
Nhãn oracle tổng hợp của CLI vẫn là `PARTIAL`. Corpus, spike-results và manifest
được đối chiếu SHA-256 trước/sau. Đây là kết quả theo phạm vi thay đổi.

### Mảng long và boolean — 01/12/2026

Cùng mô hình mảng nhiều chiều, thao tác và giới hạn như trên áp dụng cho
`long` và `boolean`, bao gồm `boolean[]`. Mảng lá `long` dùng BV64 và
giữ overflow theo Java. Mảng lá `boolean` dùng Z3 Bool với mặc định `false`
và hỗ trợ phép gán kết hợp `&=`, `|=`, `^=`. Các chiều ngoài vẫn lưu tham
chiếu có kiểu tới mảng con.

Kiểm thử tập trung đạt 11 JUnit và 10 test hiển thị. Các ca mới kiểm tra
overflow từ `Long.MAX_VALUE` đến `Long.MIN_VALUE`, chọn hàng bằng solver,
mặc định boolean, ghi qua alias và replay Java 11. Smoke qua frontend dùng
mảng `long[][]` trong phép tính và cập nhật `boolean[][]` từ `[[false]]`
thành `[[true]]`. Các stage process, solver, materialization và driver ghi
PASS. Nhãn oracle tổng hợp của CLI là `PARTIAL`.

### Enhanced for trên mảng — 01/12/2026

Enhanced `for` dùng chung CFG với basic `for`. Khi vào vòng, tool đánh giá
biểu thức mảng một lần và giữ tham chiếu. Mỗi lượt đọc phần tử hiện tại
vào biến vòng lặp theo binding và kiểu khai báo. Các hàng dùng chung tham
chiếu giữ nguyên alias. Mảng rỗng bỏ qua thân vòng, còn truy cập độ dài của
mảng `null` cho kết quả đích `NullPointerException`. `continue` đi qua bước
tăng chỉ số. `break` và `return` có thể kết thúc trước giới hạn. Kiểu mảng
được hỗ trợ gồm `byte`, `short`, `char`, `int`, `long`, `boolean` ở một
chiều và `int`, `long`, `boolean` ở nhiều chiều. Enhanced `for` trên
`Iterable` báo unsupported.

Giới hạn mặc định là ba lượt vào thân cho mỗi node vòng lặp trên cả đường
chạy. Vòng trong cộng dồn lượt qua các hàng mà vòng ngoài đưa vào. Khi
điều kiện còn đúng và chuẩn bị vào thân lần thứ tư, đường chạy được ghi
`PARTIAL/LOOP_BOUND`. Những đường chạy đã hoàn tất và qua replay vẫn có
kết quả. Replay source gốc kiểm tra giá trị, exception và trạng thái theo
ca kiểm thử. Trace Java instrumented kiểm tra các điều kiện viết trong
source. Điều kiện chỉ số ngầm có trong CFG và được đánh dấu riêng trong
bản đồ trace.
[JLS 11 §14.14.2](https://docs.oracle.com/javase/specs/jls/se11/html/jls-14.html#jls-14.14.2) ·
[Bằng chứng kiểm thử](acceptance/runs/array-foreach-20261201/CHANGE.md).

## Bounds là quyết định dự án, không phải Java semantics

D08: loop 3, call depth 3, paths 100, solver 5 giây/query, job 60 giây. D15: String tối đa 16 UTF-16 code units, containers length 0–8, seed 0. Chạm giới hạn báo partial và ghi goals chưa đạt; không suy ra infeasible. Float/double solving và các exclusions theo ledger, không mở rộng từ nội dung cache.

## Gate trước khi công nhận semantics

Map 17 corpus cases và fixtures mở rộng tới rule/descriptor/branch goals; assertions oracle độc lập trên source gốc, có revision và reviewer status. So replay concrete output/exception với candidate, không lấy legacy result làm truth. Cache đủ để lập plan nhưng chưa thay thế các deliverable A01–A08.

## Điểm cần chốt trong plan chi tiết

Cập nhật M0: bốn signatures từ corpus đã được ghi tại [oracle review](acceptance/oracles/REVIEW.md): String.length(), charAt(int), substring(int,int), equals(Object). Null/exception examples và loop PARTIAL policy đã được user duyệt tại [approval-v1.json](acceptance/oracles/approval-v1.json). Những lưu ý dưới đây giữ như yêu cầu kiểm soát chi tiết; không phải yêu cầu duyệt lại ba mục đã trả lời.

- Danh sách chính xác bốn String model signatures/overloads phải được ghi rõ: tài liệu hiện gọi “bốn models” nhưng chưa có registry contract đầy đủ; không tự suy ra từ adapter legacy nhiều methods.
- Policy null elements/boxing và expected target exception từng fixture cần được thể hiện trong oracle matrix để người kiểm định duyệt ở M0.
- Không yêu cầu duyệt lại D01–D17; nếu chốt các chi tiết trên làm đổi scope, chỉ trình riêng phần thay đổi.

## Bounded wrapper/Math checkpoint — wbm-v1 (2026-10-03)

Checkpoint được user cho phép riêng; [matrix wbm-v1](acceptance/profiles/wrapper-math-context-v1.json)
chốt 27 resolved owner/name/descriptor signatures và từng declaration/conversion context.
Đây là scope implementation đang kiểm định, không là milestone acceptance.
Integer dùng signed BV32, Boolean Bool, Character unsigned BV16; reference/null không
là payload. Character unbox zero-extends trước numeric promotion. Java 11 JLS/API
là oracle; [snapshot mới](references/cache/2026-10-03-wrapper-v1/manifest.json) bổ sung
Boolean/Character/Math API và source JDK 11.0.27, giữ nguyên cache trước.

Parameters/locals/returns có thể là Integer/Boolean/Character; shared conversion
bao phủ initialization, assignment, return, selected ternary branch, primitive
operators/conditions/casts, resolved invocation arguments và array contexts đã có.
Unbox null ném NPE. General Object declarations/fields, boxed casts/increment/
compound/switch và static expression qualification chưa có evaluation model nên
bị từ chối explicit. Type-name/FQ-name/static-import calls được dispatch exact.
`equals(Object)` chỉ nhận các scoped known reference types/null hoặc primitive
boxing hợp lệ, không mở arbitrary Object support.

Input objects được allocate riêng theo graph ID trong runtime/source codecs;
constructor chỉ là cơ chế materialization, không là supported target API. Alias
roots được giữ, distinct equal payload không bị collapse qua valueOf. Pinned Java
11 source/runtime chứng minh Boolean singleton, Integer cache -128..127,
Character cache 0..127. Derived identity ngoài các vùng này bị guard khi equality
hoặc escaping return cần quan sát identity; payload operations vẫn được hỗ trợ.
List<Integer> giữ size/get và value/null profile; element identity và cross-root
alias tới phần tử chưa được chứng minh. Không giả định mọi giá trị đều interned
hoặc allocation ngoài cache luôn fresh.

Math whitelist chỉ abs/min/max/addExact/subtractExact/multiplyExact int/long.
MIN abs giữ MIN, ordinary overflow wrap, Exact overflow ném ArithmeticException.
Không thêm parsing/formatting/String overloads trong checkpoint wrapper/Math này, Character Unicode classification,
float/double solving, thêm array kinds hoặc container operations. Bounds giữ nguyên.
Kết quả và mức trưởng thành theo capability nằm trong
[English closure report](acceptance/INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md).

Math Exact adapter vẫn dùng signed double-width range equality. Riêng multiply,
nhánh `a==0 || b==0` được thêm dưới dạng disjunction tương đương: product zero
luôn nằm trong signed target range. Đây là encoding optimization, không đổi
predicate, runtime oracle hoặc 5000ms bound. Runtime oracle kiểm tra 216 trường
hợp int/long Exact và 216 wrong-outcome UNSAT; raw timeout reds được giữ nguyên.

## Lát cắt local experienceData — 03/10/2026

Prompt thực thi local benchmark copies cấp quyền cho resolved primitive
compile-time constants và hai exact String signatures khi chúng mở khóa entry
sau khảo sát bindings. Draft contract bổ sung:
[experience-small-v1.json](acceptance/profiles/experience-small-v1.json).
Đây là scope nhỏ ngoài checkpoint bốn String APIs lịch sử, không là milestone
acceptance hay quyền chạy upstream/real projects.

Registry bổ sung virtual `java.lang.String#isEmpty()Z` và
`java.lang.String#substring(I)Ljava/lang/String;`. Length/index vẫn đo UTF-16;
receiver/arguments giữ evaluation order, null NPE và signed begin bounds theo
Java 11. Substring dùng end=receiver.length(), shared slice model và typed
reference codecs. Derived identity equality/escaping vẫn guard; không tự claim
substring(0) alias hoặc mọi allocation fresh trong symbolic model.

Constants chỉ nhận resolved static primitive fields có constant value/type,
qualification bằng type hoặc static import/implicit name; expression-qualified
fields bị explicit unsupported để không bỏ qualifier evaluation/side effects.
Không mở mutable static/global state hoặc instance fields. CLI chỉ bỏ semantic
diagnostics của declarations không được chọn; Java compile errors trong source
closure vẫn block. Full unfiltered JUnit, full M2/supplements, complete
reference/String/array và wrapper/Math profiles, additive profile cùng validators
và controls trên exact build vẫn bắt buộc trước freeze/evaluation.

## M3-NL: input / internal heap / post-state — 05/10/2026

Trong quyền bổ sung nguyên văn tại `FINAL_APPROVAL.md` và
[authority.json](acceptance/runs/m3-nl-bounds-20261005-01/authority.json), technical
contract đã review và triển khai tại
[CONTRACT.md](acceptance/runs/m3-nl-bounds-20261005-01/CONTRACT.md).
Input container8, String16 UTF-16, depth3/path100/query5s/job60s giữ nguyên.
Sáu bindings **và hash source bytes** khớp contract mới dùng một internal array:
128 ô cho longest-substring;26 ô cho năm contexts còn lại. Loop sites đã review
có limits16/17/26 theo source; loop khác giữ3. Post-state integral array transport
cho phép128; input validation vẫn8. Vượt operational heap là explicit PARTIAL,
không Java OutOfMemoryError và không outcome/replay hoàn tất. Policy sidecar sealed
`producer-execution-bounds.json` chứa actual limits; config/CFG header loop3 là
legacy default, không đại diện cho overrides trong sidecar. Không mở APIs,
helpers, fields hoặc List; không thay source goals hoặc denominator272/63/126.
Đây không là approval residual limits, milestone hoặc quyền freeze/campaign.

### Operational override: default exploration120s — 08/10/2026

User instruction at `FINAL_APPROVAL.md` (original timestamp2026-10-07T21:12:31.293Z, log line707) replaces the default CLI exploration60s budget with120s. The clock starts after frontend/CFG preparation. An admitted input gets a separate60s verification allowance; individual compiler/replay processes retain15s limits. Exhaustion finalizes completed results as partial with `explorationStopReason=TIME_LIMIT`; actual process/compiler/replay failures remain failures. This changes no Java language/library semantics, oracle, source goal, input/heap/loop bound, path/query/depth policy, List development status or milestone label. Historical60s bundles keep their original contract. Caller-provided facade deadlines stay explicit. Details: `finaltool/docs/execution-budget.md`.

## Tìm kiếm literal trên String — 01/12/2026

Registry hỗ trợ sáu chữ ký instance `contains(CharSequence)`, `startsWith(String)`,
`startsWith(String, int)`, `endsWith(String)`, `indexOf(String)` và
`indexOf(String, int)`. Lowering của `contains` nhận biểu thức kiểu `String`
và literal `null`. Các kiểu `CharSequence` khác báo unsupported.

Model dùng `Seq<BV16>` với giới hạn 16 UTF-16 code units. Với needle rỗng,
`indexOf(String, int)` trả offset đã giới hạn vào đoạn từ 0 đến độ dài chuỗi.
`startsWith(String, int)` theo thứ tự kiểm tra của Oracle JDK 11.0.27+8 đã pin:
receiver null ném NPE, offset âm trả false trước khi đọc prefix, và ở offset
không âm prefix null ném NPE.
[Hợp đồng](acceptance/runs/string-search-20261201/CONTRACT.md) ·
[Kết quả kiểm tra](acceptance/runs/string-search-20261201/RESULTS.md).

## Các phép biến đổi và tìm ngược trên String — 01/12/2026

Registry hỗ trợ `concat(String)`, `subSequence(int, int)`, `compareTo(String)`,
`hashCode()`, `replace(char, char)`, `repeat(int)`, `toString()` và hai overload
`lastIndexOf` nhận `String`. `subSequence` có kiểu khai báo `CharSequence`
và giá trị runtime `String`. Giới hạn cho kết quả `concat` và `repeat` là
16 UTF-16 code units. Vượt giới hạn được báo `PARTIAL/STRING_BOUND`.
[Phạm vi và kết quả kiểm tra](acceptance/runs/string-group9-20261201/RESULTS.md).
