# Quy trình evidence tinh gọn — 30/11/2026

Áp dụng cho công việc tiếp theo trong phạm vi quyền hiện hành. Chính sách này
không thay đổi oracle, semantics, acceptance criteria, D01–D17, hoặc quyền
M6–M7. Authority: [FINAL_APPROVAL.md](../FINAL_APPROVAL.md), mục 30/11/2026.

- Mỗi thay đổi có một báo cáo chính liên kết đến artifact và nêu phạm vi,
  verdict theo stage, limitations và trạng thái gate; các tài liệu khác liên kết
  đến báo cáo đó thay vì sao chép nội dung.
- Trước mỗi thay đổi chọn reproducer, negative controls và neighboring tests theo
  dependency; chạy focused feedback trong quá trình sửa. Selected feedback không
  phải full gate. Chạy regression/full profile khi cần cho revision cuối theo
  workflow và acceptance hiện hành; không tự giảm repeat bắt buộc.
- Dùng chung một cặp protected snapshots cho cùng khoảng thay đổi, khi phạm vi
  roots và interval thực sự trùng nhau; mỗi run vẫn có output mới. Chỉ tái dùng
  kết quả khi checker, artifacts và contract liên quan có identity không đổi.
  Docs/checker-only không tự kích hoạt full Java regression; chạy checker và
  controls chịu ảnh hưởng. Ghi rõ command, scope, kết quả và giới hạn.
- Giữ tối thiểu source/config/toolchain/oracle identities, command và exit code,
  stage verdicts, semantic artifacts, failure/partial, original replay và bằng
  chứng cần cho claim/gate. Không gom semantic differences vào telemetry, không
  tái tạo artifact thiếu và không coi hash pass là semantic pass.
- Ưu tiên giữ bundle đầy đủ của gate có giá trị lâu dài, chứng cứ đại diện theo
  capability và các failure/partial còn cần điều tra. Một receipt tổng hợp đủ
  cho lượt lịch sử đã bị thay thế nếu raw artifact của lượt đó không còn cần cho
  kiểm định. Cache, workspace, build và log trung gian chỉ giữ khi được runtime,
  validator hoặc repro đang dùng. Corpus, spike và manifest là baseline.
- Khi tỉa evidence đã lưu theo chỉ thị người dùng, ghi phần giữ lại, mức giảm
  và những validator lịch sử mất đầu vào. Xem [lần dọn 30/11](EVIDENCE_RETENTION_20261130.md).
- A09 vẫn yêu cầu năm fresh-process runs trong phạm vi gate M6; Mức B vẫn độc
  lập. Không ghi milestone acceptance từ chính sách vận hành này.
