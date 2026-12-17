# Sáu model tìm kiếm String

Phạm vi theo yêu cầu hiện tại “hoàn thiện nhóm 6” trong trao đổi đánh giá 20 chữ ký.
D07/D15 và A05/A06 áp dụng. Các chữ ký gồm contains(CharSequence) với đối số
String hoặc null, hai startsWith, endsWith và hai indexOf nhận String.
Index đo UTF-16 code units. Kết quả âm hoặc biên tuân theo Java, với nhánh
startsWith(null, offset) đối chiếu Oracle JDK 11.0.27+8-LTS-232 đã pin.
Oracle đối chiếu [Java SE 11 String](https://docs.oracle.com/en/java/javase/11/docs/api/java.base/java/lang/String.html)
và thực thi method Java gốc trên dữ liệu đã giải mã. Một kết quả sai bị loại qua
truy vấn phản chứng. Các overload khác và lớp CharSequence khác ngoài phạm vi.

Red tối thiểu là gọi contains(String) trên dữ liệu có UTF-16 surrogate. Kiểm tra
cùng StringSequenceSliceTest, StringObjectArgumentTest, LibraryRegistryTest và
toàn suite finaltool với Z3 4.16.0.
