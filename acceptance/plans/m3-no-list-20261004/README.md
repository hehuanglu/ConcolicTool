# Hoàn thiện M3 không List và chuẩn hoá experienceData

Ngày lập: 04/10/2026. Revision: proposal-v1. **Audit + kế hoạch; chưa triển khai, chưa nghiệm thu.**

## Quyết định được đề xuất

Ưu tiên sửa độ tin cậy của phép đo và chẩn đoán, đóng lỗi symbolic đã thấy, giảm chi phí replay, rồi mới tối ưu độ phủ theo từng nhóm method. Không bắt đầu bằng chạy lại toàn bộ data hoặc mở thêm hàng loạt API.

Đích của đợt này gọi là **M3-NL technical closure**: reference/codec, String, mảng integral 1D, wrapper/Math trong profile đã có, không phát triển List. M3/A06 lịch sử vẫn chứa List; vì vậy báo cáo phải tách `M3-NL_READY` với `M3_FULL_PENDING_LIST`, không đổi nghĩa milestone cũ. Test List hiện có vẫn là regression của shared code; lỗi List mới phải hiện thành dependency, không tắt test để xanh.

**Data đạt chuẩn** khi mọi declaration có quyết định phạm vi, mọi method thuộc scope vẫn nằm trong tập bắt buộc dù tool đang lỗi, và từng goal thiếu phủ có bằng chứng phân loại. Không thể cam kết 100% branch/path coverage trong bounds hiện tại; cũng không thể chấp nhận “do thuật toán” chỉ vì chưa tìm ra bug.

## Điểm xuất phát đã kiểm tra

- 141 Java files, 272 declarations, 22 files khác; lần trước chọn 50 methods, 100 method-mode attempts.
- Review cuối: 67 mode có observed bounded coverage, 33 ERROR. **67 không có nghĩa 67 mode phủ hết**: chỉ 10 BRANCH và 11 MCDC hiển thị 100%; 17 MCDC hiển thị 0%.
- 33 ERROR được chia theo triệu chứng: 8 checker CRLF; 2 thiếu actual typed outcome; 4 prefix mismatch; 17 compile replay không hoàn tất; 2 solver UNKNOWN. Đây không phải 33 root causes độc lập.
- 83 files source/test hiện tại khớp manifest source của build `experience-data-20261003-01/final-full-v2`. Build đó báo full JUnit 236/0/0/0. Không có Java/Maven rerun trong audit này.
- Hai skill JCAT bản cài và bản repository khớp SHA-256. Chúng đã có quy trình tốt; khoảng trống nằm ở contract dữ liệu, khả năng giải thích lỗi và điều phối thực hiện.

## Cách dùng gói này

1. Đọc [AUDIT.md](AUDIT.md) để hiểu nguyên nhân chọn thứ tự và giới hạn bằng chứng.
2. Đọc [CONTRACTS.md](CONTRACTS.md) để chốt scope, chuẩn data và chuẩn kết luận lỗi/coverage.
3. Giao từng gói trong [WORK_PACKAGES.md](WORK_PACKAGES.md) cho Sol. Mỗi gói có dependency, vùng sửa, kiểm tra và điều kiện bàn giao.
4. Dùng [audit/declaration-review-ledger.json](audit/declaration-review-ledger.json) làm đầu vào rà soát **đủ 272 declarations**. Đây là ledger lập kế hoạch, không phải bộ data đã chuẩn hoá hoặc oracle đã duyệt.
5. Số đo đọc lại và hashes nằm tại [audit/summary.json](audit/summary.json), [audit/input-hashes-before.json](audit/input-hashes-before.json); script [audit_inventory.py](audit_inventory.py) chỉ đọc evidence cũ và từ chối ghi đè outputs đã có.

## Thứ tự uỷ quyền đề nghị

`P0 scope/current-state → P1 data contract → P2 checker → P3 typed replay → P4 diagnostic closure → P5 symbolic repair → P6 replay cost → P7 corpus freeze → P8 coverage iterations → P9 final closure`.

P1 dùng lại survey đã có, không chạy benchmark; P2 không phụ thuộc P3 và không cần chạy Java. P5 có thể lấy reproducer từ lỗi cũ ngay khi P4 có bundle tối thiểu. P6 chỉ được tích hợp tối ưu sau correctness controls. Tập lỗi bất kỳ phát hiện sớm có thể được đưa về đúng gói, không cần chờ cả dây chuyền mới ghi bug.

Giao **P0–P2 trước**, sau đó P3–P5; đo lại trước khi chọn mức đầu tư P6 và chiến dịch P8. Đây là thứ tự tối ưu theo bằng chứng hiện có, không phải yêu cầu xin duyệt lại các quyền kỹ thuật M3 đã được ghi nhận.

## Chi phí và điều kiện dừng

Lượt evaluation cũ có 100 attempts: tổng duration receipts 38,57 phút; khoảng first-start → last-end 39,17 phút. Riêng compile receipts cộng 25,99 phút, xấp xỉ 67,4% tổng attempt time; replay receipts 5,56 phút. Các thời gian con đã nằm trong attempt time, không cộng thêm.

Các phase full JUnit / M2 / RSA / wrapper / additive API đã lưu lần lượt khoảng 34,1 / 19,3 / 20,5 / 12,2 / 3,8 phút. Tổng tham chiếu khoảng 89,9 phút; chúng không phải một benchmark liên tục, chưa gồm mọi snapshot/validator/control và không dự báo SLA. Một full gate + data sweep vì vậy đủ đắt để tránh lặp sau mỗi patch nhỏ.

Dùng vòng nhỏ 1 reproducer + controls + neighbors; full gate khi chốt revision tích hợp. Không sửa code sau full gate rồi tái dùng kết quả cho source mới. Checker/docs-only dùng checker controls và revalidate artifacts đủ điều kiện, không mặc định chạy lại engine. Không tăng bounds/timeouts hay loại method khó để tiết kiệm chi phí.

Chưa có dữ liệu token/cost theo Sol task nên không đưa tổng tiền hoặc ngày hoàn thành giả. Mỗi gói bàn giao ghi thời gian thực, số build/query/replay, nguyên nhân retry và còn gì chưa biết. Sau P0–P5 dùng các số đo này để ước lượng phần còn lại. Timebox điều tra đề xuất: sau hai giả thuyết không được evidence ủng hộ, dừng sửa thử, cập nhật unknown và chọn phép đo tiếp theo; không dừng toàn dự án nếu còn việc độc lập.

Kiểm tra bàn giao: [verification receipt](audit/verification.json) ghi 4.467 pre-existing input hashes không đổi và bốn protected snapshots UNCHANGED; checker legacy giữ LEGACY_INCOMPLETE đúng contract, lexical domain scan không thấy direct JDT/Z3 references. Đây là audit read-only, không phải fresh semantic pass.
