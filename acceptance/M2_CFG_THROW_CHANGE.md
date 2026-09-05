# M2 — cạnh THROW và exceptional exit trong CFG

Ngày kiểm tra: 2026-09-04. Đây là lát cắt tiếp tục M2 theo yêu cầu user
“tiếp tục”; không phải nghiệm thu M2, không chuyển M3 và không cấp quyền M6–M7.

## Invariant và phạm vi

Khi phép chia hoặc remainder integral ném `ArithmeticException` trong expression
của `EVAL`, `RETURN`, điều kiện `if` hoặc selector `switch`, CFG phải đi qua cạnh
`THROW` tới một exceptional-exit riêng. Không được đi tiếp cạnh normal/return,
không được chọn `default`, và không được đổi lỗi thành value/null. Evaluation
order và side effects trước điểm ném lỗi vẫn do typed expression evaluator hiện
có thực hiện theo Java.

Nguồn oracle: Java SE 11, JLS §15.7 và §15.17.2–15.17.3 trong snapshot
`references/cache/2026-09-03-v3/jls-15.html`; Java replay trên source snapshot
gốc. Liên quan D02/D04/D16, RC-5/RC-6 và A03/A04/A05.

Lát cắt chỉ biểu diễn exceptional flow ở biên statement/decision hiện có.
Nó chưa tách toàn bộ sub-expression thành CFG node, chưa hỗ trợ catch/finally,
array/null exceptions hoặc các statement/loop còn unsupported.

## Thay đổi

- `ControlFlowGraph` có `exceptionalExit`, node kind `THROW` và edge kind `THROW`.
- Builder chỉ thêm cạnh này khi cây expression có `/`, `%`, `/=` hoặc `%=`;
  normal edges giữ nguyên thứ tự trước đó.
- `PrimitiveExecution` giữ `TargetException` trong graph, ghi cạnh THROW, thăm
  exceptional exit rồi mới trả target-exception outcome.
- Switch dispatch bỏ cạnh THROW khỏi tập CASE/DEFAULT/NO_MATCH; exception của
  selector vì vậy không thể bị nhận nhầm là default.
- Validator kiểm tra mọi THROW edge trỏ đúng exceptional exit, exit không có
  outgoing edge và target-exception trace kết thúc tại đó.

## Red/green và bằng chứng

Red hợp lệ: `acceptance/runs/m2-cfg-throw-red/stdout-3.txt` chạy regression mới
trên implementation cũ và lỗi `NoSuchFieldException: exceptionalExit`. Lượt
`stdout.txt` trước đó chạy nhầm từ repository root, và `stdout-2.txt` là compile
red trung gian; hai lượt được giữ nhưng không dùng làm semantic counterexample.

Green:

- `acceptance/runs/m2-cfg-throw-green/cfg-stdout.txt`: 19 CFG tests đạt.
- `acceptance/runs/m2-cfg-throw-green/full-stdout.txt`: 79 tests, không
  failure/error/skip.
- `acceptance/runs/m2-cfg-throw-regression`: 84 CLI runs exit 0; 238 Java
  original replays và 238 instrumented replays đạt.
- `acceptance/runs/m2-cfg-throw-validation/summary.json`: 42 cặp run và 2.242
  cặp canonical files giống nhau; stage/CFG/source/POM/boundary/baseline checks
  đều exit 0.
- `acceptance/runs/m2-cfg-throw-controls-2/summary.json`: fixture nguyên vẹn
  được nhận; sai goal, edge path, selector event và THROW target đều bị bác.
- Domain boundary checker không thấy import trực tiếp JDT/Z3.
- Corpus 149 files, spike 76 files và `CORPUS_MANIFEST.md` không đổi so với
  before snapshots.

Các hash/source snapshot trước và sau nằm tại
`acceptance/runs/m2-cfg-throw-before-*.json` và
`acceptance/runs/m2-cfg-throw-after-source.json`. Hash chỉ chứng minh byte
integrity trong phạm vi này, không chứng nhận Java semantics.

## Verdict và phần còn lại

Lát cắt exceptional CFG này đạt regression đã nêu. Oracle tổng thể vẫn
`PARTIAL` vì fixture dẫn xuất chưa được reviewer phê duyệt riêng; full M2 vẫn
`INCOMPLETE`. Bước tiếp theo là tách ternary và short-circuit trong
assignment/return thành expression CFG thực thi được, sau đó mới đến loops và
abrupt flow còn lại.
