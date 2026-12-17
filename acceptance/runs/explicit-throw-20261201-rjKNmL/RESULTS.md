# Câu lệnh `throw` tường minh

Yêu cầu là xử lý các trường hợp Java đang chặn JCAT, bắt đầu bằng
`throw`. Các quyết định liên quan là D02/D04/D16 và A03/A05. Semantics
dựa trên JLS SE 11 §14.18 và §11.2.2 trong reference cache của repo.

## Hành vi

Frontend nhận `throw null` và lời gọi trực tiếp constructor được hỗ trợ
của một lớp exception JDK. Binding của constructor xác định lớp và kiểu
đối số. CFG tính đối số theo luồng biểu thức hiện có rồi đi theo cạnh
`THROW` đến exceptional exit. Lỗi xảy ra khi tính đối số giữ nguyên lớp
exception. Driver ghi lớp exception thực tế và trạng thái tham số rồi
đối chiếu với dự đoán. Phạm vi xác minh là exact class và post-state.
`try/catch/finally`, rethrow, exception tự định nghĩa và các constructor
ngoài danh sách vẫn báo unsupported khi hạ mã.

## Kiểm tra

- [Red](red/process/stdout.txt) ghi hai ca lỗi `UNSUPPORTED_M2: ThrowStatement`.
  [Focused](focused/process/stdout.txt) ghi 8 JUnit pass trên Java 11, gồm
  ca CLI checked exception, lỗi chia cho 0 khi tính đối số, `throw null`,
  đối chứng constructor tự định nghĩa và các ca replay lân cận.
- Lượt [kiểm tra rộng hơn](green/phase.json) hết thời gian giữa `CfgTest`
  ở giới hạn ngoài 240 giây. Hồi quy được chạy riêng với các ca CFG liên
  quan trực tiếp đến exceptional flow, cùng các nhóm frontend, replay
  và báo cáo stage. [Kết quả hồi quy](regression/process/stdout.txt) ghi
  43 test đạt, không có failure hoặc error.
- CLI độc lập chạy [BRANCH](out-BRANCH/run-status-canonical.json) và
  [MC/DC](out-MCDC/run-status-canonical.json). Cả hai chế độ sinh ba đầu vào
  và xác minh cả ba bằng compile/replay source gốc và trace có instrument.
  Process, solver, materialization và driver đều PASS. Oracle milestone
  vẫn PARTIAL, đúng với phạm vi fixture chưa được duyệt riêng.
- [Kiểm tra CFG và stage](checker-green/process/stdout.txt) xác nhận 4/4
  mục tiêu được chứng kiến ở mỗi chế độ và hai cặp MC/DC ở chế độ MC/DC.
  Checker replay từng từ chối loại exception hợp lệ vì danh sách cũ
  ([red](checker-red/process/stderr.txt)). Đã đồng bộ danh sách exception
  với driver và chạy lại [test của checker](checker-tests/process/stderr.txt).
- [Boundary scan](domain-boundary.json) không phát hiện tham chiếu JDT/Z3
  trực tiếp. Domain biên dịch riêng với `javac --release 11`.
- Các lệnh, giới hạn, đầu vào và kết quả được lưu theo từng thư mục phase.
  Snapshot và kết quả verify của corpus, spike results và manifest nằm
  cạnh báo cáo này. Mức kiểm tra áp dụng cho thay đổi này, full profile
  và milestone gate vẫn giữ nguyên.
