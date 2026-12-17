# Enhanced for trên mảng Java 11

Yêu cầu ngày 01/12/2026 mở phần lowering enhanced for cho các kiểu mảng hiện
có. D10 và profile mảng quy định kiểu phần tử. D08 và D16 quy định giới hạn
vòng lặp và trạng thái PARTIAL. A03 kiểm tra CFG và thứ tự đánh giá. A05 kiểm
tra materialization và replay trên Java nguồn.

JLS 11 §14.14.2 yêu cầu giữ tham chiếu của biểu thức mảng một lần, duyệt
theo chỉ số, và gán phần tử vào biến theo binding mỗi vòng. Reproducer
`evaluateOnce` dùng `rows[index++]`, kể cả hàng rỗng. `capturedArray` phân biệt
việc giữ tham chiếu với việc đọc lại biến mảng. Oracle là fixture gốc biên
dịch bằng javac 11. Bộ kiểm tra bao gồm CFG, frontend, Java replay, CLI và
full JUnit với cấu hình corpus/native hiện hành.

## Triển khai và kiểm thử theo phạm vi

`PrimitiveLowerer` tạo biến tạm theo ID nguồn để giữ mảng và chỉ số. Điều
kiện dùng `array-length`, đầu thân dùng `array-read` và phép gán typed hiện
có. Biến duyệt giữ binding JDT, mảng con giữ identity trong heap. CFG basic
`for` giữ nguyên đường đi cho `break`, `continue`, nhãn và `return`.

Mảng một chiều dùng `byte`, `short`, `char`, `int`, `long`, `boolean`.
Mảng nhiều chiều dùng `int`, `long`, `boolean`. Suite có fixture 2D, 3D,
4D gồm binary search theo hàng, selection sort, Kadane, Hamming, parity
và tích ma trận–vector. Ca alias kiểm tra cả trạng thái sau chạy bằng
driver Java. Các ca khác đối chiếu kết quả hoặc exception với fixture gốc
biên dịch bằng `javac --release 11`.

- [Red](red/process/stdout.txt) tái hiện `UNSUPPORTED_M2: EnhancedForStatement`.
- [Suite theo phạm vi](verified/process/stdout.txt) chạy 12 JUnit với hơn 100
  tổ hợp đầu vào. Kiểm tra biểu thức mảng có side effect, null/rỗng, jagged
  arrays, alias, widening, boxing, nhãn và biên giới hạn.
- [BRANCH](cli/mixed-branch/result.txt) và [MC/DC](cli/mixed-mcdc/result.txt)
  mỗi chế độ trả `3` cho `exhaust=false`, đồng thời ghi một đường chạy
  `LOOP_BOUND` cho `exhaust=true`. Vòng trong đếm lượt cộng dồn qua các hàng.
  Với `{{1,2},{3,4}}`, `return` tại phần tử thứ ba hoàn thành trong giới
  hạn. Duyệt đủ bốn phần tử cần lượt thứ tư của cùng node và được báo
  `PARTIAL`, không có giá trị trả về trong artifact của đường bị chặn.
- [Ca đầu vào mảng do solver sinh](cli/symbolic-control/result.txt) giữ 19 kết
  quả đã replay, gồm mảng rỗng trả `0` và mảng null ném
  `NullPointerException`. Exploration báo `PARTIAL/TIME_LIMIT`.
- [Kiểm tra CFG](cfg-final-validation.json) và [kiểm tra producer](producer-all-validation.json)
  xác nhận tính nhất quán của ba bundle. Cả ba ghi PASS ở process, solver,
  materialization và driver. Stage oracle CLI ghi PARTIAL theo phạm vi
  trace và oracle hiện có.

Trace instrumented đo các vị trí điều kiện trong source. Bản đồ ghi riêng
`EXCLUDED_IMPLICIT_ARRAY_LOOP` cho điều kiện chỉ số do lowering sinh. Các
cạnh đó vẫn là mục tiêu coverage của CFG. Validator kiểm tra danh sách
này khớp với node `for` và provenance `foreach.condition`.
[Ba đối chứng scope](trace-scope-controls.json) từ chối bản ghi thiếu,
trùng hoặc gán cho một điều kiện `if`.
[Kiểm tra hồi quy validator CFG](checker-controls.json) và
[trace](stage-checker-controls.log) giữ hành vi với artifact cũ.

## Tái lập

Biên dịch dùng [toolchain đã ghi](toolchain.txt) và [hash đầu vào](build-inputs.sha256).
Lệnh Maven, stdout/stderr, exit và trạng thái timeout nằm trong từng receipt.
Giới hạn vòng lặp mặc định vẫn là 3 lượt vào thân mỗi node trên một
đường chạy. Hai kiểm tra ranh giới domain gồm [javac độc lập](domain-compile.txt)
và [quét tham chiếu JDT/Z3](domain-boundary.json).

## Hồi quy toàn bộ JUnit

[Lượt 322 test](full/process/stdout.txt) có 316 pass, bốn assertion fail và
hai timeout biên dịch driver. Hai lớp bị timeout chạy lại riêng, đạt
[7/7 test](retry-timeouts/process/stdout.txt) với cùng giới hạn sản phẩm.
Ba lỗi do phần tử null trong `List<Integer>` tái hiện trên bản trước thay
đổi, tại [ReferenceSliceTest](reference-baseline/process/stdout.txt) và
[WrapperMathTest](other-baseline-controls/process/stdout.txt).

Assertion thứ tư cũng tái hiện trước thay đổi. Checkpoint cũ đánh dấu
`int[][]`, `boolean[]` và enhanced `for` trên `int[]` là unsupported.
Theo phạm vi mảng đã được yêu cầu, checkpoint dùng các fixture Java nguyên
bản để xác nhận ba khả năng này bằng giá trị, exception và replay.
`Object[]` vẫn là đối chứng unsupported. Lượt chạy lại tách riêng vì chỉ
đổi checkpoint test sau lượt JUnit toàn bộ, executable product source giữ
cùng hash.

Checkpoint cập nhật đạt [1/1](checkpoint-update/process/stdout.txt). Gộp kết
quả lượt toàn bộ với những test đã chạy lại cho cùng product source cho
kết quả 319/322 pass. Ba assertion List kể trên vẫn fail. Các hash sau khi
cập nhật test nằm trong [inventory cuối](post-checkpoint-inputs.sha256).

Snapshot trước/sau byte-identical cho
[corpus](preservation/corpus.verify.json),
[spike-results](preservation/spike-results.verify.json) và
[CORPUS_MANIFEST.md](preservation/CORPUS_MANIFEST.md.verify.json).
