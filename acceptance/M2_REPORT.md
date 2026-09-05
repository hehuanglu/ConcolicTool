# M2 — phần int/boolean, chưa hoàn thành toàn bộ milestone

Ngày báo cáo: 2026-09-03. Phạm vi được phép vẫn là M0–M5; không triển khai M6–M7. Tool nằm trong `finaltool/`. Không xây giao diện; CLI hiện tại là đường kiểm tra nội bộ, chưa phải HTTP API.

## Đã làm được gì?

Cập nhật mới nhất: [M2_TRACE_CHANGE.md](M2_TRACE_CHANGE.md) bổ sung dấu vết if/ternary/short-circuit từ JVM chạy bản sao có probe, sau khi source gốc đã được chạy riêng. **60 tests, 102 lượt Java gốc + 102 lượt instrumented đạt**; có negative control sai nhánh nhưng cùng output. Trace subset khớp không phải coverage hoàn chỉnh; M2 chưa đóng. Các báo cáo bên dưới là lịch sử revision trước.

Cập nhật mới nhất: [M2_STAGES_CHANGE.md](M2_STAGES_CHANGE.md) thêm trạng thái từng bước và liên kết đầu vào với query sinh ra nó. Run `m2-stages-green-5` đạt **53 bài kiểm tra và 88 lượt đối chiếu Java gốc**, 40 báo cáo khớp artifact cùng hai tình huống lỗi được kiểm tra riêng. Những lần lỗi/timeout trước được giữ trong hồ sơ. Chưa đóng M2 hoặc chuyển M3. Các kết quả long/storage/casts dưới đây thuộc revision trước.

Cập nhật long: [M2_LONG_CHANGE.md](M2_LONG_CHANGE.md) bổ sung kiểu 64 bit, casts và mixed promotion trong slice hiện tại. Các dòng “chưa có long” trong lịch sử storage/casts bên dưới đã được cập nhật bởi thay đổi này. Gate M2 vẫn chưa đóng.

Run mới nhất [m2-long-green](runs/m2-long-green/summary.json): **45 tests đạt, 88 lượt replay Java gốc có artifacts**; xem báo cáo long cho giới hạn. Những số liệu khác bên dưới là lịch sử.

Cập nhật storage: [M2_STORAGE_CHANGE.md](M2_STORAGE_CHANGE.md) bổ sung biến có khởi tạo, tham số và kết quả byte/short/char; thu hẹp đúng khi ghi biến, giữ thứ tự side effects, giới hạn đầu vào và phát lời gọi đúng kiểu. Những giới hạn “chưa có storage” trong đoạn lịch sử casts dưới đây thuộc lượt trước.

Mới nhất: [m2-storage-green](runs/m2-storage-green/summary.json) — **37 tests, 66 lượt replay Java gốc đạt**; M2 vẫn INCOMPLETE. Số liệu casts bên dưới là lịch sử lượt trước.

Cập nhật tiếp theo: đã bổ sung biểu thức `(byte)`, `(short)`, `(char)` và `(int)`, kể cả cast lồng nhau, trong hàm vẫn dùng tham số/kết quả/biến int/boolean. Xem [ghi chú thay đổi](M2_CAST_CHANGE.md). Đây chưa phải hỗ trợ đầy đủ biến/tham số/kết quả kiểu byte/short/char hoặc long.

Run mới nhất [m2-casts-green](runs/m2-casts-green/summary.json): **32 tests đạt; 42 lượt Java replay lưu artifacts**. Có [run trước sửa](runs/m2-casts-red/summary.json) chứng minh capability còn thiếu; bộ test cũ vẫn đạt sau bổ sung. Phần bằng chứng m2-001/m2-002 bên dưới giữ nguyên như lịch sử, không phải số liệu mới nhất.

Tool đọc mã Java gốc, chọn một hàm, chạy thử đầu vào ban đầu, tìm đầu vào đi theo nhánh khác, rồi sinh chương trình kiểm tra gọi lại hàm Java gốc. Kết quả tính bởi tool phải trùng với Java thật; chạy không bị crash chưa đủ để kết luận đúng.

Phần hiện có hỗ trợ hàm static int/boolean trong các ví dụ đã kiểm tra: biến cục bộ, if/else, return, toán tử ba ngôi, phép gán, tăng/giảm biến, phép toán int, phép dịch bit và điều kiện ngắn mạch. Danh tính biến lấy từ bộ phân tích Java, không chỉ từ tên chữ. Kiểu hoặc cú pháp chưa hỗ trợ bị từ chối rõ ràng.

Ví dụ: `2147483647 + 1` phải ra `-2147483648`, không phải số dương lớn hơn. Với điều kiện `a != 0 && b / a > 1`, khi `a = 0`, phần chia không được chạy. Tool đã có test cho những quy tắc này và đối chiếu bằng Java gốc.

Thiết kế thực tế: `PrimitiveLowerer` chuyển source sang biểu diễn lệnh có cấu trúc; `PrimitiveExecution` giữ giá trị cụ thể và biểu thức điều kiện; `ConcolicExplorer` đảo điều kiện để tìm đầu vào mới; `Z3Solver` giải số nguyên 32 bit; `JavaReplay` biên dịch và chạy đối chiếu. Domain vẫn không phụ thuộc JDT/Z3. Đây chưa phải đồ thị CFG với đầy đủ cạnh như kiến trúc đích.

## Bằng chứng và lỗi đã sửa

- [m2-001](runs/m2-001/summary.json): lần đầu có 1/27 test thất bại. Tool bỏ sót kết quả boolean ở vế phải phép gán logic, nên không tìm được đầu vào cho kết quả true. Giữ nguyên log lỗi và assertion; sửa việc ghi nhận điều kiện boolean đã thực sự được đánh giá, không chạy phần bị short-circuit bỏ qua.
- [m2-002](runs/m2-002/summary.json): sau sửa, **27 tests đạt, 0 lỗi, 0 bỏ qua**; gồm 15 tests M1 và 12 tests M2. Test âm xác nhận kết quả kỳ vọng cố tình sai bị từ chối, điều kiện không thể thỏa không sinh test, unsupported không được coi là pass.
- Bốn case corpus chạy hai lần, mỗi lần bằng JVM mới: primitive-basic 4 đầu vào/lần; primitive-overflow 3; ternary-return 2; logical-assignment 4. Tổng **26 lần gọi Java gốc có assertion đúng**. Đây là tổng lượt, không phải 26 đầu vào duy nhất.
- [So sánh hai lần chạy](runs/m2-002-review.json): 157 cặp file được chọn giống từng byte, gồm đầu vào/kết quả cụ thể, chương trình kiểm tra, điều kiện solver và dấu vết mô hình. Không chuẩn hóa bỏ giá trị cụ thể. Không phải chứng nhận lặp lại toàn hệ thống hoặc gate năm lần chạy M6.
- Bốn kiểm tra corpus, spike, manifest và legacy source khớp snapshot trước sửa. Biên dịch domain độc lập và quét ranh giới phụ thuộc đều đạt.
- Solver xóa bằng chứng query trước ở đầu mỗi lần gọi để lỗi sớm không tái sử dụng constraint/model cũ. Test lifecycle hiện có không chứng nhận toàn bộ cancellation/concurrency.

Trong mỗi thư mục case tại [m2-002](runs/m2-002/), `input-N/` chứa đầu vào, driver, lệnh biên dịch/chạy, stdout/stderr và receipts. `query-N/` chứa constraint, model và trạng thái solver. Source snapshot và dependency/native hashes được giữ cùng run. Snapshot checksum lưu ngoài run nhằm phát hiện chỉnh sửa từ lúc chốt hồ sơ; không thay thế bằng chứng snapshot trước sửa của baseline.

## Chưa đạt — không chuyển sang M3

- Đã có explicit casts và lưu trữ/tham số/kết quả integral đến long trong slice; chưa chứng nhận mọi tổ hợp D01. Biến chưa khởi tạo, fields/arrays và calls tổng quát vẫn ngoài capability hiện tại.
- Chưa có CFG đầy đủ cạnh. Đã đo control trace subset trên bản sao Java riêng; constant controls, boolean-value/divisor events và coverage goals đầy đủ còn thiếu. `model-trace.txt` vẫn chỉ là dấu vết do mô hình tạo ra; không dùng nó làm runtime trace.
- `partial=false` trong kết quả chỉ nói đã xử lý hết các lựa chọn mô hình đang khám phá, **không chứng minh đã phủ hết nhánh Java gốc**.
- Chưa có evidence bundle đầy đủ theo contract cho toàn bộ A03/A04/A05. Hồ sơ hiện tại là raw run + kiểm tra checksum + đối chiếu đầu ra; không gán oracle/coverage PASS toàn milestone.
- Giới hạn hiện đặt 100 đường và deadline CLI 60 giây; có kiểm tra timeout subprocess, nhưng chưa chứng nhận SLA/cancellation toàn pipeline. Không hỗ trợ vòng lặp trong slice này; quyết định bound 3 cho bước vòng lặp sau vẫn giữ nguyên.
- Chưa kiểm định mọi phạm vi truy cập method, đa luồng, thư viện/heap, Mockito, service API hoặc sản phẩm cuối.

Bước tiếp theo vẫn thuộc M2: cấu trúc CFG/ánh xạ nhánh đầy đủ, phần trace còn thiếu và hợp đồng bằng chứng, rồi chạy lại gate. Không cần người dùng trả lời thêm quyết định nào để tiếp tục phạm vi đã duyệt.

## Chạy lại

Từ root JCAT, với JDK 11, Maven, các dependency đã cache và native Z3 tại đường dẫn cấu hình trong harness:

```sh
python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-NEW
python3 -B acceptance/harness/summarize_m2.py acceptance/runs/m2-NEW acceptance/runs/m2-NEW-review.json narrow-byteBranch narrow-shortBranch narrow-charBranch narrow-effects storage-byteStep storage-byteBranch storage-shortStep storage-charStep storage-locals storage-guarded long-overflow long-mixed long-division long-shift long-narrowing long-conditional
```

Tên run/report phải mới. Không chạy lại vào m2-001 hoặc m2-002. Harness giữ snapshot source/POM và lệnh thực tế để người kiểm định tái hiện. Hai skill `jcat-semantic-change` và `jcat-evidence-validation` được dùng để giữ nguyên test thất bại, đối chiếu Java độc lập và tách kết quả từng phần khỏi nghiệm thu milestone.
