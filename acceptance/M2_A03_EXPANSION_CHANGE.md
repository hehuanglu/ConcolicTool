# M2 A03 — mở rộng candidate và sửa checker trace/source anchors

Ngày 27/09/2026. Tiếp tục yêu cầu `tiếp tục M2`, trong Mức A hiện hành.
Không đổi product source, bounds, baseline oracle/approval hoặc quyền milestone.
Skill áp dụng: `jcat-evidence-validation`. M2 vẫn **INCOMPLETE**.

## Deliverable

[Candidate v2](profiles/m2-a03-candidate-v2.json) mở rộng từ 10 nhóm/19 configs
thành **17 nhóm/33 method-mode configs**. Giữ candidate v1 nguyên bytes.
Expectations bổ sung dựa trên fixture source và Java 11 JLS 14.7/14.11–14.16,
15.25 trong reference snapshot hiện hành; không dùng output CFG làm oracle.

| Nhóm thêm | Structural contract |
|---|---|
| Switch fall-through | `r++;` nối NORMAL sang `case 2:` |
| Grouped labels | `case 1:` nối `case 2:`, rồi đến `r=10;` |
| Switch không default | CASE và NO_MATCH; không bịa DEFAULT |
| Labeled continue | `continue outer;` đến construct `while(i<2)` |
| Nested while condition | Có ternary decision; continue về evaluation của condition |
| Nested do condition | Có ternary decision; continue về evaluation của condition |
| Nested for condition | Có ternary decision; continue qua `i++` |

Đây là constraints trên một số nodes/connections, **không phải full graph
equivalence**. Synthetic EVAL nodes cùng file/origin/role có thể chia sẻ một
source anchor; checker giữ tập derived NodeIds và yêu cầu đúng một edge nối.
Contract hiện chưa phân biệt mọi step nội bộ của expression có cùng origin/role.

[Checker](harness/validate_a03_profile.py) đã sửa hai khoảng trống:

- Trace order không được pass khi thiếu witness. Mỗi predicate phải thuộc
  measured contract và join duy nhất tới probe site; mỗi cặp order có danh sách
  witness paths và site IDs trong output. Contract chỉ cho SINGLE_EVALUATION;
  repeated evaluation/loop pairing cần contract riêng. Không dùng vị trí occurrence
  đầu tiên để chứng nhận thứ tự của nhiều evaluations.
- Connection anchors phải xác định một source construct/role. Text của outer
  loop chứa inner loop không được khiến expectation về inner loop khớp outer
  target. Tính duy nhất ở đây là provenance của construct, không phải đòi mọi
  derived EVAL node có một span khác nhau.

## Red, repair và validation

Evidence session: [m2-a03-expand-20260927](runs/m2-a03-expand-20260927/).
Draft checker/tests/profile, kể cả untracked files, được capture trước red.
Không reconstruct bản red sau sửa.

- [Trace red](runs/m2-a03-expand-20260927/red/process/stderr.txt): 6 controls,
  4 failures. Hai lỗi acceptance thực là trace rỗng và order tham chiếu predicates
  không tồn tại được chấp nhận; single-item order thiếu validation. Duplicate
  order đã bị bác nhưng diagnostic chưa phân loại contract đúng.
- [Structural red](runs/m2-a03-expand-controls-v2-20260927/summary.json):
  expectation sai `continue-inner-loop` trả exit 0 do ambiguous text anchor.
- [Repair failure](runs/m2-a03-expand-controls-final-20260927/unchanged-result.json):
  yêu cầu duy nhất từng CFG node quá chặt, bác valid nested-do fixture có nhiều
  synthetic EVAL cùng construct. Sửa checker về unique file/origin/role và unique
  matching edge; không sửa expectation/oracle để bỏ lỗi.
- [Trace final](runs/m2-a03-expand-20260927/trace-final/process/stderr.txt): **8/8**.
  [V2 controls](runs/m2-a03-expand-controls-green-20260927/summary.json): **22/22**.
  [V1 regression](runs/m2-a03-expand-v1-regression-20260927/summary.json): **15/15**.
  Controls chỉ kiểm tra checker trên disposable inputs; không là engine pass.
- [Full saved matrix](runs/m2-a03-expand-20260927/saved-final.json): đọc đủ
  **176 runs/88 configs**, exercise 33 candidate golden configs; **46 PARTIAL**
  không đổi. Output liệt kê **55 configs chưa có golden**. Cùng cấu hình vẫn cần
  review/trace contracts đầy đủ; catalog presence không chứng minh mọi goal.
- [Fresh expansion](runs/m2-a03-expand-fresh-20260927/summary.json):
  **28/28 CLI**, bảy nhóm mới × hai modes × hai repeats; **68 original + 68
  instrumented replays**. [A03](runs/m2-a03-expand-20260927/fresh-a03.json),
  [CFG](runs/m2-a03-expand-20260927/fresh-cfg.json),
  [stage](runs/m2-a03-expand-20260927/fresh-stage.json) consistent; subset còn
  **10 PARTIAL runs**. Selection profile trong session chỉ chứa bảy nhóm mới,
  không thay full candidate v2 hoặc full acceptance gate.
- [Repeat](runs/m2-a03-expand-20260927/fresh-repeat.json): **14 pairs/1.076
  canonical file pairs, zero differences**, không bỏ concrete values/model/trace.
  JUnit XML 109 tests được kế thừa từ tested build emission, **không chạy JUnit mới**;
  [provenance](runs/m2-a03-expand-fresh-20260927/junit-provenance.json) ghi rõ.
  [Source/POM match](runs/m2-a03-expand-20260927/source-match.json) xác nhận reuse.

## Capture và preservation

Một before/after interval cho corpus, spike-results, manifest, legacy source,
finaltool source và candidate v1. [Preservation](runs/m2-a03-expand-20260927/preservation.json)
đạt cả sáu targets. [Saved fingerprints](runs/m2-a03-expand-20260927/saved-artifact-preservation.json)
khớp 176 runs cho artifacts được A03 checker inventory; không claim inventory
này bao phủ mọi byte của saved run. Dirty changes ban đầu được giữ.

[CLI capture](runs/m2-a03-expand-20260927/fresh-capture/phase.json) giữ nguyên
`INPUTS_CHANGED`: trong lúc Java chạy, checker và full candidate tiếp tục được
sửa. Process exit 0 không được đổi thành capture PASS. Runner, hai fixtures và
selection profile lúc launch không đổi; product source/POM khớp tested build.
Các thay đổi checker/profile không quyết định Java argv trong CLI runner.
[Reconciliation](runs/m2-a03-expand-20260927/capture-reconciliation.json) xác nhận
runtime inputs, không sửa receipt cũ. Artifacts được kiểm lại bằng final checker
với [final validation capture](runs/m2-a03-expand-20260927/final-validation-capture/phase.json)
`CAPTURED`, inputs không đổi. Không rerun Java chỉ vì checker-only edits.
Đây vẫn chưa là typed producer bundle/A05 closure.

Exact commands/stdout/stderr/exit/timing và input snapshots nằm trong các phase
receipts của session; [metrics](runs/m2-a03-expand-20260927/metrics.json) tách
CLI wall time và summed subprocess time. Không dùng lượt này làm engine benchmark.

## Gate và điểm tiếp tục

`CANDIDATE_NOT_APPROVED`, `CONSISTENT_CANDIDATE_NOT_CERTIFIED`.
Không thay oracle đã duyệt hoặc suy review approval từ yêu cầu tiếp tục.
**A03/M2 chưa đóng**, chưa chuyển M3.

Tiếp tục A03 từ 55 configs chưa có golden, ưu tiên assignment/initializer và
nested expression compositions; trace cho boolean-value/divisor và loop-order
contracts còn thiếu. Candidate expectations cần review trước acceptance.
A04 native in-flight cancel/numeric compositions và primitive A05 codec/producer
bundle vẫn là deliverables độc lập trong workflow.
