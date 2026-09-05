# M2 — CFG thực thi cho ternary và logical expression gốc

Ngày kiểm tra: 2026-09-04. Lát cắt này tiếp tục M2 theo yêu cầu user “tiếp tục”.
Không phải nghiệm thu M2, không chuyển M3 và không cấp quyền M6–M7.

## Invariant và phạm vi

Với ternary ở `return`, hoặc ternary/`&&`/`||` là RHS trực tiếp của local
assignment/initializer, điều kiện phải là CFG decision thực thi được. Chỉ nhánh
được chọn được đánh giá; RHS short-circuited không được chạy; side effects và
thứ tự trái-sang-phải phải khớp Java. Leaf được chọn mới thực hiện assignment
hoặc return, nên interpreter không đánh giá lại control expression.

Nguồn oracle: Java SE 11, JLS §15.7, §15.23–15.25 từ snapshot
`references/cache/2026-09-03-v3/jls-15.html`; original Java replay trên source
snapshot. Liên quan D02/D04, RC-5/RC-6 và A03/A04/A05.

Phạm vi không gồm ternary/logical lồng dưới arithmetic, call/cast/compound
assignment; không gồm loop expressions hoặc object/null. Những expression còn
lại tiếp tục là typed trees. Metadata canonical ghi đúng phạm vi:
`statement-CFG;root-ternary-logical-control;remaining-expression-trees`.

## Thay đổi

- `ControlFlowGraph` hạ ternary root thành decision và hai leaf riêng; hạ logical
  root thành chuỗi decision bảo toàn short-circuit, rồi mới assignment/return.
- Mỗi expression decision có group ổn định; MCDC giữ các condition nguyên tử và
  `NOT_EVALUATED` thông qua việc không đi qua node bị che.
- Synthetic leaf dùng `SourceRef.derived` với role/ordinal, không giữ JDT node
  trong domain.
- `BranchInstrumentation` nhận logical root trong assignment, return và
  variable initializer để Java trace dùng cùng stable condition IDs.
- CLI và validator công bố/kiểm tra scope metadata mới.

## Red/repair/green evidence

- `acceptance/runs/m2-expression-red/stdout.txt`: implementation trước sửa có
  0 decision group cho hai regression mới; 2/21 CFG tests fail đúng capability.
- `m2-expression-regression` giữ run đầy đủ đầu tiên: 4 CLI runs fail trace
  (`logical-assignment` và `storage-guarded`, mỗi case hai lần) vì initializer
  probe chưa được đăng ký. Đây là product/adapter gap, không phải oracle change.
- Sau khi thêm `VariableDeclarationFragment` probe,
  `m2-expression-regression-2` xanh nhưng metadata vẫn ghi scope cũ; giữ làm
  lịch sử, không dùng làm evidence cuối.
- `acceptance/runs/m2-expression-regression-3` là run cuối sau sửa metadata:
  81 tests và 84 CLI runs đều exit 0; 238 original Java replays và 238
  instrumented replays đạt.
- `acceptance/runs/m2-expression-validation-3/summary.json`: validator đọc đủ
  84 CFG/stage reports; 42 cặp run và 2.236 cặp canonical files giống nhau;
  source/POM/build, domain boundary, seal và baseline checks đều exit 0.
- Domain boundary không có direct JDT/Z3 reference. Corpus 149 files,
  spike-results 76 files và `CORPUS_MANIFEST.md` giữ nguyên.

Before snapshots: `acceptance/runs/m2-expression-before-*.json`. Hash pass chỉ
chứng minh byte consistency; Java replay/fixture review mới mang semantic claim.

## Verdict và phần còn lại

Lát cắt root ternary/logical CFG đạt trong phạm vi trên. Oracle tổng thể vẫn
`PARTIAL` vì fixtures dẫn xuất chưa được reviewer duyệt riêng; full M2 vẫn
`INCOMPLETE`. Còn lại: nested expression control dưới operators/casts/calls,
enhanced-for và full evidence contract. While/do/basic-for đã được bổ sung ở
`M2_LOOP_CFG_CHANGE.md`; labeled controls ở `M2_LABELED_CFG_CHANGE.md`.
