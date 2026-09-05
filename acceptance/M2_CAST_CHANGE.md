# M2 — explicit narrowing expressions

Phạm vi: tiếp tục M2 theo Mức A/D01/D04/D12, RC-4/5 và A04/A05; không chuyển M3. Bổ sung biểu thức cast giữa int và byte/short/char, bao gồm lồng cast và tính toán sau cast, trong hàm có tham số/kết quả/biến cục bộ int/boolean. Chưa hỗ trợ lưu trữ/tham số/kết quả kiểu hẹp, long hoặc float/double.

Invariant: JLS Java 11 §5.1.3 giữ 8/16 bit thấp; byte/short có dấu, char không dấu. Giá trị sau cast được biểu diễn bằng int32 đã mở rộng đúng dấu trong IR, không xóa cast. Operand có side effect được đánh giá đúng một lần; điều kiện bỏ qua không chạy operand. Các lớp bị tác động: frontend lowering, concrete execution, solver encoding, tests/harness. Driver vẫn nhận/trả int/boolean.

Nguồn: cache `references/cache/2026-09-03-v3/jls-5.html`, §5.1.3 và §5.6; bộ FeatureCandidates.java đã duyệt có `(byte)(127 + 1) == -128`. Giữ nguyên catalog và approval-v1 hashes. Những boundary tests mới là kiểm tra dẫn xuất từ D01/JLS và đối chiếu Java gốc, không gán lời phê duyệt riêng cho từng fixture mới hoặc thay đổi oracle đã duyệt.

Trước sửa: snapshot `runs/m2-casts-before.json`; các snapshot bảo vệ tại `runs/m2-start/` đã được verify trước lượt này. `.DS_Store` và ba legacy source dirty không thuộc thay đổi.

Test dự kiến: byte/short/char min/max/zero và int min/max, cast lồng nhau, promotion sau cast, side effects/short circuit, solver phủ nhánh cast và negative control bỏ cast/sai dấu. Lần trước phải thất bại vì unsupported cast/solver operator, không phải compiler/setup failure. Lưu run mới cho trước/sau sửa; M2 vẫn chưa hoàn thành vì còn long/typed storage và CFG/branch trace độc lập.

## Kết quả thực tế

- [Trước sửa](runs/m2-casts-red/tests/stdout.txt): 32 tests, 1 failure + 3 errors. Ba test dừng ở `UNSUPPORTED_M2_TYPE`/`CastExpression`; test solver nhận ERROR thay vì UNSAT. Build/biên dịch source test thành công: đây là capability thiếu, không phải lỗi cài đặt hay bằng chứng engine từng âm thầm trả sai số.
- [Sau sửa](runs/m2-casts-green/summary.json): 32 tests đạt (15 M1 + 17 M2), 0 failures/errors/skips. Có 11 giá trị biên × 3 casts kiểm tra solver với Java; 11 lượt replay tổng casts, 4 lượt replay cast lồng và tăng biến; tìm được cả hai kết quả nhánh cast. Negative controls bác bỏ byte không đổi dấu và char bị mở rộng có dấu.
- Harness chạy 4 corpus cũ + 4 hàm mới, mỗi hàm hai process mới: **42 lượt Java replay** được lưu artifacts, gồm 26 lượt corpus và 16 lượt casts; không cộng lượt test tạm vào con số này. Tất cả compile/replay assertions đạt. [Fixture mới](fixtures/NarrowingExpressions.java) nằm ngoài corpus baseline.
- [So sánh giới hạn](runs/m2-casts-green-review.json): 245 cặp file mô hình/constraints/model/driver/values/results giống từng byte. Không phải chứng nhận toàn bộ determinism hoặc original branch trace.
- Bốn vùng bảo vệ không đổi; domain compile độc lập và scanner đạt. [Kiểm tra evidence](runs/m2-casts-validation/summary.json) lưu tool hashes, commands/receipts và verify hai seal. Control thiếu đầu vào bị từ chối, không sinh báo cáo rỗng có vẻ thành công. Seals chỉ bảo vệ từ thời điểm chốt, không chứng minh semantic truth.

Lệnh chính: `python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-casts-red` (trước sửa), rồi `python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-casts-green` (sau sửa). Source/POM của mỗi lần được giữ trong `build/`; không chỉnh run cũ. Summary sau sửa: `python3 -B acceptance/harness/summarize_m2.py acceptance/runs/m2-casts-green acceptance/runs/m2-casts-green-review.json narrow-byteBranch narrow-shortBranch narrow-charBranch narrow-effects`.

Stage kết luận: process/compile/replay đầu ra đạt trong các lần được lưu; solver SAT/UNSAT và giá trị cast đã kiểm tra trên tập test trên; **oracle phủ nhánh/gate A03–A05 toàn M2 vẫn PARTIAL**, evidence bundle đầy đủ chưa sản xuất. Test short-circuit cũ chạy lại đạt, nhưng chưa bổ sung test chuyên biệt cast nằm trong operand bị bỏ qua. Không khai báo mọi composition/kiểu hẹp đã được chứng nhận. Hai skill buộc giữ red run và phân biệt thiếu capability với lỗi setup, không sửa expected answer để test xanh.
