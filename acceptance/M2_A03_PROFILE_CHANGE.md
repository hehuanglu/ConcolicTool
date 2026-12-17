# M2 A03 — candidate golden/profile và thử workflow mới

Ngày 27/09/2026. Phạm vi: A03 primitive structural golden/profile và inventory
trace/coverage; không thay Java product semantics, oracle đã duyệt hoặc bounds.
Task request nguyên văn/timestamp/log location nằm trong
[task-request.json](runs/m2-a03-20260927/task-request.json); quyền M0–M5 theo ledger
hiện hành, không ghi thêm sign-off M2/M3 hoặc quyền M6–M7.

## Deliverable

[Candidate v1](profiles/m2-a03-candidate-v1.json) có 10 nhóm golden, 19 method-mode
configurations. Expectations được viết từ fixture source/JLS Java 11, không
serialize output CFG rồi dùng chính output đó làm oracle:

| Nhóm | Kiểm tra độc lập với ordinal JDT |
|---|---|
| Switch/default | Có hai CASE và DEFAULT, dù default nằm giữa labels |
| Short-circuit effects | Source predicates `x>0`, `++r>0`, `++r>1`, TRUE/FALSE edges và runtime probes |
| While | Continue về loop condition; break tới return ngoài loop |
| Do-while | DO_LOOP giữ hai condition edges |
| For | Continue phải tới update `i++` trước vòng kế tiếp |
| Labeled block | `break block;` tới return sau block |
| Nested if condition | Hai ternary được lower riêng; probe `x>0` trước `x<2` khi RHS được evaluate |
| Nested selector | Ternary trong switch selector có node riêng, CASE/DEFAULT đúng |
| Division/condition | Có exceptional edges và ternary condition riêng |
| Constants | Giữ hai exclusions; không rewrite constant narrowing/condition để tạo trace |

Source hashes, baseline oracle/approval hashes và policy được pin. NodeIds,
origin/role, source spans, CFG/trace/goals thực được join trong checker. Đây là
source-anchored structural constraints, **chưa là full CFG graph equivalence**.

[Checker](harness/validate_a03_profile.py) gọi CFG checker hiện có rồi kiểm tra
goldens, source/hash/method/mode, control destinations, trace order và constant
policy. CLI dùng argparse và output JSON bắt buộc. Không execute commands trong
evidence. Output có candidate status, artifact fingerprints và từng coverage gap.

## Coverage đã được phân loại

[Inventory toàn matrix](runs/m2-a03-20260927/saved-final.json): 176 saved runs,
88 configurations; vẫn 46 PARTIAL, tương ứng **23 configurations**. Không đổi
stage verdict hoặc tự nâng oracle PASS.

[Danh sách từng configuration](runs/m2-a03-20260927/partial-configurations.json)
đã khử repeat, gồm:

- 39 missing edges: 29 chưa có observed witness, 8 tại bound frontier và 2 liên
  quan constant trace exclusions cần review.
- 24 missing MC/DC conditions: chưa có masking pair quan sát được.
- Source text/origin/lowering role và edge/condition IDs giữ riêng cho mỗi mục.
  Có bound hoặc không có witness không chứng minh infeasible; không bỏ goals.

Như vậy gap A03 nay có catalog/version và backlog kiểm tra được, thay vì chỉ
ghi “46 PARTIAL”. Full golden/profile, boolean-value/divisor runtime events,
infeasibility/review, native lifecycle và typed codec/bundle vẫn chưa đóng.

## Verification và repair

Một before snapshot interval cho corpus/spike/manifest/legacy, dùng chung cho
các helpers. Dirty changes và evidence cũ giữ nguyên. Product source/POM khớp
build 109 JUnit đã đạt; không build/JUnit lại khi chỉ thêm profile/checker.

- Draft checker đã đọc được full saved matrix. Negative control sau đó bắt lỗi
  khai báo source hash sai vẫn được chấp nhận. [Red controls](runs/m2-a03-controls-red-20260927/summary.json)
  ghi expected exit 1 nhưng actual 0 đúng tại source-hash control.
- Sửa checker pin source inventory; bổ sung baseline oracle/approval và empty
  golden-contract rejection. [Final controls](runs/m2-a03-controls-final-20260927/summary.json)
  đạt **15/15**: source hash, forged review, bound, duplicate/empty goldens,
  source anchor, switch default, continue target, probe, constants, exception edges
  cùng positive control. Controls chỉ kiểm tra checker, không là engine semantics.
- Red checker hash và profile copies/receipts được giữ. Original red checker
  source snapshot không được capture trước sửa: **missing**, không reconstruct
  hoặc gọi final checker source là red source. Final checker/profile source được
  snapshot và hash riêng. Đây là một thiếu sót capture cần tránh ở lượt tới.
- Selected fresh matrix: **38/38 CLI**, **98 Java original + 98 instrumented
  replays**, 19 configs chạy hai lần, vẫn **14 PARTIAL** trong subset. Không gọi
  subset là full regression mới. [Fresh A03](runs/m2-a03-20260927/fresh-a03.json),
  [CFG](runs/m2-a03-20260927/fresh-cfg.json), [stage](runs/m2-a03-20260927/fresh-stage.json)
  đều consistent trong scope.
- [Repeat](runs/m2-a03-20260927/fresh-repeat.json): 19 pairs, **1.546 canonical file
  pairs, 0 differences**, không normalize concrete input/model/trace. JUnit 109
  trong summary được kế thừa từ tested build, **không phải lượt chạy mới**;
  provenance ghi tại `m2-a03-fresh-20260927/junit-provenance.json`.
- [Source](runs/m2-a03-20260927/source-match.json) không đổi; bốn protected roots
  verify đạt. [Saved artifact preservation](runs/m2-a03-20260927/saved-artifact-preservation.json)
  đối chiếu toàn các source/selected artifacts fingerprint của inventory saved
  matrix, không khác. Không sửa historical `m2-casts-red` integrity finding.

## Hiệu quả workflow đo được

[Metrics](runs/m2-a03-20260927/metrics.json) tách wall time và summed process time:

| Pha | Kết quả |
|---|---|
| Final checker controls | 11,19 giây, 15/15 |
| Full saved matrix qua checker mới | 5,64 giây, 176 records |
| Fresh CLI selected profile | **238,41 giây (~3 phút 58 giây)**, 38 runs |
| Summed CLI subprocess time | 475,93 giây; hai worker nên không cộng vào wall time |
| Final A03/CFG/stage/repeat checks | Chạy đọc độc lập song song, mỗi command dưới 0,6 giây |
| Từ task request đến verification/preservation | 560,79 giây (~9 phút 21 giây), chưa gồm hoàn tất report/handoff |

Lượt emission trước dùng full CLI profile ~19 phút 29 giây và full JUnit ~8 phút
25 giây. Lượt này tránh **138 CLI runs ngoài phạm vi thay đổi** và không rerun
JUnit trên product source không đổi. Đây là giảm công việc không cần thiết cho
lát cắt này, không thay các gate chốt sản phẩm hoặc xóa regression evidence.

Cùng 38 CLI cases trong saved profile có summed time 510,62 giây, so với 475,93
giây lần này. Load/cache không được kiểm soát nên không coi chênh lệch ~7% là
compiler/runtime optimization. Chưa thêm compile cache và chưa có speedup benchmark
của engine. Tổng turn cũng không so trực tiếp 9 phút với 36 phút để kết luận tốc độ
triển khai chung: thay đổi emission và catalog/checker có độ khó, scope khác nhau.

Điểm cải thiện đã thấy: chốt một deliverable A03 cụ thể, dùng saved evidence đúng
source identity, negative controls bắt checker defect, fresh runs đúng phạm vi và
đo từng phase. Điểm còn yếu: preflight vẫn đọc/in nhiều tài liệu hơn cần thiết;
red source snapshot của checker mới bị thiếu. Lượt tới nên kiểm tra revision/hash
và chỉ đọc phần đổi, capture draft checker/test/profile trước lần kiểm tra đầu.

## Trạng thái và tiếp tục

`reviewStatus=CANDIDATE_NOT_APPROVED`, verdict `CONSISTENT_CANDIDATE_NOT_CERTIFIED`.
Candidate cần review expectations trước khi dùng làm acceptance oracle; đây không
là yêu cầu duyệt lại M0 oracle hay quyền triển khai đã có. Không xin/gán milestone
sign-off từ lời “tiếp tục M2”. **M2 vẫn INCOMPLETE**.

Bước tiếp theo của A03: mở rộng golden từ subset sang các cấu hình primitive còn
lại và xác định từng trace/coverage exclusion với reviewer; dùng inventory 23
configs để chọn reproducer. A04 numeric compositions/native in-flight cancel và
primitive A05 codec/bundle vẫn là deliverables riêng, không bị chặn bởi việc đọc
lại toàn lịch sử hay một lần hash pass.
