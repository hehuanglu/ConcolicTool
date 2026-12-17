# Nhóm 9 phương thức String

Phạm vi từ yêu cầu “implement nhóm 9”. D07, D15, A05 và A06 áp dụng. Registry
phân giải chín chữ ký instance với owner và descriptor chính xác. Domain mô
hình hóa nội dung như dãy UTF-16 và giữ reference riêng.

- `concat`, `subSequence`, `replace(char,char)`, `repeat` và `toString` xử lý
  các nhánh trả chính receiver, chuỗi rỗng canonical hoặc object mới theo Oracle
  JDK 11.0.27+8. `subSequence` mang kiểu khai báo `CharSequence` ở IR và
  kết quả replay, với node runtime kiểu `String`. Sinh input và dispatch
  chung cho interface `CharSequence` nằm ngoài phạm vi.
- `compareTo(String)` trả chênh lệch chính xác, `hashCode()` dùng số nguyên
  32-bit có wraparound. Hai overload `lastIndexOf` duyệt điểm bắt đầu khớp
  trong giới hạn UTF-16, kể cả điểm cuối chuỗi khi needle rỗng.
- Đầu ra của `concat` hoặc `repeat` vượt 16 UTF-16 units báo
  `PARTIAL/STRING_BOUND`. Count âm của `repeat` là
  `IllegalArgumentException`. Nguồn oracle là
  [Java SE 11 String](https://docs.oracle.com/en/java/javase/11/docs/api/java.base/java/lang/String.html)
  và replay trên source Java gốc với JDK của dự án.

[Red](red/process/stdout.txt) tái hiện thiếu model ở registry.
[Focused](verified/process/stdout.txt) đạt 3/3 test. Bộ riêng kiểm tra chín
phương thức qua Java replay, kiểm tra hai trường hợp vượt bound và đối chiếu sáu
kết quả solver với cả truy vấn SAT và phản chứng UNSAT. Lượt trung gian
[focused](focused/process/stdout.txt) phát hiện bước materialization chưa nhận
kiểu khai báo `CharSequence`. [Lệnh và hash đầu vào](verified/phase.json).

[Kiểm tra ranh giới](domain-boundary.json) xác nhận domain không tham chiếu trực
tiếp JDT hoặc Z3. Hash trước/sau khớp cho [corpus](corpus-verified.json),
[spike](spike-verified.json) và [manifest](manifest-verified.json).
Mức xác nhận của lượt này là bộ test riêng.
