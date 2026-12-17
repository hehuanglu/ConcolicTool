# Contracts đề xuất cho M3-NL và development assistant

Revision proposal-v1. Các tên schema/status mới trong tài liệu này là **đề xuất**, không phải capability đang tồn tại. P0/P1/P4 phải hiện thực và review trước khi công nhận gate.

## 1. Scope là hợp đồng độc lập với implementation

M3-NL kế thừa primitive/CFG đã đóng kỹ thuật ở M2 và bổ sung capabilities đã kiểm định: typed references/null/alias; runtime/source/JSON codec; String UTF-16 với exact length(), charAt(int), substring(int,int), equals(Object), isEmpty(), substring(int); integral arrays byte/short/char/int/long một chiều trong operation matrix; Integer/Boolean/Character và 27 exact wrapper/Math descriptors trong wbm-v1; constants đã được review.

Chốt **type × operation × conversion context × observable identity**. Tên type hỗ trợ không tự cấp mọi operation: array compound/increment, derived String/boxed identity guards, general Object context còn cần disposition. Không dùng unsupported hiện tại làm lý do loại một operation nếu nó thuộc contract M3-NL đã chốt; trường hợp đó là IMPLEMENTATION_GAP.

Tạm hoãn phát triển List; general collections, object fields/global mutable state, helper inline/mock, multidimensional/reference/boolean arrays, float/double, arbitrary library, reflection/native/concurrency, enhanced-for ngoài checkpoint và try/catch/finally không tự được mở. Một method phải xét cả closure, initialization và executed calls, không chỉ signature. Existing stateless instance-entry chỉ nhận khi constructor/initializer prerequisites được chứng minh đủ.

D08/D15 giữ: loop 3, depth 3, paths 100, query 5000 ms, job 60000 ms, String 16 UTF-16 units, containers 8, seed 0. Độ phủ nằm trong hợp đồng này, không phải tất cả execution Java. Có thể nghiên cứu diagnostic witness ngoài loop bound của explorer bằng source Java, nhưng phải ghi bound nào của run bị vượt và không cộng witness đó vào generated coverage hoặc âm thầm tăng product budget.

## 2. Ba lớp dữ liệu

**Original inventory:** nguyên vẹn 141 Java + 22 files khác, 272 declarations. Pin relative path, raw SHA, source root, encoding/line endings, provenance/license nếu đã biết. Declaration identity dựa source snapshot + resolved owner/descriptor + source location; giữ mapping qua revision, không dùng tên method đơn lẻ.

**Scope ledger:** mọi declaration có `scopeDecision`, `reasonCode`, `authority`, `reviewStatus`, `capabilityRequirements`, `prerequisites`, `implementationStatus`. Giá trị scope gồm IN_SCOPE, OUT_OF_SCOPE_LIST, OUT_OF_SCOPE_OTHER, NON_ENTRY, NEEDS_REVIEW; implementation độc lập gồm READY, DEFECT, MISSING, SETUP_BLOCKED, UNVERIFIED. IN_SCOPE+DEFECT/MISSING vẫn thuộc tập mục tiêu, không thành skip vĩnh viễn. NEEDS_REVIEW bằng 0 trước freeze.

**Execution manifest:** từ scoped entries, source closure/hash, exact selector/mode, profile/bounds/seed, build/classes/dependencies/JDK/JNI/checker/oracle hashes, goal catalog, target exceptions, run ID, artifact paths, denominator. Chưa runnable phải xuất prerequisite failure rõ ràng và vẫn ở scope dashboard; final closure không được né bằng chỉ freeze các ready entries.

Data chuẩn hoá là view/versioned copy, không xoá method hay sửa thuật toán gốc. Source closure copy các files cần compile theo binding/build environment; không tự inline/mocking helper để đổi tính chất benchmark. Adapted variants cần ID/source diff/oracle mới, không thay historical method score.

Tách core representative subset (feedback rẻ), full scoped benchmark (closure), regression reproducers (nhỏ, không tính như original benchmark), challenge set (chọn trước campaign mới, không tune trên nó). Mọi duplicate/copy cùng origin được đánh dấu để số lượng không phóng đại diversity.

## 3. Oracle và coverage goals

Nguồn Java gốc chạy bằng JDK11 pin là oracle behavior. Giữ original replay độc lập instrumentation. Actual input, return/exception, caller post-state và alias classes thu thực; không dựng từ expected graph. Với MC/DC cần witness pair và independence/masking relation theo contract MASKING_SHORT_CIRCUIT, không chỉ hai branch outcomes. Node/source/occurrence phải đủ để phân biệt vòng lặp, nested và short-circuit.

Coverage goals phải source-mapped và được review độc lập khả năng khám phá; unsupported/lowering mất construct không được làm denominator nhỏ hơn. Freeze goal IDs theo source+mode+contract revision. Với structured goals chưa emit vì setup fail, goal catalog là pending/blocked, không tự dùng zero denominator.

Luôn báo:

- original inventory và scoped method count;
- modes/targets có technical errors, unsupported-in-scope, missing evidence;
- generated branch witnessed/total và MCDC witnessed/total, từng method/mode;
- missing goals theo disposition, witnesses riêng ngoài explorer;
- nếu tổng hợp: tổng witnesses/tổng goals chỉ trên inventory với trạng thái completeness rõ; không bình quân các % để che methods ERROR. ERROR không có % hợp lệ, vẫn hiện trong denominator method-mode của campaign.

Không lấy “đã có disposition” đồng nghĩa đạt độ phủ cao. Đề xuất objective ưu tiên: (1) zero technical defects/evidence holes trên scoped corpus; (2) witness tối đa các feasible goals trong bounds; (3) mọi phần còn lại có hồ sơ hạn chế được kiểm chứng. Không tự đặt 90/95% tuỳ ý. P7 công bố distribution theo method và feasibility evidence; user có thể đặt numerical target sau baseline. Không đổi denominator để đạt threshold.

## 4. Taxonomy kết luận: đúng mức chứng cứ

Giữ stage verdict hiện tại PASS/FAIL/PARTIAL/UNSUPPORTED/NOT_RUN và các failure codes đã phát hành. Bổ sung disposition sidecar có schema version, không đổi nghĩa event cũ:

- TECHNICAL_DEFECT: frontend/CFG/symbolic/encoding/decode/codec/driver/trace/reporting vi phạm contract đã hỗ trợ; có reproducer/invariant.
- HARNESS_OR_EVIDENCE_DEFECT: nguồn/closure/capture/checker/observation lỗi; không quy target algorithm sai.
- ENVIRONMENT_FAILURE: có receipt/environment proof; exit 137 riêng lẻ không chứng minh OOM.
- RESOURCE_LIMIT: query timeout/job deadline/path/loop/domain limit được quan sát; chưa tự là algorithm limitation confirmed.
- INFEASIBLE_WITH_PROOF: proof trong đúng scope/domain/goal, hoặc reviewed source argument được checker liên kết. Một UNSAT prefix không chứng minh cả branch infeasible; MC/DC cần lý do đúng goal pair.
- EXPLORATION_LIMIT_CONFIRMED: source Java witness đạt missing goal, source/config/mapping khớp, tất cả relevant technical checks pass; trace/queue/bound evidence cho thấy tại sao explorer bỏ lỡ. Chỉ xác nhận instance/goal và strategy/bounds đó, không chứng minh thuật toán bất lực nói chung.
- OUT_OF_SCOPE: từ scope ledger đã review; không dùng sau khi thất bại để giảm mẫu số.
- UNRESOLVED: thiếu chứng cứ hoặc giả thuyết cạnh tranh; chặn closure cho goals còn phải giải thích.

Solver UNKNOWN có thể trở thành resource limitation đã đo trên encoding hợp lệ, nhưng vẫn PARTIAL; chưa gọi infeasible hoặc exploration limitation nếu chưa có cơ chế/witness tương ứng. Nếu user muốn cho phép residual solver timeout như một giới hạn chấp nhận riêng, phải trình những cases cụ thể và tradeoff; không mặc định diễn giải “do thuật toán” theo nghĩa này.

## 5. Gói chẩn đoán có thể dùng để sửa lỗi

Mỗi incident cần một `failure-packet.json` (đề xuất schema v1), nội dung hoặc link/hash tới:

1. run/build/source/config/profile/oracle/checker identity; declaration/mode; input/query/candidate IDs, parent candidate và negated occurrence.
2. source span UTF-16 và đoạn source; IR operator/type/conversion; CFG node+occurrence, receiver/argument binding IDs; expected prefix và actual interpreter prefix.
3. solver-neutral constraints + constraint→source/provenance; emitted SMT, result/reason_unknown, raw model; decoded typed model/graph đầy đủ UTF-16 units, widths, null, object IDs/alias classes.
4. original Java outcome/post-state và instrumented trace trên **cùng concrete pre-input** nếu đã chạy; trace missing/failed được ghi explicit, không tạo default trace.
5. first divergence tại occurrence nào; confirmed observation; suspected layer(s); contradictory evidence; next discriminating test; causal chain và excluded false diagnoses.
6. minimal reproducer khi có; expected behavior từ Java oracle; controls; affected neighbors và full gate cần chạy.

Bản tóm tắt tiếng Việt ngắn có dạng: “query Q muốn site S occurrence K=false; interpreter=true; Java chưa thu / Java=true; input roots alias, units=[...]; constraint C thiếu phụ thuộc b. Nghi ngờ conversion; xác nhận bằng test null→non-null.” Không ghi “solver bug” chỉ từ SOL-005.

**Ladder định vị:** source/binding→IR→concrete interpreter vs Java→neutral terms evaluation dưới model→SMT/model decode→pre-input materialization→instrumented Java→coverage accounting. Không phải mọi bug cần thu mọi step trace; instrument theo trigger và giữ producer receipts nền cho mọi run. Thu expression/state detail ở first divergence hoặc suspect slice để tránh nổ dung lượng/chi phí.

Nếu candidate bị prefix reject trước replay, thêm diagnostic Java replay có budget/output riêng được khai báo, không đưa vào explored tests hoặc credit coverage. Việc thu evidence bổ sung sau failure không làm job cũ thành PASS. Không replay arbitrary unsupported calls.

## 6. “Người hỗ trợ” làm gì và không tự quyết điều gì

Hệ thống máy làm việc xác định: join evidence, kiểm tra invariant, phân loại stage, tìm divergence, dedup theo cause signature và tạo packet. Sol dùng packet đưa giả thuyết/fix/reproducer; Java oracle và validators kiểm chứng. Không để lời giải thích LLM là evidence duy nhất hoặc tự sửa expected values.

Một defect record gồm ID, invariant, evidence, confidence, affected selectors/modes, owner task, reproducer, fix revision, required tests, validation receipt và status OPEN/REPRODUCED/FIXED/VERIFIED/DEFERRED. VERIFIED phải có regression đúng scope; DEFERRED in-scope chặn closure. Reopen nếu witness/gate sau phủ định fix.

## 7. Tiêu chí kết thúc

**M3-NL_READY:** scope/operation matrix đã review; full unfiltered JUnit và domain boundaries trên final exact build; full M2 176+84 và applicable RSA/wrapper/additive profiles với full configured repeats, controls, goal dispositions; DGN-1 và extensions dùng trong campaign đạt; unsupported giới hạn hiển thị đúng. Không tuyên bố M3 full/List/M4/M6 acceptance.

**DATA_TECHNICALLY_CLEAN:** mọi in-scope method được execute hoặc đã có disposition out-of-scope thực từ hợp đồng trước freeze; không lỗi setup/compile/semantic/codec/trace/checker/evidence thiếu còn mở; goal accounting đủ; build/corpus/checker identities xác minh; old evidence nguyên vẹn. Nếu resource timeout còn làm mất required replay/evidence, chưa đạt.

**COVERAGE_TARGET_READY:** mọi missing goal có disposition INFEASIBLE_WITH_PROOF hoặc EXPLORATION_LIMIT_CONFIRMED đủ bằng chứng; không UNKNOWN/UNRESOLVED ngụy trang. Coverage raw vẫn báo đúng. Những goal có source witness đạt được trong current bounds mà explorer bỏ lỡ phải được ưu tiên cải thiện trước khi đề xuất chấp nhận giới hạn; nếu chọn dừng đầu tư, trình cụ thể cause/cost/impact cho user.

Ba trạng thái độc lập. Có thể đạt M3-NL profile nhưng data chưa clean; data clean nhưng coverage còn unresolved. Báo cáo kết thúc phải phản ánh điều đó thay vì một boolean “done”.
