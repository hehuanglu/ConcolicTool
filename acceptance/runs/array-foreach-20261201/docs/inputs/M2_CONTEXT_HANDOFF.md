# JCAT — handoff tiếp tục M2

Hiện trạng M3-NL sau P3–P5, 04/10/2026: [current state](acceptance/status/m3-nl-current.json) và [P3–P5 change report](acceptance/M3_NL_P3_P5_CHANGE_20261004.md) là điểm tiếp tục. Final focused 63/0/0/0; d064 typed observations và defect nullable String/Object đã sửa. DGN-1 còn PARTIAL; d110 còn SYS-003 resource budget, d133 hai modes hợp lệ. Full integrated gates ở P7; build eligible cũ chỉ là historical vì product source đã đổi. Không ghi M3/data/coverage closure.

Giai đoạn P0–P2 ngày 04/10/2026 (lịch sử): [current state](acceptance/status/m3-nl-current.json) và [P0–P2 change report](acceptance/M3_NL_P0_P2_CHANGE_20261004.md) là điểm tiếp tục. Ledger đủ 272 declarations: 52 IN_SCOPE, 11 context candidates còn chặn P7; P2 sửa checker CRLF/UTF-16 và revalidate evidence bằng outputs mới. Không có fresh Java run hoặc milestone acceptance; M3 full vẫn pending List. Các checkpoint bên dưới giữ như lịch sử.

Tiếp tục wbm-v1 ngày 03/10 — **báo cáo authoritative hiện hành**: [Bounded Integer–Boolean–Character–integral Math closure](/Users/hahoangloc/Working/ConcolicTool/acceptance/INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md). Đã triển khai shared typed wrappers, 27 exact API signatures, shared boxing/unboxing contexts và sửa tối thiểu List ternary + singleton-null materialization. Build cuối `final-full-v3` chạy full JUnit không filter **228/0/0/0**, domain/boundary/toolchain checks qua. Từ đúng build này: M2 **176+84**, reference/String/array **154**, wrapper/Math **138** lượt; **1696 inputs, 1722 SAT, 3582 UNSAT, 0 UNKNOWN/ERROR**, 276 repeat pairs không khác; validators và corruption controls qua, không goal thiếu disposition. 654.339 protected files giữ nguyên; chỉ thêm snapshot references mới 8 files. Identity input/alias và caches đã chứng minh được hỗ trợ; derived Integer/Character ngoài cache và các context ngoài matrix vẫn guard/unsupported. Raw oracle vẫn PARTIAL và bound goals còn giữ nguyên; không ghi milestone acceptance, M3 complete, M4 handoff hoặc M6 five-run determinism. Các đoạn dưới là lịch sử trước checkpoint này.

Điểm tiếp tục hiện hành ngày 03/10: đọc [báo cáo Reference–String–1D integral-array](/Users/hahoangloc/Working/ConcolicTool/acceptance/REFERENCE_STRING_ARRAY_CLOSURE_20261003.md) trước các đoạn lịch sử bên dưới. Scoped repairs và independent evidence đã hoàn tất; source/tests cuối được pin ở session `acceptance/runs/checkpoint-rsa-20261003-01/`. Full JUnit chạy không filter: 210 tests, 1 failure + 1 error thuộc List. Full primitive matrix 176 lượt, closure supplements 84 lượt và checkpoint 154 lượt đã chạy/validate từ đúng build đó, nhưng **chưa eligible cho mandatory final gate**. Không gọi checkpoint/M3 complete hoặc full-tested.

List/boxed vẫn paused. Dependency riêng tối thiểu là numeric ternary unboxing của `Integer`: concrete/symbolic payload, null-unboxing NPE, thứ tự và trace; giữ nguyên oracle và tests `first/get/dual/alias`. Chỉ tiếp tục khi user cấp instruction mở lại List; sau sửa cần full JUnit/domain checks rồi đầy đủ M2 + supplements + reviewed checkpoint profile/repeats từ source eligible mới. Không tự chuyển M4/M6/M7 hoặc chạy project thật. Báo cáo authoritative chứa per-capability verdicts, scope/unsupported guards, raw evidence và protected before/after hashes.

## Báo cáo người chạy — cập nhật sau closure

`finaltool/tools/run_report.py` bổ sung report.md/report.json cho BRANCH/MCDC,
source snippets, test witnesses và workflow RSS/time. JavaReplay ghi timing
telemetry quanh một target call; source hiện hành đã khác snapshot closure ở
driver, nên không dùng source identity cũ cho revision mới. Evidence/checks và
scope ở [M2_USER_REPORT_CHANGE.md](acceptance/M2_USER_REPORT_CHANGE.md).
Closure dưới đây là lịch sử của revision trước tính năng báo cáo; gate không
tự được nâng từ smoke reports.

## Hiện tại — M2_TECHNICAL_GATES_READY, 27/09/2026

[Closure report](acceptance/M2_CLOSURE_RESULTS_20260927.md) là điểm bắt đầu.
Đã xử lý declarations chưa initializer, giữ Java definite-assignment/statement
grammar trong probes, source/evaluation identity của Boolean/divisor, native
cancel/drain/dispose, numeric compositions và primitive codec/producer chain.
Source/POM hiện tại đúng full build đã test: 143 JUnit; full176 + supplement84
CLI; 638 original + 638 instrumented replay; 130 repeat pairs không khác/không
UNKNOWN. Golden v4 có 57 nhóm/88 configs, không config pinned thiếu golden.
Source arguments 41 + independent witnesses 21 + bound dispositions 16;
không goal thiếu chưa phân loại. Giữ nguyên 46 full/20 supplement coverage
PARTIAL và actual oracle statuses. Bảy snapshots và 22 runtime/native hashes
khớp, cache không đổi. Không commit/merge/deploy/project thật.

A03/A04/primitive A05 đã đủ điều kiện đóng kỹ thuật trong profile; không tự ghi
người dùng nghiệm thu M2. CLI independent golden attachment hiện do outer
validation producer chain cung cấp, CLI trực tiếp vẫn NOT_ATTACHED. Full graph
equivalence và M3/M4/M6/M7 capabilities ngoài chứng nhận này. Nếu tiếp tục M2,
review closure/scope từ report này; không lặp các backlog đã xử lý hoặc full
JVM profile chỉ vì sửa docs. Task này chưa chuyển M3.

Các mục dưới là ledger lịch sử, không phải backlog hiện tại.

## CFG labels/for-init theo ủy quyền — 27/09/2026

User đã ủy quyền quyết định kỹ thuật/giới hạn M2 để CFG đúng source Java 11;
quote/timestamp/log tại [FINAL_APPROVAL.md](FINAL_APPROVAL.md), log dòng 757.
[Quyết định](acceptance/M2_CFG_DECISIONS_20260927.md) và
[change report](acceptance/M2_LABELS_INITIALIZERS_CHANGE.md): sửa lost inner label
trong chained labels và unsupported basic-for declaration initializer. Mỗi label
có source wrapper; break/continue giữ đúng target, initializers/update theo thứ tự.
6 focused tests và 21 Java-original assertions đạt; full 115 JUnit, 176+28 CLI,
446+40 original/instrumented replay pairs; 102 repeat pairs/7.060 canonical files
không khác. Bảy protected targets và 22 runtime hashes khớp. Source delta chỉ
PrimitiveLowerer, ControlFlowGraph, CfgTest; report giữ collector/test-authoring
failures và repair receipts. Full matrix vẫn 46 coverage PARTIAL, supplement 8
MC/DC PARTIAL; oracle PARTIAL mọi run. Technical decisions mới đã review theo
ủy quyền, không chờ user quyết routine decisions; M2 vẫn INCOMPLETE vì gate.
Tiếp tục declarations chưa initializer và A03 remaining golden/evaluation trace
identity, rồi A04 native/numeric và primitive A05 codec/producer bundle.

## A03 value/trace candidate — 27/09/2026

[A03 value change](acceptance/M2_A03_VALUE_CHANGE.md) và
[review package](acceptance/profiles/M2_A03_CANDIDATE_V3_REVIEW.md): candidate
v3 có 27 nhóm/49 configs, thêm assignment/return/nested projected patterns.
39 checker controls đạt; 32 fresh CLI, 76+76 replays, 16 pairs/1.003 canonical
files không khác. Full saved 176 runs vẫn 46 PARTIAL, còn 39 configs chưa golden.
Source/runtime build và sáu snapshots khớp; reuse 109 JUnit, không có JUnit mới.
Giữ failure do draft promotion expected sai và correction bằng Java gốc trong
report. Candidate review pending; M2 INCOMPLETE. Tiếp tục condition/selector
compositions, queue/initializer goldens và boolean-value/divisor/loop trace
contracts có evaluation identity; sau đó A04 native/numeric và primitive A05.

## A03 expansion — 27/09/2026

[A03 expansion](acceptance/M2_A03_EXPANSION_CHANGE.md): candidate v2 có 17 nhóm/33
configs; sửa vacuous trace-order và ambiguous source anchors. 8 trace controls,
22 v2 controls, 15 v1 controls đạt. Full saved matrix 176 runs vẫn 46 PARTIAL,
còn 55 configs chưa golden. Fresh expansion 28 CLI, 68+68 replays, 14 pairs/1.076
canonical files không khác. Product source không đổi; không có JUnit mới.
CLI broad capture giữ INPUTS_CHANGED do checker/profile edits; runtime inputs
không đổi và final artifact validation capture đạt, chi tiết trong report.
Candidate review/full A03 vẫn pending; M2 INCOMPLETE. Tiếp tục assignment/nested
expression goldens và remaining trace contracts, rồi A04/primitive A05.

## A03 profile — 27/09/2026

[A03 candidate/profile](acceptance/M2_A03_PROFILE_CHANGE.md): 10 nhóm golden / 19
method-mode configs, checker source/hash/CFG/trace và inventory 23 PARTIAL configs.
15 checker controls đạt; 38 fresh CLI, 98+98 replays, 19 pairs/1.546 canonical files
không khác. Reuse build 109 JUnit, không có lượt JUnit mới. Candidate chưa được
review; đây chưa là full golden/A03 closure. Product source không đổi. Thời gian
fresh CLI ~3m58s; workflow metrics/limits trong report, không quảng bá engine speedup.

## Workflow hiện tại — 27/09/2026

Dùng [M2_WORKFLOW.md](acceptance/M2_WORKFLOW.md) trước các checkpoint lịch sử bên
dưới. Thứ tự còn lại: A03 golden/profile/trace → A04 numeric compositions/native
lifecycle → primitive A05 codec/producer bundle → chốt gate. Harness có build-only,
selected feedback và plan-only; chúng không thay full regression/acceptance.
Đánh giá và cải tiến: [workflow review](acceptance/M2_WORKFLOW_REVIEW_20260927.md).
Không có thay đổi semantics sản phẩm trong lượt cải tiến workflow này.

## Tiếp tục bounded emission — 27/09/2026

Lát cắt mới nhất: [M2_EMISSION_CHANGE.md](acceptance/M2_EMISSION_CHANGE.md).
Bounded attempts được emit tại observation qua sink riêng, trước candidate tiếp
theo; failure/cancel sau đó không cần explorer trả list để giữ evidence. Chỉ
notify execution attempt thực, không biến solver-prefix validation thành path
mới hoặc tính/replay partial outcome. Gate M2 vẫn INCOMPLETE; xem actual
validation/limitations trong change report mới, các số queue bên dưới là lịch sử.

Validation cuối: 109 tests, 176 CLI runs, 446 original + 446 instrumented
replays; 88 pairs/6.254 canonical file pairs giống nhau. Có 20 synthetic
failure/cancel controls và 22 corruption-check verdicts đúng. Source/build và
6 protected snapshots khớp; còn 46 coverage PARTIAL. Điểm tiếp tục là primitive
golden/profile và trace exclusions, native in-flight cancel/closure và typed
codec/full producer bundle. Không suy native lifecycle gate từ controls của
lượt emission này; không sửa historical integrity finding đã audit.

## Cập nhật 27/09/2026

Điểm tiếp tục mới nhất: [M2_QUEUE_CHANGE.md](acceptance/M2_QUEUE_CHANGE.md).
Explorer xử lý tiếp candidate sau path chạm loop bound, vẫn tính bounded path
vào path budget. CLI giữ SAT/seed producer, input values, CFG prefix và bound
node; downstream NOT_RUN, không nhận witness credit. Có red/green riêng cho
scheduling, provenance và budget. M2 vẫn INCOMPLETE; dùng báo cáo này cùng
`M2_CONDITIONS_CHANGE.md` để xác định gate còn thiếu.
Validation cuối: 104 tests và 176 CLI runs đạt, 446 cặp original/instrumented
replays; 88 repeat pairs / 6.254 canonical file pairs không khác biệt. Vẫn 46
coverage PARTIAL, còn full golden/profile, trace, lifecycle, codec và evidence
gate. Điểm kế tiếp cụ thể: emit bounded attempt ngay khi gặp bound để giữ
provenance nếu solver/driver lỗi hoặc cancel trước khi explorer trả về.

## Cập nhật 08/09/2026

Lượt mới nhất chỉ M2: [M2_CONDITIONS_CHANGE.md](acceptance/M2_CONDITIONS_CHANGE.md).
Đã lower nested control trong conditions/selectors, giữ original provenance,
đo các CFG control sites và tách MC/DC theo evaluation. Gate M2 vẫn chưa đóng;
không tiếp tục M3. Dùng báo cáo mới này trước checkpoint ở đoạn kế tiếp.

Checkpoint hiện tại: [Level A progress](acceptance/LEVEL_A_PROGRESS_20260908.md).
Git base là `a2f60aeb` trên `main`, các sửa đổi lượt này chưa commit. Đã sửa
return/compound assignment, promotion, division evaluation order và trace thiếu
event; 92 tests + 24 CLI runs đạt. M2 vẫn INCOMPLETE; M3–M5 chưa triển khai.
Các mục bên dưới là snapshot 06/09: thông tin HEAD và giới hạn nested lowering
đã cũ; dùng checkpoint mới cho inventory Level A và điểm tiếp tục.

Ngày chốt context: **2026-09-06**. Repository hiện tại:
`/Users/hahoangloc/Working/ConcolicTool`, branch `main`, HEAD
`f2f4491e77b839624f760cc6e93a03061bb041fe`.

## 1. Quyền và gate

- Mức A đã được phê duyệt cho D01–D17 và triển khai M0–M5; bằng chứng nguyên
  văn, timestamp và vị trí log nằm trong [FINAL_APPROVAL.md](FINAL_APPROVAL.md).
- Mức B/M6–M7 chưa xin duyệt. Không merge, deploy, cutover hoặc chạy project
  thật từ handoff này.
- M0 đã đủ điều kiện chuyển tiếp theo
  [M0_CLOSURE.md](acceptance/M0_CLOSURE.md). M1 đã triển khai frontend/contract
  skeleton theo [M1_REPORT.md](acceptance/M1_REPORT.md).
- M2 vẫn `INCOMPLETE`; không chuyển M3 chỉ từ số test hoặc replay xanh.

## 2. Trạng thái code hiện tại trong `finaltool`

Frontend:

- `ProjectEnvironment`, `JdtFrontend`, `SourceRegistry` parse Java 11 với source
  roots/classpath explicit, giữ binding/signature/source identity và diagnostic.
- JDT `ASTNode` và binding chỉ thuộc frontend. Domain không copy/mutate JDT AST
  để làm semantic model.

IR, memory và solver:

- `PrimitiveIr.Stmt` và `PrimitiveIr.Expr` là IR tự định nghĩa, immutable theo
  dữ liệu; `Expr.args` hiện giữ cây expression đệ quy.
- Memory mới chỉ có local primitive: `Map<BindingId, Value>` trong
  `PrimitiveExecution.State`. `Value` giữ concrete bits và symbolic `Term`.
  Mỗi write tạo `State` mới bằng copy map; chưa phải persistent map structural
  sharing và chưa có heap/object/field/static/array/List/reference/null state.
- Integral slice hỗ trợ boolean, byte, short, char, int, long; casts, promotion,
  narrowing, overflow, shifts, division/remainder và target
  `ArithmeticException` trong phạm vi fixture đã chạy.
- `SolverContract` tách SAT/UNSAT/UNKNOWN/ERROR; `Z3Solver` nằm ngoài domain.

CFG, exploration và replay:

- CFG thực thi hiện có node/edge cho `if`, integral `switch` với
  default/fall-through, `while`, `do-while`, basic `for`, break/continue/return,
  labeled break/continue và exceptional `THROW` cho divide/remainder zero trong
  các expression đã hỗ trợ.
- BRANCH và masking MC/DC có witness quan sát được; không có proof infeasible
  hoặc unique-cause MC/DC.
- Ternary ở return và ternary/logical làm RHS trực tiếp của
  assignment/initializer đã được hạ thành CFG. Control expression lồng dưới
  arithmetic/cast/call vẫn còn là expression tree.
- Loop bound là 3; vượt bound trả `PARTIAL`, không replay như kết quả hoàn tất.
- `ConcolicExplorer` sinh input từ seed/query; `JavaReplay` chạy source gốc;
  `JavaBranchReplay` chạy bản sao có probe; `RunReport` tách process, solver,
  materialization, driver, branch trace và oracle verdict.

Run gần nhất của lát cắt labeled-control được ghi tại
[M2_LABELED_CFG_CHANGE.md](acceptance/M2_LABELED_CFG_CHANGE.md): 84 tests,
104 CLI runs, 262 original + 262 instrumented replays và 2.776 cặp canonical
files giống nhau. Verdict evidence là `CONSISTENT_NOT_CERTIFIED`; oracle tổng
thể vẫn `PARTIAL` và M2 vẫn `INCOMPLETE`.

## 3. Quyết định kỹ thuật đã chốt trong context này

### Enhanced-for

Tạm dừng enhanced-for. Chỉ xử lý sau khi runtime String và array core đã được
implement. Không đưa enhanced-for vào lát cắt M2 kế tiếp.

Khi quay lại, `for (T x : object.arrayField)` phải evaluate expression/field một
lần, capture array reference rồi iterate reference đó. Không rewrite thành việc
đọc lại field ở mỗi iteration. Array enhanced-for và List enhanced-for là hai
capability khác nhau.

### Nested expression

Giữ hướng cấu trúc giống ý tưởng tốt của original-tool: expression cha tham
chiếu các expression con như left/right/condition/then/else/receiver/index và
arguments. `finaltool` đã có cây đệ quy qua `Expr.args`, nhưng vai trò child còn
implicit và CFG mới mở các control expression ở vị trí root nhất định.

Không tạo lại toàn bộ hierarchy mutable `AstNode` của legacy. Hướng tiếp tục là
typed immutable semantic IR:

- frontend giữ JDT AST/binding và chuyển sang binding IDs + `SourceRef`;
- domain expression giữ child roles rõ ràng, không giữ JDT/Z3 objects;
- CFG lower recursively các subexpression có control/exception/side effect theo
  evaluation order trái-sang-phải của Java;
- solver chỉ nhận solver-neutral `Term`;
- instrumentation/replay join bằng stable NodeId/source role.

### Variable memory

Local primitive memory hiện đã có và keyed bằng binding identity, không theo tên
text. Field/array/object/reference memory chưa có; không mô tả chúng là đã làm.
Heap đích vẫn là location theo `(ObjectId, FieldId)` và `ArrayId`, nhưng chỉ triển
khai khi vào capability tương ứng.

## 4. Lát cắt M2 kế tiếp

Mục tiêu: **recursive nested-expression CFG trong primitive slice hiện có**.

Phạm vi đề xuất:

1. Làm rõ child roles của expression IR hoặc cung cấp typed accessors thay vì
   để CFG phụ thuộc trực tiếp vào index tùy ý của `args`.
2. Lower recursively ternary và `&&`/`||` khi chúng nằm dưới các expression
   primitive đã hỗ trợ, trước hết dưới arithmetic, cast, assignment/initializer
   và return. Calls, fields, arrays, object/null không được mở ngầm.
3. Bảo toàn left-to-right evaluation, short-circuit, side effects và exceptional
   flow. Chỉ branch được chọn mới được evaluate.
4. Mỗi synthetic CFG node dùng `SourceRef.derived` với role/ordinal ổn định;
   không dùng span giả như source node thật.
5. Mở rộng `BranchInstrumentation` để original Java trace đo đúng nested control
   sites; same-output negative control phải bắt được trace sai.
6. Emit metadata scope mới chính xác; chưa hỗ trợ gì phải giữ explicit
   unsupported hoặc công bố remaining-expression-tree, không claim full CFG.

Fixture tối thiểu cần có trước sửa/negative/replay:

- ternary lồng dưới arithmetic và cast;
- logical short-circuit lồng trong ternary/assignment với RHS có divide-by-zero
  hoặc increment để bắt evaluation sai;
- nested controls có cùng concrete result nhưng khác branch trace;
- compound assignment hoặc return chứa nested control trong phạm vi primitive;
- unsupported call/field/array vẫn bị từ chối, không rơi vào text fallback.

Exit của lát cắt này không phải exit toàn M2. Chỉ claim capability đã chạy khi
focused tests, neighboring regression, original/instrumented Java replay,
domain boundary check và evidence validation đều đạt.

## 5. Khoảng thiếu để đóng toàn M2

- Recursive expression CFG/trace chưa hoàn tất.
- Full evidence bundle/result contract cho A03/A04/A05 chưa hoàn tất.
- Các fixture dẫn xuất mới vẫn cần giữ oracle status chính xác; consistency/hash
  không thay reviewer approval hoặc Java correctness.
- Chưa chứng nhận mọi composition integral thuộc D01.
- Enhanced-for được hoãn có chủ đích; String/array/List/heap/calls/mocks/service
  không được tính vào M2 hiện tại.

## 6. Quy trình bắt đầu ở context mới

1. Đọc revision hiện tại một lần của `AGENTS.md`, `FINAL_APPROVAL.md`, `VALIDATION_INDEX.md`,
   `JAVA_SEMANTICS_PROFILE.md`, `TOOLCHAIN.md`, `references/README.md`, tài liệu
   architecture/acceptance và handoff này. Khi tiếp tục dùng `change_session.py
   docs` theo `acceptance/M2_WORKFLOW.md` để xác định phần thay đổi; chỉ tái sử
   dụng nội dung đã đọc trong conversation. Hash không ghi nhận approval.
2. Dùng skill `jcat-semantic-change`; khi đóng gói/kiểm evidence dùng
   `jcat-evidence-validation`.
3. Kiểm tra dirty worktree và giữ nguyên các `.DS_Store` đang modified/untracked;
   chúng không thuộc thay đổi semantic.
4. Snapshot `corpus/`, `spike-results/`, `CORPUS_MANIFEST.md` và source legacy
   trước run; không chạy runner legacy để đọc evidence.
5. Tạo red fixture đúng semantic Java 11, output directory mới; không sửa oracle
   để làm xanh. Capture draft implementation/checker/test/profile, kể cả file
   untracked, trước lần red đầu tiên bằng `change_session.py run`; green dùng
   output khác. Helper không thay protected snapshots hoặc semantic validators.
6. Implement hẹp trong `finaltool`, chạy focused + full relevant regression,
   Java replay, branch replay và boundary checks; giữ mọi run lỗi/repair riêng.
7. Cập nhật một change report mới với actual outcomes; không tự đóng M2 hoặc
   chuyển M3.

## 7. Tài liệu/evidence cần giữ

- Approval/scope: `FINAL_APPROVAL.md`, `IMPLEMENTATION_PLAN.md`,
  `ACCEPTANCE_CRITERIA.md`.
- Architecture/profile: `PROPOSED_ARCHITECTURE.md`,
  `JAVA_SEMANTICS_PROFILE.md`, `TOOLCHAIN.md`.
- Baseline/audit: `CORPUS_MANIFEST.md`, `ROOT_CAUSE_REPORT.md`,
  `CRASH_DEEPDIVE.md`, `SPIKE_REPORT.md`.
- Milestone: `acceptance/M0_CLOSURE.md`, `acceptance/M1_REPORT.md`.
- M2 change/evidence ledger: mọi `acceptance/M2_*_CHANGE.md`.
- Raw artifacts: toàn bộ `corpus/`, `spike-results/`, `acceptance/runs/` và
  oracle bundles. Không xóa, sửa hoặc tái sử dụng output path cũ.

Bổ sung 04/10/2026: [Báo cáo experienceData — đã xử lý đủ manifest và một lượt đánh giá cuối](/Users/hahoangloc/Working/ConcolicTool/acceptance/EXPERIENCE_DATA_RUN_REPORT_20261003_01.md). Evidence local bounded; chưa nghiệm thu milestone hoặc M4/M6/M7.
