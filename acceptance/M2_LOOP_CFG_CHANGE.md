# M2 — CFG vòng lặp có bound

Ngày kiểm tra: 2026-09-04. Lát cắt này tiếp tục dựng CFG trong quyền M2 đã
được phê duyệt; không phải nghiệm thu M2, không chuyển M3 và không cấp quyền
M6–M7.

## Phạm vi và invariant

`while`, `do-while` và basic `for` nay được hạ thành CFG thực thi có cạnh
`TRUE`, `FALSE`, `BACK`, `CONTINUE` và `BREAK`. `continue` của `for` đi qua
update trước khi quay lại condition; `do-while` chạy body trước condition;
`break` đi tới successor của loop. Các control transfer trong lát cắt này là
unlabeled.

Bound đã duyệt giữ nguyên ở 3 lần vào body cho từng loop. Nếu condition vẫn
đúng ở lần kế tiếp, execution trả `PARTIAL`, không bịa value/null/exception và
không gọi Java replay như thể đó là một kết quả hoàn tất. Metadata canonical
công bố `while-do-for` và `loop-bound=3`.

Không gồm enhanced-for, labeled break/continue, hoặc control expression lồng
dưới operator/cast/call. Basic `for` hiện hỗ trợ expression initializers; local
declaration ngay trong initializer chưa thuộc lát cắt này.

## Thay đổi chính

- Frontend hạ `while`, `do`, basic `for` và unlabeled `continue`; instrumentation
  đăng ký probe cho condition của ba loại loop.
- `ControlFlowGraph` thêm node `LOOP`/`DO_LOOP`, cạnh `BACK`/`CONTINUE`, target
  break/continue tách biệt và decision group cho loop.
- `PrimitiveExecution` đếm iteration theo loop, bảo toàn thứ tự body/update và
  phát `PARTIAL` khi vượt bound; explorer không replay kết quả bị cắt cụt.
- CLI/canonical coverage config công bố đúng scope và bound. Validator kiểm tra
  loop decision groups và topology của cạnh `BACK`.
- Regression fixtures kiểm tra while có continue/break, do-while body-first và
  for continue qua update.

## Red, repair và green evidence

- `acceptance/runs/m2-loop-red/stdout.txt`: implementation trước sửa báo
  `UNSUPPORTED_M2: WhileStatement`; regression fail đúng capability thiếu.
- Các focused runs trong `acceptance/runs/m2-loop-green/` giữ quá trình sửa.
  Một test ban đầu dùng statement Java không reachable và một assertion đếm
  lẫn evaluator decision; cả hai được sửa ở fixture/assertion, không đổi oracle
  Java hay bound.
- `acceptance/runs/m2-loop-green/full-stdout.txt` giữ full run đầu tiên fail do
  test lịch sử còn yêu cầu loop phải unsupported. Expectation capability cũ được
  cập nhật sau khi loop đã nằm trong scope.
- `acceptance/runs/m2-loop-green/full-2-stdout.txt`: 83 tests, không
  failures/errors/skips.
- `acceptance/runs/m2-loop-regression/`: 96 CLI runs đều exit 0. Có 48 cặp run,
  250 original replays và 250 instrumented replays đạt.
- `acceptance/runs/m2-loop-validation/summary.json`: repeat/stage/CFG,
  source-build/POM, boundary, seal và protected-baseline checks đều exit 0;
  2.572 cặp canonical files giống nhau và 536 control events được đối chiếu.
- `acceptance/runs/m2-loop-cfg-3.json` đọc lại 96 CFG không lỗi.
  `acceptance/runs/m2-loop-controls/summary.json` chấp nhận evidence nguyên vẹn
  và bác năm dạng sửa giả, gồm cạnh `BACK` trỏ sai exit.
- Snapshot trước/sau source là `m2-loop-before-source.json` và
  `m2-loop-after-source.json`. Corpus 149 files, spike-results 76 files và
  manifest 1 file giữ nguyên theo các snapshot `m2-loop-before-*`.

## Đánh giá

Lát cắt loop CFG đạt trong phạm vi nêu trên. Đây là bằng chứng nhất quán, không
phải chứng nhận Java toàn diện: fixture mới là derived oracle chưa được reviewer
duyệt riêng, nên oracle tổng thể vẫn `PARTIAL` và full M2 vẫn `INCOMPLETE`.

Các input vượt bound hiện được kiểm tra ở unit-level; harness CLI chỉ dùng loop
kết thúc trong tối đa 3 iteration, vì kết quả bị cắt cụt không thể đối chiếu như
một Java outcome hoàn tất. M2 còn enhanced-for, nested expression CFG và full
evidence contract. Labeled controls đã được bổ sung ở
`M2_LABELED_CFG_CHANGE.md`.
