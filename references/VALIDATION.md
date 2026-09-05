# Kết quả chuẩn bị cache — 2026-09-03

**Đủ đầu vào tham chiếu để lập plan chi tiết M0–M5; không phải nghiệm thu M0.**

- 15/15 nguồn tải thành công qua HTTPS ở snapshot v3; có version/URL/timestamp/size/SHA-256. Giữ nguyên manifest lỗi v1 (DNS) và v2 (CA); sửa downloader dùng CA hệ thống, không tắt TLS.
- 9/9 kiểm tra đạt: hash cache; corpus/spike/manifest không đổi so snapshot bảo vệ đã có; fixture hợp lệ; từ chối tamper, missing file, manifest rỗng và ghi đè directory.
- Exact commands, stdout/stderr, exit codes và hashes công cụ/POM/JNI/JAR: [validation-2026-09-03.json](validation-2026-09-03.json). Negative controls chạy trên fixture tạm, không sửa cache thật.
- Không Maven build, không engine/corpus rerun, không sửa ba engine files đang dirty. Cache validator không phải evidence checker cho Java semantics; semantic status `NOT_CERTIFIED`.
- Approval ledger đã đồng bộ bằng nguyên văn user ở log dòng 1047. Mức A đã duyệt; Mức B chưa xin duyệt.

## Điểm chưa xác nhận / cần review khi lập plan

1. Chốt chính xác bốn String model signatures/overloads trong registry và oracle matrix; không suy ra toàn bộ API được hỗ trợ từ cache.
2. Review expected exceptions, null elements và boxing/unboxing ở từng fixture M0.
3. Native path và executable permission Z3 cần kiểm tra/sửa có evidence trước runtime smoke test; chưa chứng nhận dependency closure hoặc môi trường offline hoàn chỉnh.

Không có câu hỏi nào cần người dùng trả lời lại về D01–D17. Các chi tiết semantics còn thiếu phải được trình rõ trong plan/oracle review trước implementation liên quan, không tự chấp thuận bằng tài liệu này.
