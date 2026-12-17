# Audit tiến trình M2 — sau A03 candidate v2

**Kết luận: M2 khoảng 65% về mức hoàn thiện deliverables, khoảng đánh giá
60–70%; trạng thái nghiệm thu vẫn INCOMPLETE, cả 3 gate còn mở.** Đây là ước tính
quản trị dựa trên source/evidence, không phải % effort đã tiêu, % Java correctness
hoặc cam kết rằng phần còn lại chỉ tốn 35% thời gian. Chưa có effort baseline
để tính một phần trăm tiến độ đo được hoặc ETA đáng tin.

Phạm vi chỉ primitive M2. Không đưa String/array/List/heap/calls/service,
enhanced-for đã hoãn và các deliverables M3–M7 vào mẫu số. Quyền Mức A không
được coi là acceptance sign-off.

## Phương pháp và evidence đã audit

Audit đọc source hiện tại, required documents, báo cáo emission/conditions/A03
v2 và audit cũ; kiểm tra source/POM với tested build. Chạy lại **10 Python
checks**: full A03, CFG, stage, repeat và 6 preservation checks. Không chạy
Java/JUnit/Maven/legacy runner, không sửa engine/oracle/evidence cũ.

[Session](runs/m2-progress-audit-20260927/summary.json) giữ checker commands,
stdout/stderr/exit, dirty patch/status, revision, hashes và capture.
[Source match](runs/m2-progress-audit-20260927/source-match.json) xác nhận source
hiện tại khớp tested build emission; HEAD riêng không đại diện dirty worktree.
[Workflow inventory](runs/m2-progress-audit-20260927/workflow-inventory.json)
đọc receipts/reports/logs của ba run directories được chọn: emission build,
full emission profile và fresh A03 expansion. Không cộng copied JUnit hoặc
overlapping receipts thành tổng công sức/thời gian dự án.

Collector lần đầu dùng sai đường dẫn schema `process` thay vì `stages.process`:
[failure](runs/m2-progress-audit-20260927/capture/process/stderr.txt). Khi đó 10
checker receipts đã đạt; lỗi thuộc collector, không thuộc engine. Bản sửa chỉ
thu thập counts, kiểm tra identity checker/profile không đổi và tái sử dụng
receipts hợp lệ. [Final capture](runs/m2-progress-audit-20260927/collection-final/phase.json)
đạt, không overwrite evidence thất bại hoặc rerun engine.

## Kết quả đối chiếu

[Counts trực tiếp](runs/m2-progress-audit-20260927/counts.json):

| Chỉ số | Hiện trạng |
|---|---:|
| JUnit trong tested build đã lưu | 109, không failures/errors/skipped |
| Full CLI matrix đã lưu | 176/176 process outcomes đạt |
| Java original / instrumented replay | 446 / 446 |
| Repeat pairs / canonical file pairs | 88 / 6.254, zero differences |
| Candidate golden | 17 nhóm, 33/88 configs; 55 chưa golden |
| Coverage configs PASS / PARTIAL | 65 / 23; mỗi config hai repeats |
| Missing edges | 39: 29 no witness, 8 bound frontier, 2 constant exclusions |
| Missing MC/DC conditions | 24 chưa có masking pair quan sát được |
| Overall oracle report | PARTIAL ở 176/176 runs |

Solver PASS ở 166 runs, NOT_RUN ở 10; process/materialization/driver PASS ở
176. NOT_RUN không trở thành solver pass. Oracle PARTIAL không có nghĩa 446
concrete replays thất bại. Coverage 65/88 ≈ 73,9% và golden 33/88 = 37,5% là
hai inventory ratios, **không phải % hoàn thành M2**. No witness/bound không
chứng minh infeasible; 23 PARTIAL configs không đồng nghĩa 23 product bugs.

F1 của audit trước — bounded evidence có thể mất sau failure — đã có producer
emission và failure/cancel controls trong [emission report](M2_EMISSION_CHANGE.md).
Không dùng finding F1 cũ làm backlog chưa xử lý. Những đoạn handoff lịch sử
root-only lowering cũng không đại diện source hiện tại.

Candidate v2 vẫn chưa review và chỉ kiểm một số structural constraints, chưa
full graph equivalence. Trace-order contract mới chỉ SINGLE_EVALUATION;
loop-order pairing và boolean-value/divisor runtime events còn thiếu.
Candidate presence không chứng minh mọi construct/composition đã đúng.

## Cách tính 65%

Trọng số dưới đây là **mô hình đánh giá mới của audit**, không phải trọng số
acceptance đã được người dùng duyệt. Maturity thể hiện kết hợp implementation
và evidence: 0 chưa có, 25 khởi đầu, 50 có implementation/evidence một phần,
75 có regression rộng, 90 gần đủ contract, 100 đã đóng requirement trong scope.
Các điểm trung gian là nhận định kỹ thuật, không là tỷ lệ checklist đo được.

| Deliverable | Trọng số | Maturity ước tính | Căn cứ |
|---|---:|---:|---|
| Primitive execution/numeric core | 30% | 85% | Types/casts/promotion/overflow/shifts/division có replay; composition matrix còn thiếu |
| Executable CFG/control trace | 20% | 85% | Recursive lowering, switch/loops/labeled/exceptional flow và NodeId replay đã có |
| A03 golden/coverage disposition | 15% | 40% | 33/88 candidate configs, 23 PARTIAL configs, review/trace contracts còn mở |
| Native lifecycle | 10% | 40% | Cancel/close code và sequential controls; chưa chứng minh native in-flight cancel/closure |
| Primitive codec/producer bundle | 15% | 35% | Typed source literals/stage report có; runtime/source/JSON round-trip và full bundle thiếu |
| Final regression/review closure | 10% | 60% | Full saved regression/repeats có; acceptance review và final gate package chưa xong |

[Model](runs/m2-progress-audit-20260927/progress-model.json) cho weighted maturity
63,75, làm tròn thành **khoảng 65%**. Khoảng 60–70 phản ánh uncertainty của
đánh giá, không là confidence interval thống kê. Không dùng model này để tự
đánh dấu acceptance PASS. Milestone đạt khi requirements thật được đóng,
không khi score vượt một ngưỡng tùy chọn.

## Gate còn mở và hướng tập trung

| Gate | Kết luận | Việc chặn closure |
|---|---|---|
| A03 primitive | PARTIAL, runtime đã tiến xa | Golden/profile độc lập đầy đủ, trace scope, missing-goal disposition và review |
| A04 primitive | PARTIAL | Numeric composition matrix, native in-flight cancel/error/closure evidence |
| Primitive A05 | PARTIAL | Typed codec round-trip và producer-owned versioned bundle |

**Ưu tiên 1 — Một gói đóng A03 có ranh giới rõ.** Bổ sung golden cho
`logical-assignment`, ternary return, sáu nested-evaluation methods ở BRANCH/MCDC,
side-effect/negation/incomplete decisions. Catalog phải chỉ rõ evaluation order,
selected/skipped paths, exceptional flow và derived source roles; có negative
controls cho kết quả bằng nhau nhưng trace sai. Hoàn thiện loop evaluation-order
contract và scope boolean-value/divisor. Gom expectations thành gói review
concrete, không yêu cầu duyệt lại quyền M0–M5.

Exit: từng primitive requirement được map tới reviewed golden/trace hoặc gap
explicit; cả 23 PARTIAL configs có witness/proof hoặc disposition được review.
Không xóa khó goals, đổi MC/DC policy hoặc suy infeasible từ queue rỗng.
55 configs chưa golden không nhất thiết là 55 tasks độc lập: dùng nhóm semantic
construct để bao quát cả modes và numeric families có liên quan.

**Ưu tiên 2 — Đưa native lifecycle lên thành reproducer thực.** Chứng minh
cancellation xảy ra khi native solve đang chạy, phân biệt UNKNOWN/CANCELLED,
đóng context trên success/error/cancel, giữ receipts và resource evidence.
Test cancel trước solve hoặc cooperative cancel giữa candidates không thay
requirement này. Đối chiếu numeric matrix theo type × operator × boundaries ×
composition/effects, dùng Java replay và wrong-candidate controls.

Exit: in-flight cancel/closure có evidence thật, numeric gaps có verdict cụ thể;
không lấy code `context.close()` hoặc tổng test count làm lifecycle proof.

**Ưu tiên 3 — Primitive A05 như một hợp đồng sản phẩm.** Chuẩn hóa declared Java
type và carrier bits xuyên runtime/source/JSON; round-trip boolean/byte/short/
char/int/long ở boundaries, reject invalid/missing/unsupported values rõ ràng.
Producer emit versioned bundle với source/config/oracle/toolchain hashes,
artifact ownership và stage verdicts ngay khi sản sinh; kiểm failure/cancel,
missing/corrupted/unsupported-schema controls.

Exit: emitted Java compile/run và decoded canonical value khớp domain value;
checker bác bundle thiếu/sai. `values.txt` và `run-status.json` hiện tại chưa
thay typed codec/full milestone bundle.

**Sau ba gói trên:** chạy full relevant regression và full profile/repeat trên
revision cuối, giữ protected snapshots, rà từng gate A03/A04/primitive A05,
chuẩn bị acceptance report. Các selected runs phát triển không thay final gate.

## Chất lượng evidence và giới hạn audit

- A03 expansion CLI broad capture vẫn INPUTS_CHANGED vì checker/profile sửa
  trong lúc CLI chạy. Runtime inputs/source build không đổi, artifacts đã được
  final checker revalidate với capture riêng đạt; không nâng receipt cũ thành
  capture PASS hoặc full producer bundle.
- Historical `m2-casts-red` có 46 compiled classes khác seal theo audit trước.
  Lượt này đọc finding, **không re-audit toàn historical seal**. Không sửa/seal
  lại artifacts hoặc quy lỗi này cho tất cả runs. Disposition cần được ghi khi
  đóng evidence package; đây không chặn tiếp tục implementation được phép.
- Sáu protected targets được verify từ before snapshots của expansion; saved
  A03 artifact fingerprints khớp 176 runs. Đây là integrity trong scope đã kiểm,
  không authenticity/Java certification cho toàn repository.
- Audit không tạo sign-off, chuyển M3, merge/deploy hoặc chạy project thật.

Trọng tâm hiện tại là **khép kín contract và bằng chứng cho primitive slice đã
có**, với native lifecycle và typed codec là implementation gaps đáng kể.
Chưa thấy căn cứ trong scope audit buộc redesign kiến trúc.
