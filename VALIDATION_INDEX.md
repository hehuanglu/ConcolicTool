# JCAT validation index

**Evidence giữ lại từ 30/11/2026.** Xem [danh mục và kết quả dọn](acceptance/EVIDENCE_RETENTION_20261130.md) trước khi mở raw links bên dưới. Các báo cáo theo thời điểm chạy còn ghi đường dẫn của artifact đã xóa. Validator cần những artifact đó có thể báo thiếu, kể cả khi báo cáo lịch sử từng ghi pass.

Các lượt kiểm định tiếp theo áp dụng [quy trình evidence tinh gọn](acceptance/EVIDENCE_LEAN_POLICY_20261130.md) và acceptance gates hiện hành.

Hiện trạng M3-NL contexts, 05/10/2026: [current state](acceptance/status/m3-nl-current.json) và [integrated contexts report](acceptance/M3_NL_CONTEXTS_CHANGE_20261005.md). Chín integral-array updates và hai bounded String concat contexts đã triển khai; exact-source full unfiltered JUnit254/0/0/0. Required profiles584 và contexts44 attempts đều captured, gate BLOCKED; six contexts còn bound-limited, P4/DGN-1 PARTIAL, P6 design-only. List paused/tests nguyên vẹn; không freeze/campaign/closure label hoặc milestone upgrade. Các mục sau giữ lịch sử.

Hiện trạng M3-NL sau continuation P6–P7, 04/10/2026: [current state](acceptance/status/m3-nl-current.json) và [P6–P7 report](acceptance/M3_NL_P6_P7_CHANGE_20261004.md). Full unfiltered JUnit246/0/0/0; exact-build full profiles584 jobs/292 repeat pairs và checker successor đạt. Split compilation prototype bị loại vì chậm hơn; d110 repeat vẫn SYS-003.11 context candidates đã review IN_SCOPE nhưng implementation MISSING; DGN-1 PARTIAL. Không freeze/campaign, mọi closure label PENDING; build eligible cũ vẫn historical. Các mục sau giữ làm lịch sử.

Hiện trạng M3-NL sau P3–P5, 04/10/2026: [current state](acceptance/status/m3-nl-current.json) và [P3–P5 change report](acceptance/M3_NL_P3_P5_CHANGE_20261004.md) là điểm tiếp tục. Final focused 63/0/0/0; d064 typed observations và defect nullable String/Object đã sửa. DGN-1 còn PARTIAL; d110 còn SYS-003 resource budget, d133 hai modes hợp lệ. Full integrated gates ở P7; build eligible cũ chỉ là historical vì product source đã đổi. Không ghi M3/data/coverage closure.

Giai đoạn P0–P2 ngày 04/10/2026 (lịch sử): [current state](acceptance/status/m3-nl-current.json) và [P0–P2 change report](acceptance/M3_NL_P0_P2_CHANGE_20261004.md) là điểm tiếp tục. Ledger đủ 272 declarations: 52 IN_SCOPE, 11 context candidates còn chặn P7; P2 sửa checker CRLF/UTF-16 và revalidate evidence bằng outputs mới. Không có fresh Java run hoặc milestone acceptance; M3 full vẫn pending List. Các checkpoint bên dưới giữ như lịch sử.

Tiếp tục wbm-v1 ngày 03/10 — **báo cáo authoritative hiện hành**: [Bounded Integer–Boolean–Character–integral Math closure](/Users/hahoangloc/Working/ConcolicTool/acceptance/INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md). Đã triển khai shared typed wrappers, 27 exact API signatures, shared boxing/unboxing contexts và sửa tối thiểu List ternary + singleton-null materialization. Build cuối `final-full-v3` chạy full JUnit không filter **228/0/0/0**, domain/boundary/toolchain checks qua. Từ đúng build này: M2 **176+84**, reference/String/array **154**, wrapper/Math **138** lượt; **1696 inputs, 1722 SAT, 3582 UNSAT, 0 UNKNOWN/ERROR**, 276 repeat pairs không khác; validators và corruption controls qua, không goal thiếu disposition. 654.339 protected files giữ nguyên; chỉ thêm snapshot references mới 8 files. Identity input/alias và caches đã chứng minh được hỗ trợ; derived Integer/Character ngoài cache và các context ngoài matrix vẫn guard/unsupported. Raw oracle vẫn PARTIAL và bound goals còn giữ nguyên; không ghi milestone acceptance, M3 complete, M4 handoff hoặc M6 five-run determinism. Các đoạn dưới là lịch sử trước checkpoint này.

Tiếp tục ngày 03/10 — **báo cáo hiện hành**: [Reference–String–1D integral-array change/closure](/Users/hahoangloc/Working/ConcolicTool/acceptance/REFERENCE_STRING_ARRAY_CLOSURE_20261003.md). Đã sửa replay dùng post-state làm input, bổ sung oracle pre/post-state và alias độc lập cho Java gốc/instrumented, và sửa term độ dài mảng khi seed có alias. Full JUnit **210 tests, 1 failure + 1 error, 0 skipped**, đều ở List đang paused. Từ đúng build cuối đã chạy đầy đủ checkpoint **154 lượt/684 inputs**, M2 primitive **176 lượt/446 inputs** và supplements **84 lượt/164 inputs**; CFG/stage/producer/golden/repeat/corruption validators PASS, không còn goal thiếu disposition. Đây là diagnostic evidence từ build chưa eligible vì List; raw oracle vẫn PARTIAL, checkpoint/M3 chưa complete, không có acceptance/M4 handoff. Protected snapshot 425.615 file trước/sau UNCHANGED. Báo cáo có hashes, raw links, matrix và task dependency List tối thiểu. Các mục sau là lịch sử.

Tiếp tục ngày 30/09: [Reference → String → Array focused change](acceptance/M3_REFERENCE_STRING_ARRAY_CHANGE_20260930.md) đưa typed `RefValue/ObjectId`/heap, `StringTerm` với product `Seq<BV16>` adapter và 1D `byte[]`/`short[]`/`char[]`/`long[]` vào domain. Red baseline, 22 focused green, 46 neighbor green, initializer typed replay, negative controls, Java trace/model/graph và selected CLI String 6 methods/28 inputs, integral 10 methods/40 inputs, `int[]` neighbor 12 methods/51 inputs đã được lưu. Ba selected repeats khớp inventory; protected snapshots `UNCHANGED`; oracle vẫn `PARTIAL`. [Blocker full JUnit của List](acceptance/M3_FULL_JUNIT_LIST_BLOCKER_20260930.md) cô lập lỗi conditional promotion của `Integer` reference thành ID thay vì unbox payload; mã List/boxed chưa sửa và full gate chưa chạy. Checkpoint/A05/A06 vẫn `PARTIAL`.

Tiếp tục ngày 29/09: [String selected continuation](acceptance/M3_STRING_SELECTED_CONTINUATION_20260929.md) cô lập hai String solver/replay tests, chạy sáu String methods hai fresh-process runs (27 replays/run, 53 queries/run; repeat artifacts identical) và negative oracle control. Đây là evidence cho encoding vector hiện có, không phải `Seq<BV16>` product backend hay full checkpoint pass. Full build 166 JUnit còn 1 List failure và 1 mixed String/List replay error; full M2 CLI và full String/array checkpoint profile chưa chạy từ build xanh. Protected snapshots 8/8 unchanged; checkpoint vẫn PARTIAL. `List<Integer>` không được sửa trong lượt này.

Điểm tiếp tục M3 hiện tại: [checkpoint reference–String–array trước List](acceptance/M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md). [Lát cắt `int[]` và raw gates](acceptance/M3_INT_ARRAY_CHANGE_20260928.md) có Java 11 oracle, red/green, symbolic `Select`/`Store`, alias, hai fresh-process CLI profiles và stage/CFG checks; checkpoint vẫn `PARTIAL` vì full JUnit còn 1 List failure + 1 String/List solver replay error đã tái hiện trên red build trước sửa array, và full M2/M3 checkpoint profile chưa đạt. String `length` có nhánh interpreter vector hiện hành, nhưng backend `StringTerm`/`Seq<BV16>` sản phẩm chưa bắt đầu. [Lát cắt reference codec và String probe](acceptance/M3_REF_CODEC_PROBE_PROGRESS_20260928.md) có focused graph/codec, input identity, Java original replay và Z3 encoding probe trên output/snapshots mới; vẫn `PARTIAL`, chưa chọn backend sản phẩm. `List<Integer>` vẫn là gate M3 nhưng tạm dừng trong lượt này. Saved M3 oracle compile/run thành công và baseline String `UNSUPPORTED`; focused draft/capture không chứng nhận M3 closure.

Kế hoạch String M3 (chưa là validation pass): [M3_STRING_SEQUENCE_PLAN_20260928.md](acceptance/M3_STRING_SEQUENCE_PLAN_20260928.md); căn cứ và giới hạn legacy/Z3: [STRING_SYMBOLIC_ARCHITECTURE_PROPOSAL_20260928.md](STRING_SYMBOLIC_ARCHITECTURE_PROPOSAL_20260928.md). Không suy coverage hoặc semantic pass từ kế hoạch.

Kế hoạch Array M3 (chưa là validation pass): [M3_ARRAY_PLAN_20260928.md](acceptance/M3_ARRAY_PLAN_20260928.md); phân tích legacy/JCAT/JLS: [ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md](ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md). Mảng nhiều chiều là candidate mở rộng scope, không ghi thành M3 pass.

Hợp đồng reference dùng chung String/Array M3 (chưa triển khai/kiểm định): [M3_REFERENCE_PLAN_20260928.md](acceptance/M3_REFERENCE_PLAN_20260928.md). Không suy alias/identity pass từ plan hoặc hash artifacts.

Định hướng wrapper M3 (chưa là validation pass): [M3_WRAPPER_PLAN_20260928.md](acceptance/M3_WRAPPER_PLAN_20260928.md). `Integer`/List null-unboxing thuộc M3; các wrapper khác và boxed identity mở rộng không tự thành capability.

**Hiện tại — M2_TECHNICAL_GATES_READY, 27/09/2026:**
[kết quả đóng gate kỹ thuật](acceptance/M2_CLOSURE_RESULTS_20260927.md).
A03/A04/primitive A05 đủ điều kiện đóng trong primitive profile đã kiểm định:
143 JUnit, 176+84 CLI, 638+638 replays, 130 repeat pairs không khác;
88/88 pinned configs có golden, mọi goal thiếu có disposition. Bảy protected
targets/22 runtime hashes/cache nguyên bytes. Raw reports vẫn INCOMPLETE/PARTIAL;
không tự ghi user milestone signoff. Các checkpoint bên dưới là lịch sử.

M2 CFG labels/basic-for initializer:
[M2_LABELS_INITIALIZERS_CHANGE.md](acceptance/M2_LABELS_INITIALIZERS_CHANGE.md),
[technical decisions theo ủy quyền](acceptance/M2_CFG_DECISIONS_20260927.md).
115 JUnit, full 176 CLI + 28 supplement, 486+486 replays; 102 pairs/7.060
canonical files không khác. 7 snapshots/22 runtime hashes khớp; source changes
đúng ba files. Full coverage PARTIAL 46, supplement PARTIAL 8; M2 INCOMPLETE.

M2 A03 value/trace: [M2_A03_VALUE_CHANGE.md](acceptance/M2_A03_VALUE_CHANGE.md),
[candidate v3 review](acceptance/profiles/M2_A03_CANDIDATE_V3_REVIEW.md).
27 nhóm/49 configs, còn 39 configs chưa golden. 39 checker controls, 32 fresh
CLI, 76+76 replays; candidate pending review, full matrix vẫn 46 PARTIAL.
Không nâng % maturity từ catalog coverage; M2 INCOMPLETE.

Audit tiến trình M2 sau candidate v2:
[M2_PROGRESS_AUDIT_20260927.md](acceptance/M2_PROGRESS_AUDIT_20260927.md).
Ước tính deliverable maturity khoảng 65% (60–70), không là acceptance/effort
metric; A03/A04/primitive A05 vẫn mở. Audit chỉ đọc saved evidence và chạy Python
checks, không rerun engine.

M2 A03 expansion: [M2_A03_EXPANSION_CHANGE.md](acceptance/M2_A03_EXPANSION_CHANGE.md),
[candidate v2](acceptance/profiles/m2-a03-candidate-v2.json). 17 nhóm/33 configs;
checker bác vacuous trace-order và ambiguous source anchors. 28 fresh CLI và
68+68 replays; candidate chưa review, full matrix vẫn 46 PARTIAL/M2 INCOMPLETE.

M2 A03 candidate/profile: [M2_A03_PROFILE_CHANGE.md](acceptance/M2_A03_PROFILE_CHANGE.md),
[candidate v1](acceptance/profiles/m2-a03-candidate-v1.json). Có source-anchored
golden subset và inventory từng goal; không phải oracle/gate đã phê duyệt.

Workflow M2 hiện tại: [M2_WORKFLOW.md](acceptance/M2_WORKFLOW.md). Review thao tác,
timing và cải tiến ngày 27/09: [M2_WORKFLOW_REVIEW_20260927.md](acceptance/M2_WORKFLOW_REVIEW_20260927.md).
Các checkpoint ngày cũ bên dưới là lịch sử; inventory workflow không chứng nhận semantics.

## Mục tiêu kiểm định

Đây là điểm bắt đầu để kiểm định audit, corpus, crash deep dive và spike mà không trộn baseline với kết quả thử nghiệm.

## Điểm bắt đầu hiện tại — 06/09/2026

[Handoff tiếp tục M2](M2_CONTEXT_HANDOFF.md) tổng hợp trạng thái code, quyết định
enhanced-for/nested-expression/memory, evidence gần nhất và lát cắt kế tiếp.
Các báo cáo change M2 bên dưới vẫn là ledger chi tiết; không dùng số tests làm
phần trăm hoàn thành.

## Tiến độ triển khai mới nhất

[M2 bounded-attempt emission tại producer](acceptance/M2_EMISSION_CHANGE.md):
giữ bounded prefix/provenance trước candidate kế tiếp, kể cả khi exploration
không trả về do failure/cancel. Red/green và validation của lát cắt được ghi
trong change report; M2 vẫn chưa đóng gate. Báo cáo queue dưới đây là nền trước
lượt emission.

Validation emission: 109 tests, 176 CLI runs, 446 cặp replays; 6.254 canonical
file pairs giống nhau, source/build và 6 snapshots khớp. 20 synthetic
failure/cancel controls và 22 corruption-check verdicts đúng; vẫn 46 coverage
PARTIAL, M2 INCOMPLETE.

[M2 bounded queue/provenance và path budget](acceptance/M2_QUEUE_CHANGE.md):
tiếp tục candidate sau path chạm bound, giữ evidence CFG prefix và stage NOT_RUN,
đếm bounded attempts trong path budget. Red/green và validation cuối được ghi
trong báo cáo: 104 tests, 176 CLI runs, 446 cặp replays, 6.254 canonical file
pairs giống nhau; 46 coverage PARTIAL. M2 vẫn chưa đóng gate. Đây là nền trước
lượt emission phía trên.

[M2 conditions/selectors và control contract v2](acceptance/M2_CONDITIONS_CHANGE.md):
recursive consumer CFG, original-source mapping, strict runtime control trace,
MC/DC evaluation ordinals và missing coverage goals. Có red/green và matrix
primitive mở rộng; gate M2 chưa đóng. Báo cáo bounded queue ở trên tiếp tục từ đây.

[Checkpoint Level A 08/09/2026](acceptance/LEVEL_A_PROGRESS_20260908.md): sửa
return/compound assignment, ternary promotion, division order và bác trace model
thiếu event. 92 tests, 24 CLI runs, 56 cặp original/instrumented replays đạt;
708 cặp canonical files giống nhau. M2 vẫn INCOMPLETE, M3–M5 chưa triển khai.
Các báo cáo bên dưới là lịch sử, không mô tả đầy đủ nested lowering hiện tại.

[M2_LABELED_CFG_CHANGE.md](acceptance/M2_LABELED_CFG_CHANGE.md): CFG nay phân
biệt label khai báo và target label, nối đúng outer `continue` và labeled block
`break`. Run cuối có 84 tests, 104 CLI runs, 262 Java gốc + 262 instrumented
replays và 2.776 cặp canonical files giống nhau. Enhanced-for và nested
expression CFG còn thiếu; oracle PARTIAL, M2 INCOMPLETE.

[M2_LOOP_CFG_CHANGE.md](acceptance/M2_LOOP_CFG_CHANGE.md): `while`, `do-while`
và basic `for` nay là CFG thực thi có back/continue/break edges; `for continue`
đi qua update và bound 3 trả PARTIAL rõ ràng. Run cuối có 83 tests, 96 CLI runs,
250 Java gốc + 250 instrumented replays và 2.572 cặp canonical files giống nhau.
Enhanced-for và nested expression CFG còn thiếu; labeled controls đã được bổ
sung ở báo cáo mới hơn phía trên. Oracle PARTIAL, M2 INCOMPLETE.

[M2_EXPRESSION_CFG_CHANGE.md](acceptance/M2_EXPRESSION_CFG_CHANGE.md): ternary
ở return và ternary/logical RHS trực tiếp của assignment/initializer nay là CFG
decision thực thi được, giữ short-circuit/side effects qua Java replay. Run cuối
có 81 tests, 84 CLI runs và 2.236 cặp canonical files giống nhau. Nested control
expression vẫn chưa hạ; loop CFG cơ bản đã được bổ sung ở báo cáo mới hơn phía
trên. Oracle PARTIAL, M2 INCOMPLETE.

[M2_CFG_THROW_CHANGE.md](acceptance/M2_CFG_THROW_CHANGE.md): CFG hiện có cạnh
`THROW` và exceptional exit riêng cho divide/remainder exception trong các
expression đã hỗ trợ. 79 tests và 84 CLI runs đạt; validator đọc lại 84 CFG và
bác THROW target bị sửa giả. Đây mới là exceptional flow ở biên statement,
chưa phải CFG biểu thức đầy đủ; oracle vẫn PARTIAL và M2 vẫn INCOMPLETE.

[M2_MCDC_CHANGE.md](acceptance/M2_MCDC_CHANGE.md): thêm nhóm quyết định và cặp
chứng minh masking MC/DC quan sát được cho điều kiện short-circuit trong `if`.
Hai đường kết quả đúng/sai được giữ riêng dù sau đó nhập lại cùng một lệnh.
Kết quả cuối: **78 tests, 84 CLI runs, 238 Java gốc + 238 instrumented replays**;
42 cặp cấu hình chạy hai lần cho 2.242 file canonical giống nhau. Validator đọc
lại đủ 84 run và bác ba dạng evidence bị sửa giả. Đây chưa phải chứng minh
infeasible, unique-cause MC/DC hoặc CFG biểu thức đầy đủ; M2 vẫn chưa hoàn thành.

[M2_CFG_CHANGE.md](acceptance/M2_CFG_CHANGE.md): tiếp tục theo yêu cầu CFG
BRANCH/MCDC riêng và switch/default đúng Java; object/null tạm hoãn. Có CFG
thực thi cấp lệnh, cạnh chọn case riêng với fall-through; chưa phải CFG đầy đủ
của mọi biểu thức hoặc chứng nhận cặp MC/DC. Báo cáo HTML phía trên là ảnh chụp
hiện trạng trước lượt CFG này, không phải mô tả source mới nhất.
Kết quả: **74 tests, 80 CLI runs, 222 Java gốc + 222 instrumented replays đạt**;
2.054 cặp artifacts được chọn giống nhau, bốn baseline không đổi. Logs lỗi và
repair được giữ; đây là lịch sử trước cập nhật MC/DC bên trên. M2 chưa hoàn thành.

[M2_TRACE_CHANGE.md](acceptance/M2_TRACE_CHANGE.md): đo if/ternary/short-circuit trên bản sao Java và đối chiếu với mô hình; **60 tests, 102 lượt replay Java gốc + 102 lượt instrumented đạt**. 48 báo cáo khớp artifact; 939 cặp file được chọn giống nhau. Giữ lỗi đếm sự kiện trong test và bằng chứng sửa. M2 vẫn thiếu CFG đầy đủ, phần trace còn lại và full evidence contract; chưa chuyển M3. Những số liệu dưới đây là lịch sử.

[M2_STAGES_CHANGE.md](acceptance/M2_STAGES_CHANGE.md): thêm báo cáo từng bước và nguồn sinh đầu vào. Run `m2-stages-green-5` đạt **53 tests + 88 lượt Java replay**, 40 báo cáo khớp artifact và hai tình huống lỗi được ghi nhận đúng. Các run lỗi/timeout trước đó được giữ nguyên, không xóa khỏi lịch sử. M2 vẫn chưa hoàn thành vì thiếu CFG/trace nhánh độc lập và evidence contract đầy đủ; chưa chuyển M3. Số 45/88 bên dưới thuộc revision long trước.

[M2_LONG_CHANGE.md](acceptance/M2_LONG_CHANGE.md): thêm long/mixed integral casts, **45 tests + 88 lượt Java replay đạt**; có red/green evidence và baseline không đổi. M2 còn CFG/branch trace độc lập cùng stage contract đầy đủ, chưa chuyển M3. Các mục sau là lịch sử các lượt trước.

[M2_STORAGE_CHANGE.md](acceptance/M2_STORAGE_CHANGE.md): biến/tham số/kết quả byte/short/char, **37 tests + 66 lượt Java replay đạt**; giữ trước/sau sửa và kiểm tra baseline không đổi. Long, CFG/trace độc lập và full stage contracts vẫn còn; chưa qua gate M2. Các số casts/M1 dưới đây là lịch sử các lượt trước.

Cập nhật casts: [M2_CAST_CHANGE.md](acceptance/M2_CAST_CHANGE.md) — thêm biểu thức chuyển kiểu byte/short/char, **32 tests + 42 lượt replay Java gốc đạt**; giữ trước/sau sửa. Chưa có storage kiểu hẹp, long hoặc coverage trace độc lập; M2 vẫn chưa qua gate. Số 27/26 dưới đây thuộc lượt trước.

[M0_CLOSURE.md](acceptance/M0_CLOSURE.md): ba quyết định đã được duyệt, giữ bound 3 + PARTIAL và Mockito theo hợp đồng. [M1_REPORT.md](acceptance/M1_REPORT.md): frontend/contract skeleton trong finaltool; 15 tests đạt. **M2 chưa hoàn thành**; trạng thái tổng hợp và điểm tiếp tục nằm trong [M2_CONTEXT_HANDOFF.md](M2_CONTEXT_HANDOFF.md).

## Thứ tự đọc đề xuất

### Phê duyệt cuối — revision 2026-09-03

1. [FINAL_APPROVAL.md](FINAL_APPROVAL.md) — đọc trước: phạm vi v1, 17 quyết định đề xuất và mẫu phê duyệt.
2. [PROPOSED_ARCHITECTURE.md](PROPOSED_ARCHITECTURE.md) — ownership/IR/contracts đã chỉnh sau rà soát.
3. [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) — M0–M7, dependencies, exit gates, rollback.
4. [ACCEPTANCE_CRITERIA.md](ACCEPTANCE_CRITERIA.md) — A01–A12 và bằng chứng phải có.

**Mức A đã được phê duyệt**, D01–D17 và M0–M5, bằng lời user nguyên văn tại log dòng 1047 (xem ledger). Mức B/M6–M7 chưa xin duyệt. Phê duyệt không đồng nghĩa milestone đã đạt.

### Cache và hướng dẫn trước khi lập plan chi tiết

- [AGENTS.md](AGENTS.md): hướng dẫn toàn repository, approval/evidence gates.
- [JAVA_SEMANTICS_PROFILE.md](JAVA_SEMANTICS_PROFILE.md): mapping chuẩn Java 11, scope/bounds và các chi tiết cần chốt.
- [TOOLCHAIN.md](TOOLCHAIN.md): môi trường quan sát được, native-path gaps và runbook.
- [Reference cache](references/README.md): 15 nguồn pin version/hash, hướng dẫn verify/refresh.

### Khi cần đối chiếu bằng chứng

1. `CORPUS_MANIFEST.md` — baseline bất biến và nhãn trước sửa.
2. `ROOT_CAUSE_REPORT.md` — RC-1 đến RC-11 và mức bằng chứng.
3. `CRASH_DEEPDIVE.md` — chuỗi nhân quả của bốn crash mục tiêu.
4. `SPIKE_REPORT.md` — before/after và giới hạn kết luận.
5. `PROPOSED_ARCHITECTURE.md` — kiến trúc đích và migration plan.
6. `KNOWLEDGE_EXTRACTED.md` — semantics/heuristics cần bảo toàn.
7. `REVIEW_QUESTIONS.md` — quyết định cần người kiểm định trả lời.

## Phân vùng bằng chứng

- `corpus/`: input, runner và artifacts baseline; không ghi đè khi đánh giá spike.
- `spike-results/`: bằng chứng rerun sau ba thay đổi spike.
- `CORPUS_MANIFEST.md`: nhãn baseline, không tự động đổi sau spike.
- `SPIKE_REPORT.md`: diễn giải experimental; `success*` không phải semantic correctness.

## Checklist kiểm định nhanh

- Xác nhận branch `codex/spike-validate` và chỉ ba vùng engine thuộc scope spike.
- Build `original-tool/core-engine/cfg` phải thành công.
- Đối chiếu raw log của bốn target cases với `SPIKE_REPORT.md`.
- Kiểm tra 17 cases có artifact riêng và baseline không bị rerun ghi đè.
- Đọc riêng các gate process, solver, materialization, compile/run và semantic oracle; không dùng 13/4 như correctness score.
- Xác nhận hai determinism runs có driver giống hệt nhưng result/trace khác.
- Kiểm tra quyền Mức A trong `FINAL_APPROVAL.md`; không xin duyệt lại D01–D17 hoặc suy ra quyền Mức B.

## Trạng thái hiện tại

- Baseline 8 crash giảm còn 4 crash process-level trong phạm vi spike; không thấy regression crash mới.
- Hai String cases đạt clean target outcome.
- Enhanced-for hết crash mục tiêu nhưng canonical array reporting vẫn thiếu.
- List dispatch đã sửa, materialization chưa đúng.
- Determinism, mock generation, logical assignment generation và nested-source relocation vẫn lỗi.
- Heap/alias, overflow, path completeness, concurrency và service E2E chưa có oracle đủ mạnh.

## Lưu ý chất lượng bằng chứng sau rà soát

Cải tiến M2 preflight/draft capture: xem
[M2_WORKFLOW_CAPTURE_20260927.md](acceptance/M2_WORKFLOW_CAPTURE_20260927.md).
Synthetic controls chỉ kiểm tra helper; không thay gate A03/A04/A05.

17 status files là kết quả lưu từ ngày 02/09, không phải rerun ngày 03/09. Runner dùng marker để phân loại; `success` không bảo đảm không có caught exception. Shared driver/trace paths không chứng minh freshness sau lỗi sớm. Run logs determinism có extension `.log` nên cần đưa vào evidence bundle một cách có chủ đích dù Git ignore. Các giới hạn này được xử lý ở M0/A01, không chỉnh sửa artifact baseline để che thiếu sót.

Bổ sung 04/10/2026: [Báo cáo experienceData — đã xử lý đủ manifest và một lượt đánh giá cuối](/Users/hahoangloc/Working/ConcolicTool/acceptance/EXPERIENCE_DATA_RUN_REPORT_20261003_01.md). Evidence local bounded; chưa nghiệm thu milestone hoặc M4/M6/M7.

Bổ sung 05/10/2026: [M3-NL correctness-first revision](acceptance/M3_NL_CORRECTNESS_CHANGE_20261005.md).
Checker SMT/typed heap/same-input Java/selected CFG linkage đã tích hợp; giữ272
declarations/63 IN_SCOPE, bounds delta chỉ candidate. Full gate BLOCKED, DGN-1
PARTIAL, preservation VIOLATION được pin riêng; không freeze/campaign/acceptance.

## M3-NL reviewed bounds revision2026-10-06

Authoritative report: [M3_NL_BOUNDS_CHANGE_20261006.md](acceptance/M3_NL_BOUNDS_CHANGE_20261006.md). Current status: [m3-nl-current.json](acceptance/status/m3-nl-current.json). Contract and handoff: [m3-nl-bounds-20261005-01](acceptance/runs/m3-nl-bounds-20261005-01/handoff-final.json). Full unfiltered JUnit267 and configured profile gate pass; context/resource/repeat/DGN/integrity prerequisites remain blocked. No freeze/campaign/closure acceptance. The [historical integrity finding](acceptance/runs/m3-nl-bounds-20261005-01/integrity-final-observed.json) and stage verdicts remain available.


Bổ sung 08/10/2026: [Default exploration 120s và frontend concrete values/CFG zoom](acceptance/FRONTEND_BUDGET_CHANGE_20261008.md). Full unfiltered JUnit 281 và 37 configured checks đạt (584 profiles). 44 contexts exit 0/integrity hợp lệ; integrated context gate vẫn BLOCKED do partial/time limits, 3 UNKNOWN và repeat discrepancies. Protected snapshot UNCHANGED; List paused, không nâng closure labels.

Bổ sung triển khai đang kiểm định 08/10/2026: [legacy-coverage-directed](acceptance/LEGACY_COVERAGE_DIRECTED_CHANGE_20261008.md). Giữ prefix-negation mặc định; full gates và benchmark có output mới, chưa claim acceptance.
