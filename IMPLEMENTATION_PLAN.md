# JCAT — kế hoạch triển khai theo gate

Revision: **final-review-v1 / 2026-09-03 — Mức A đã duyệt; M0/M1 đã báo cáo; M2 technical gates ready trong primitive profile**. Mức B/M6–M7 chưa xin duyệt. Spike không hoàn thành milestone. Scope theo [FINAL_APPROVAL.md](FINAL_APPROVAL.md); nghiệm thu theo [ACCEPTANCE_CRITERIA.md](ACCEPTANCE_CRITERIA.md). M2 handoff: [M2_CONTEXT_HANDOFF.md](M2_CONTEXT_HANDOFF.md). M3 đã có plan, oracle và focused drafts nhưng chưa có semantic pass/closure; điểm tiếp tục là [checkpoint reference–String–array](acceptance/M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md). M2 chưa tự ghi milestone signoff; đích tool là `finaltool/`.

## Nguyên tắc thực hiện

- Chỉ bắt đầu sau phê duyệt cuối. Một milestone gồm các thay đổi nhỏ review được, không big-bang replacement.
- Bám workflow tool gốc: preprocess project → chọn method/coverage → concolic/driver/replay → result; thay implementation theo capability, không tự thay luồng sử dụng. Harness M0 là adapter kiểm định, không thay API sản phẩm.
- Không tập trung xây UI; có thể kiểm định bằng API requests và response/artifacts theo workflow gốc. “Semantic frontend” M1 là bộ phân tích mã Java, không phải giao diện. HTTP E2E vẫn thuộc M6 và cần quyền Mức B; không dùng HTTP 200 thay semantic evidence. Xem ghi chú tại [WORKFLOW.md](acceptance/WORKFLOW.md).
- Giữ legacy để so sánh nhưng oracle source Java gốc mới là chuẩn đúng. Không ghi đè baseline/spike artifacts.
- Build logical boundaries bằng packages/interfaces trước; không tạo hàng loạt Maven modules trước khi có primitive end-to-end slice.
- Mỗi milestone bàn giao code, tests, raw artifacts, acceptance report, remaining risks và migration note. Không qua gate nếu chỉ build với `-DskipTests`.
- Chuỗi dependency: M0 → M1 → M2 → M3 → M4 → M5 → M6 → M7. Solver API/value contracts bắt đầu M1; solver implementation và concrete replay cùng xuất hiện M2.

## M0 — Chốt spec/oracle và harness đáng tin

Input: phê duyệt D01–D17, baseline/corpus hiện có. RC liên quan: RC-5, RC-9, RC-11 và chất lượng bằng chứng.

Deliverables:

- `acceptance/oracles/` mới: versioned case IDs, source hashes, supported profile, expected outcomes/branch goals và status review của người dùng.
- Harness mới với run ID/workdir riêng, lưu source/config/toolchain/checksums, stdout/stderr/exit code và freshness artifact; bỏ phụ thuộc `/tmp/jcat-corpus-classpath.txt` chưa được tạo.
- Preserve cả hai determinism logs khi đóng gói bằng chứng, kể cả extension bị Git ignore; kiểm tra inclusion có chủ đích, không force-add mọi file.
- Inventory syntax/library/call boundary của cả 17 case; thêm fixture candidates cho custom `size/get`, hai Lists độc lập, null/empty, overflow/promotion, CFG side effects và cancellation.
- Benchmark thời gian các case để xác nhận/tinh chỉnh budget D08/D15; mọi thay đổi budget phải hiện rõ trong config/report.

Exit: A01 + oracle candidates được duyệt. Rerun hai case liên tiếp có compile failure ở case sau không được sao chép artifact cũ. Không thay nhãn baseline thành correctness mặc định.

## M1 — Semantic frontend và contract skeleton

RC-1/2/3/6. Tạo ProjectEnvironment, snapshot IDs, semantic records, SourceRegistry frontend-owned, SourceRef domain-only, TypedInvoke/ValueRef và solver API/value contracts tối thiểu.

Exit: A02; parse original String/List binding, copied/synthetic provenance, custom method signatures; domain dependency test không cho import JDT/Z3. Unresolved binding có diagnostic và không đẩy sang text fallback để claim support.

## M2 — Primitive vertical slice end-to-end

27/09/2026: [gói closure](acceptance/M2_CLOSURE_RESULTS_20260927.md) đạt điều kiện
đóng kỹ thuật A03/A04/primitive A05 trong profile đã kiểm định. 143 tests,
full176 + supplement84 CLI, 638+638 replays, 130 repeat pairs không khác;
88/88 pinned configs có golden và mọi goal thiếu có disposition. Giữ actual
coverage PARTIAL/bounded prefixes và legacy candidate metadata, không tự ghi
user milestone signoff. Parent validation producer chain gắn oracle/spec trước
launch; giới hạn và bằng chứng cụ thể trong report. Không thay dependency hoặc
quyền M3/M6–M7 từ kết quả này. Các checkpoint dưới đây là lịch sử.

27/09/2026: [CFG chained labels/basic-for initializer](acceptance/M2_LABELS_INITIALIZERS_CHANGE.md)
đã sửa trong M2 theo [quyết định được ủy quyền](acceptance/M2_CFG_DECISIONS_20260927.md).
115 tests, full176 + supplement28 CLI, 486+486 replays và full source/target
checks; M2 INCOMPLETE. Tiếp tục declarations chưa initializer và A03 remaining
golden/evaluation trace, rồi A04/primitive A05; dependency/gates giữ nguyên.

27/09/2026: [A03 candidate golden/profile](acceptance/M2_A03_PROFILE_CHANGE.md)
đã có 10 nhóm/19 configs và inventory từng gap của 23 PARTIAL configs. Selected
fresh evidence không thay full regression; candidate review và các gate vẫn pending.

Tiếp tục 27/09/2026: [bounded-attempt emission tại producer](acceptance/M2_EMISSION_CHANGE.md).
Explorer chuyển bounded execution attempt tới sink trước candidate kế tiếp;
CLI giữ prefix/provenance khi một failure ngăn explore trả về. Lát cắt này
không thay bounds, oracle hoặc dependency; A03/A04/primitive A05 vẫn là gate M2.

Ngày 27/09/2026: [bounded candidate scheduling, provenance và path budget](acceptance/M2_QUEUE_CHANGE.md).
Thay đổi nằm trong D08/A03/A04/primitive A05; dependency và các gate không đổi.

Lượt tiếp tục chỉ M2: [recursive conditions/selectors, provenance và trace/coverage contract v2](acceptance/M2_CONDITIONS_CHANGE.md).
Implementation và validation mới không thay dependency hoặc điều kiện nghiệm thu;
M2 vẫn cần đủ gate A03/A04/primitive A05 trước khi chuyển M3.

Cập nhật 08/09/2026: [đối chiếu Level A và sửa lỗi evaluation order/trace](acceptance/LEVEL_A_PROGRESS_20260908.md).
92 tests và 24 CLI regression runs đạt; đây chưa phải đóng gate M2 hoặc hoàn tất
Level A. Plan/dependency M0 → M1 → M2 → M3 → M4 → M5 không đổi.

Ưu tiên tiếp tục đã được user xác định: CFG BRANCH và MCDC riêng; integral switch
chọn case trực tiếp, default/fall-through đúng Java 11; tạm hoãn object/null với
diagnostic rõ. [M2_CFG_CHANGE.md](acceptance/M2_CFG_CHANGE.md) ghi diễn tiến và
bằng chứng. Cập nhật tiếp theo [M2_MCDC_CHANGE.md](acceptance/M2_MCDC_CHANGE.md)
đã thêm cặp chứng minh masking MC/DC quan sát được cho `if` short-circuit, kể cả
khi nhánh đúng/sai nhập lại cùng một lệnh. Phần này chưa bao gồm tách mọi biểu
thức thành node, unique-cause MC/DC, chứng minh infeasible hoặc vòng lặp M4;
không dùng kết quả lát cắt để tuyên bố đã hoàn thành M2.

Tiến độ bổ sung: explicit casts cùng biến/tham số/kết quả byte/short/char đã được triển khai trong slice static hiện tại. [M2_STORAGE_CHANGE.md](acceptance/M2_STORAGE_CHANGE.md) ghi phạm vi và bằng chứng trước/sau; long, CFG/branch trace và hợp đồng stage đầy đủ vẫn còn, gate M2 chưa đóng.

Tiếp theo đã triển khai long và mixed integral promotion/casts: [M2_LONG_CHANGE.md](acceptance/M2_LONG_CHANGE.md). M2 còn CFG/branch trace độc lập, stage contract đầy đủ và kiểm định độ bao phủ các tổ hợp, không chuyển M3 chỉ vì numeric tests đạt.

Bước stage reporting M2: [M2_STAGES_CHANGE.md](acceptance/M2_STAGES_CHANGE.md) bổ sung verdict từng bước, compile/replay và producer query cho input; error/unsupported cũng giữ báo cáo khi có thể ghi output. Đây là phần đầu A05, chưa thay full evidence bundle hoặc đóng gate CFG/branch trace.

Bước control trace M2: [M2_TRACE_CHANGE.md](acceptance/M2_TRACE_CHANGE.md) thêm Java replay trên bản sao có chèn probe theo AST, đối chiếu if/ternary/short-circuit bằng NodeId. Java gốc vẫn chạy riêng trước; trace sai phải fail dù output giống nhau. Constant controls, boolean-value/divisor events, CFG đầy đủ và full evidence contract còn thiếu; chưa đóng M2 hoặc chuyển M3.

RC-4/5/6/10/11. Lower if/assignment/return/ternary/logical cho integral/boolean; immutable locals + branch state, solver adapter lifecycle, true identity, typed primitive materializer, driver và Java replay oracle.

Exit: A03/A04/A05 trên primitive + ternary/logical fixtures; phải sửa nguyên nhân logical-assignment bằng normalized IR/source emission đúng, không copy workaround. Fresh-process repeat chạy từ milestone này. Internal error không thể thành success.

## M3 — String, arrays, List và codec

RC-3/4/11. Library registry theo signature/owner, receiver identity; bốn String models; array/List length + content; typed graph/JSON/source/runtime encoders; bounds và null/empty distinctions.

Thứ tự thực hiện hiện tại: [checkpoint reference–String–array trước List](acceptance/M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md). Lượt này chứng minh identity/graph/codec dùng chung và các semantics riêng của String, mảng integral 1D; chỉ lập đề xuất tái dùng cho List từ evidence đó. `List<Integer>` size/get và boxed-null/unboxing vẫn là deliverable/exit của M3 ở dưới, chưa được tính pass hoặc bỏ khỏi milestone.

Hợp đồng reference chung trước các lát cắt String/Array: [M3 reference plan](acceptance/M3_REFERENCE_PLAN_20260928.md). `BindingId → RefValue(ObjectId|Null)` là lớp identity; `ObjectId` trỏ tới typed String/Array/List record, không đồng nhất với content/biến tên text. Input pool giữ alias/null; derived allocations có ID ổn định; state fork giữ ID, array write cập nhật version cùng ID. `ValueGraph`/ba encoder phải giữ roots, outcome và derived objects với type/alias/provenance; StringTerm và ArrayTerm chỉ mô tả content. Đây là điều chỉnh kế hoạch M3, chưa là code hoặc evidence pass.

Wrapper theo [M3 wrapper plan](acceptance/M3_WRAPPER_PLAN_20260928.md): cùng `RefValue(ObjectId|Null)` nhưng `BoxedRecord` giữ primitive payload theo type, không coi JDT `SimpleType` là Z3 sort. Exit M3 cần `List<Integer>` size/get, boxed-null/unboxing, NPE khi unbox null, typed value/codec và Java replay/trace; boxed identity/cache chỉ claim khi có policy/oracle riêng, còn không thì explicit unsupported cho tình huống quan sát identity. `Boolean`/`Double` và các wrapper methods khác là hướng mở rộng, không cộng vào M3 pass; float/double solving vẫn ngoài D01/v1.

Lộ trình String chi tiết: [M3 String sequence plan](acceptance/M3_STRING_SEQUENCE_PLAN_20260928.md), dựa trên [báo cáo kiến trúc String](STRING_SYMBOLIC_ARCHITECTURE_PROPOSAL_20260928.md). Biểu diễn đích ở domain là `StringTerm` immutable, solver-neutral trên UTF-16 code units; local giữ `BindingId → RefValue`, heap giữ `ObjectId → StringRecord` (concrete units, symbolic content, provenance). AST resolved binding hạ thành exact `TypedInvoke/StringOp`; CFG xử lý thứ tự đánh giá, null/bounds/exception trước term thuần; Z3 adapter thử `Seq<BV16>` và cầu nối signed BV32↔Int. Đây là kế hoạch thiết kế, chưa là capability đã kiểm chứng: probe Java 11/Z3 pin phải chứng minh encoding, model decode và hiệu năng trong budget trước khi chọn backend. Bốn signatures M3 giữ nguyên; method khác chỉ là candidate sau review scope/oracle riêng.

Lộ trình Array chi tiết: [M3 Array plan](acceptance/M3_ARRAY_PLAN_20260928.md), dựa trên [báo cáo Array](ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md). M3 đã duyệt hoàn thiện mảng integral 1D bằng `BindingId → RefValue(ArrayId|Null)` và `ArrayId → ArrayRecord(length, typed content, version)` trong state immutable; AST/type binding hạ thành typed allocation/read/write/length, CFG bảo toàn order và NPE/bounds/negative-size paths, solver-neutral `Select/Store` được hạ tại Z3 adapter, model đi qua ValueGraph và ba encoder. Với mảng nhiều chiều, outer elements sẽ là reference/null tới array object con có identity/length riêng, giữ jagged rows và alias; đây là **candidate mở rộng D10**, cần review scope, budget và oracle trước triển khai/claim support. Legacy `select/store` là ý tưởng được học, không lấy tên text, mutable AST memory hay kết quả cũ làm Java oracle.

Exit: A05/A06 trên hai String, array-index, list-get-size và negative/dual-List fixtures. Concrete replay xác nhận size 0 → empty List → kết quả -1; nonempty List → first element. Không còn `new int{0}` parse vòng lại hoặc array `[I@...]` trong canonical result. Library method cùng tên trên non-List không nhận List model.

## M4 — Loops, bounded heap và reference identity

RC-1/4/5/6/10. Lower for/while/do/enhanced-for với evaluation order, break/continue; budget diagnostics; simple-object fields, alias và persistent updates. Enhanced-for List test được thêm riêng vì case gốc chỉ dùng int array.

Exit: A03/A07; two loop cases và two object cases có replay + alias/shadow oracle. Paths vượt bound báo partial; trong bound không mất side effect. Field trên hai objects khác nhau không trộn location.

## M5 — Mock plan, instrumentation và relocation

RC-7/8. Explicit policy + immutable mock plan, static/instance simple returns/object fixtures; typed relocation và NodeId trace mapping. Không constructor mocking trong v1. Compile/run driver dùng worker của chính run.

Exit: A08; hai mock cases, package-basic/nested-source-root và multi-file fixture compile/replay đúng. Verify exception outcomes, same-name owners/overloads, source mapping. Full numeric edge tests D01 phải xanh trước integration freeze.

## M6 — Hai service và reproducibility release candidate

RC-5/9, tích hợp toàn bộ. Snapshot/method/job schemas, lifecycle/cancel/retry, per-worker resource isolation, HTTP round-trip, canonical artifacts và version rejection.

Exit: A09/A10/A11/A12. Toàn bộ 17 corpus cases có oracle verdict + coverage đúng profile; không crash nội bộ, substituted null hoặc stale artifacts. Năm fresh-process canonical runs giống nhau; hai workers không trộn state. Runtime exception thuộc oracle không tính engine crash. E2E bị socket permission chặn thì gate vẫn chưa qua.

## M7 — Shadow trên project thật và đề xuất cutover

Input: project/revision/permission từ D17, method set + profile đã ký; M6 pass. Chạy new engine và legacy độc lập trên cùng snapshot, so semantic replay/coverage, compile health và runtime cost; khác nhau với known bug legacy được giải thích bằng oracle, không buộc sao chép lỗi.

Exit: người dùng duyệt acceptance report project thật, unresolved high-severity defects bằng 0 trong approved capability set, đạt performance budget được chốt trước run. Không đề xuất số performance threshold giả khi chưa có SLA. Bàn giao routing switch/rollback đã thử trên test environment. Chỉ thực hiện merge/deploy/cutover khi được cho phép riêng.

## Stop gates và rollback

- Oracle sai/chưa duyệt: dừng capability đó ở M0/gate liên quan, không đổi expected output để làm test xanh.
- Signature/source/provenance thiếu: unsupported/failed kèm diagnostic; không mock hoặc resolve bằng text im lặng.
- Timeout/unknown: partial; dữ liệu từ failed stage không chuyển thành driver hợp lệ.
- Capability chưa pass không route mặc định sang new engine. Khi regression sau thử nghiệm routing, quay về routing/version trước; giữ artifacts mới read-only để điều tra, không xóa evidence.
- Rollback không cần sửa baseline hoặc migrate destructive dữ liệu; artifact schema versioned, service adapter đọc legacy trong giai đoạn chuyển tiếp.
- Scope tăng (Java mới, multi-module, arbitrary heap, security/SLA): cập nhật D/milestone và xin duyệt, không tự gộp vào rewrite.

## Ước lượng và quản trị

Chưa ấn định lịch ngày: M0 cung cấp runtime baseline và breakdown đủ để ước lượng. Rủi ro cao nhất là numeric/String equivalence, mutable source instrumentation, mock object fixtures, deterministic model choice và environment-specific native Z3. Theo dõi bằng tests/gates trên, không chỉ phần trăm task hoàn thành.

Người triển khai chuẩn bị artifact/test và report; người dùng phê duyệt semantic oracle, scope deviations và release. Tool permissions vẫn được xin riêng khi cần chạy code/build/network ngoài sandbox.
