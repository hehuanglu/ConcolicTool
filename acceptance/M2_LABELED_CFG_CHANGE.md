# M2 — CFG cho labeled break/continue

Ngày kiểm tra: 2026-09-04. Đây là lát cắt tiếp theo của M2 đã được phê duyệt,
không phải nghiệm thu M2 và không mở quyền M6–M7.

## Invariant và phạm vi

Label khai báo và target label của abrupt statement là hai identity khác nhau.
`break label` đi tới successor của statement mang label; `continue label` đi tới
continue target của iteration statement mang label. Target của outer loop phải
thắng target loop gần nhất khi abrupt statement gọi đích theo tên. Unlabeled
break/continue giữ nguyên lexical behavior hiện có.

Phạm vi gồm labeled block break và labeled while/for continue, kể cả outer
continue từ loop lồng. Java compiler/frontend chịu trách nhiệm loại chương trình
có label không hợp lệ. Enhanced-for vẫn chưa thuộc lát cắt này.

## Thay đổi

- `PrimitiveIr.Stmt` giữ riêng declaration `label` và abrupt `targetLabel`.
- Frontend hạ `LabeledStatement`, labeled `BreakStatement` và labeled
  `ContinueStatement` mà không đưa JDT node vào domain.
- CFG builder truyền lexical named-target maps; while/do/for đăng ký đúng
  continue target, còn mọi labeled statement đăng ký break successor.
- Coverage metadata công bố `labeled-break-continue`; fixtures/harness thêm
  outer labeled loop và labeled block ở cả BRANCH/MCDC.

## Red, repair và green evidence

- `m2-labeled-red`: focused test fail với
  `UNSUPPORTED_M2: LabeledStatement`, xác nhận capability cũ còn thiếu.
- `m2-labeled-green-2` và `m2-labeled-green-3` giữ lỗi implementation trung
  gian: `break block` bị nối vào EVAL kế tiếp thay vì RETURN vì declaration label
  và target-label dùng chung field. Structural negative assertion bắt lỗi dù
  cạnh BREAK vẫn tồn tại.
- Sau khi tách hai identity, `m2-labeled-green-4` focused pass và
  `m2-labeled-green-5` full suite pass.
- `m2-labeled-validation/summary.json`: 84 tests, 104 CLI runs, 52 cặp run,
  262 original + 262 instrumented replays, 572 control events và 2.776 cặp file
  canonical giống nhau. Stage/CFG/source-build/POM/boundary/seal/baseline checks
  đều exit 0.
- `m2-labeled-stages.json` đọc 104 reports/262 inputs với verdict
  `CONSISTENT_NOT_CERTIFIED`; `m2-labeled-cfg.json` đọc 104 CFG không lỗi.
- `m2-labeled-controls/summary.json` chấp nhận evidence nguyên vẹn và bác năm
  corruption controls hiện có. Snapshot source trước/sau là
  `m2-labeled-before-source.json`/`m2-labeled-after-source.json`; corpus 149
  files, spike 76 files và manifest 1 file không đổi.

## Đánh giá

Labeled break/continue đạt trong phạm vi fixture trên. Oracle vẫn `PARTIAL` vì
fixtures dẫn xuất chưa được reviewer duyệt riêng; evidence nhất quán không phải
chứng nhận toàn Java. Full M2 vẫn `INCOMPLETE`: enhanced-for, nested expression
CFG và full evidence contract còn thiếu.
