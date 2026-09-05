# M2 — báo cáo riêng từng bước và nguồn sinh đầu vào

Phạm vi Mức A, D02/D04/D08/D16, A01/A05: CLI nội bộ phải lưu kết quả có cấu trúc cho process, solver, materialization, driver, oracle; mỗi input liên kết seed hoặc query SAT đã sinh nó. Không đổi Java numeric semantics, oracle đã duyệt hoặc mở API M6.

Invariant: không query thì solver NOT_RUN; UNSAT/UNKNOWN không sinh input; lỗi tạo dữ liệu không được biến thành null; lỗi compile không được thành replay pass; target exception được Java gốc xác nhận không phải engine crash. Replay output đúng vẫn chưa đủ oracle coverage PASS vì chưa có trace nhánh độc lập. Báo cáo phải còn được ghi khi gặp lỗi kiểm soát được sau khi tạo output mới; không ghi đè run đã có.

Trước thay đổi: `runs/m2-stages-before.json`, verify bốn vùng baseline bằng snapshot `runs/m2-start/`; giữ dirty user/legacy và mọi run cũ. Test red phải chứng minh thiếu báo cáo có cấu trúc, không giả làm regression số học. Kế hoạch: báo cáo typed nội bộ, callback stage thật từ JavaReplay, provenance query của explorer, negative tests, full regression và raw artifacts mới. Full evidence bundle/branch trace vẫn là phần tiếp theo, không đóng M2 trong lượt này.

## Dấu vết kiểm tra và sửa lỗi

- `m2-stages-red`: bộ sáu bài kiểm tra báo cáo trên bản cũ có năm failures do thiếu `run-status.json`; bài bảo vệ output cũ đạt. Toàn bộ Maven bị dừng ở giới hạn 180 giây, nên không kết luận bộ 45 bài cũ đạt từ run này.
- `m2-stages-red-focused`: chạy riêng sáu bài trên chính classes đã lưu của bản cũ; kết thúc sau 17,812 giây, exit 1, năm failures, không timeout. Đây là bằng chứng tập trung về thiếu báo cáo, không phải lỗi số học Java.
- `m2-stages-green`: bản sửa ban đầu không biên dịch vì trùng tên biến `id` trong callback. Đã đổi biến cục bộ thành `inputId`, giữ nguyên run lỗi; chưa có test nào được coi là đạt từ run này.
- `m2-stages-green-2`: biên dịch được; 15 bài frontend đạt, nhóm tám bài báo cáo có một error `RuntimeException: Operation not permitted` tại bài gọi solver. Toàn bộ Maven tiếp tục bị giới hạn 180 giây. Không coi đây là run đạt hoặc tự kết luận nguyên nhân môi trường chỉ từ thông báo lỗi.
- `m2-stages-green-3`: chạy lại ngoài sandbox với cùng source, oracle và giới hạn của tool. 15 bài frontend và cả tám bài báo cáo đạt; Maven vẫn timeout 180 giây khi đang chạy nhóm primitive. Việc lỗi quyền không lặp lại là dấu hiệu liên quan môi trường, không phải chứng minh chắc chắn căn nguyên. Bốn baseline tiếp tục khớp.
- Sau các timeout đã lưu, tăng riêng thời gian toàn bộ lệnh Maven trong harness từ 180 lên 600 giây cho run mới `m2-stages-green-4`. Không tăng deadline CLI 60 giây, query 5 giây, subprocess Java 15 giây hoặc giới hạn đường đi; không sửa expected values. Source bản sửa không đổi giữa green-3 và green-4.
- `m2-stages-green-4`: 53 bài kết thúc, một failure (`logicalAssignmentShortCircuitsDivision`, chưa tìm được kết quả true), một error (`explicitNarrowingCastsMatchOriginalJava`, `JAVA_COMPILE_FAILED`). 15 frontend + tám reporting + tám long đạt; nhóm primitive 20/22 đạt. Receipt ghi exit 1, `timedOut=false`, 729,54 giây theo đồng hồ thực dù cấu hình timeout là 600; không tuyên bố kiểm soát thời gian tuyệt đối từ run này hoặc suy đoán chắc chắn máy đã ngủ. Chưa chạy 40 CLI vì harness yêu cầu tests đạt trước. Domain compile/scanner và bốn baseline đều đạt.
- `m2-stages-focused-recheck`: chạy riêng chính hai method JUnit lỗi, dùng classes của green-4 và runner `FocusedJUnit.java` chỉ chọn method, không đổi test. Cả hai đạt; lệnh test exit 0, 74,95 giây, không timeout. Không dùng kết quả tập trung để xóa failure của green-4 hoặc thay chứng nhận toàn suite. Các artifact tạm của JUnit đã bị quy trình dọn test xóa; vì vậy không có stderr javac gốc để xác nhận nguyên nhân compile failure của green-4.

## Cách đọc báo cáo

`run-status.json` ghi riêng việc chạy pipeline, giải điều kiện, tạo chương trình kiểm tra, biên dịch/chạy lại và mức bằng chứng đối chiếu. `input-N` ghi nguồn là đầu vào ban đầu (`seed`) hoặc query SAT cụ thể. Không có query thì solver là `NOT_RUN`. Java gốc trả đúng kết quả vẫn chỉ cho oracle `PARTIAL`, vì chưa đo nhánh độc lập.

Ví dụ: lỗi biên dịch driver làm compile `FAIL`, replay/oracle `NOT_RUN`; đáp án cố tình sai phải làm replay/oracle `FAIL`. Kiểu chưa hỗ trợ có process `UNSUPPORTED`, không được thay bằng giá trị giả. Khi chạm giới hạn đường đi, exploration là `PARTIAL` dù những đầu vào đã chạy đều đúng. Báo cáo chỉ bảo đảm được ghi cho lỗi kiểm soát được sau khi tạo output mới và nơi lưu còn ghi được; không bảo đảm trước lỗi đường dẫn, hard kill hoặc lỗi VM nghiêm trọng.

Đây chưa phải manifest evidence đầy đủ hay chứng nhận coverage. Hai skill đã dẫn tới việc giữ nguyên mọi run lỗi, đối chiếu Java thật và không nâng kết quả test/checksum thành phê duyệt milestone.

## Kết quả chốt của phần thay đổi

[Run green-5](runs/m2-stages-green-5/summary.json) đạt **53 tests, không failure/error/skip**; gồm 15 frontend, 22 primitive, tám long và tám reporting. Sau lần focused recheck không sửa source/expected values; source trong `finaltool/src` khớp bản build lưu lại. Maven hoàn tất khoảng 50 giây ở run này; điều đó không xóa các lỗi/timeout trước hoặc chứng nhận SLA.

- 20 hàm/case chạy hai lần, tổng 40 CLI và **88 lượt Java replay**, giữ query, driver, log, receipt và đầu vào. Con số này là lượt thực thi, không phải 88 đầu vào duy nhất hay tỷ lệ phủ nhánh.
- [Kiểm tra báo cáo](runs/m2-stages-validation/reports.json): 40 báo cáo, 88 inputs khớp artifact về nguồn SAT/seed, compile/replay receipts và trạng thái từng bước. Verdict `CONSISTENT_NOT_CERTIFIED`: chỉ kiểm tra nhất quán, không phải xác thực nguồn hay semantic oracle độc lập.
- [Hai tình huống lỗi](runs/m2-stages-controls/summary.json): private method gây lỗi javac thật, compile FAIL/replay NOT_RUN/oracle NOT_RUN; double chưa hỗ trợ bị từ chối explicit. Cả hai CLI exit 1 như dự kiến; kiểm tra âm đạt không có nghĩa chương trình lỗi chạy thành công.
- [So sánh hai lần chạy](runs/m2-stages-validation/comparison.json): **502 cặp file được chọn giống từng byte**, gồm `run-status.json`; không bỏ giá trị cụ thể. Chưa phải determinism gate toàn hệ thống/năm lần M6.
- Domain compile/scanner và bốn vùng baseline đạt. [Seal các run lỗi](runs/m2-stages-failure-validation/summary.json) và [seal/kiểm tra run cuối](runs/m2-stages-validation/summary.json) giữ command, receipt và hash công cụ. Hash chỉ chứng minh byte không đổi từ lúc chốt, không thay Java oracle.

Ví dụ dễ đọc: [báo cáo phép chia, gồm đầu vào gây ArithmeticException](runs/m2-stages-green-5/long-division-1/run-status.json), [lỗi biên dịch chương trình kiểm tra](runs/m2-stages-controls/inaccessible/run-status.json). `driver PASS` nói biên dịch/chạy đối chiếu thành công; `oracle PARTIAL` nhắc rằng chưa đo nhánh Java gốc độc lập.

Lệnh chạy lại (dùng tên output mới):

```sh
python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-STAGES-NEW
python3 -B acceptance/harness/run_stage_controls.py acceptance/runs/m2-STAGES-NEW acceptance/runs/m2-CONTROLS-NEW
python3 -B acceptance/harness/validate_stage_reports.py acceptance/runs/m2-STAGES-NEW acceptance/runs/m2-REPORTS-NEW.json
```

Các run cuối được chạy ngoài sandbox trên fixture repository đã biết; không chứng nhận xử lý an toàn source bên ngoài. Không thay đổi Java numeric semantics, oracle phê duyệt, dependency hoặc quyền M6–M7. M2 còn CFG đầy đủ, trace nhánh độc lập và full evidence/result contract; chưa chuyển M3. Không có quyết định mới cần người dùng trả lời cho phần tiếp theo trong phạm vi đã duyệt.
