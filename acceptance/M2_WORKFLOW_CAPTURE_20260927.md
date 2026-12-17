# M2 — cải tiến preflight và draft capture, 27/09/2026

Đã cập nhật hai skill hiện có và bổ sung `harness/change_session.py`; không tạo
skill thứ ba vì cùng trách nhiệm với semantic-change/evidence-validation.
Không thay Java product, oracle, bounds hoặc acceptance gate. M2 vẫn INCOMPLETE.

## Vấn đề và thay đổi

- Preflight trước còn nạp lại cả bộ tài liệu. `docs` lưu bytes/hash và diff theo
  snapshot trước, chỉ in changed/unchanged. Nội dung chỉ được tái sử dụng nếu đã
  đọc trong conversation; approval/oracle mâu thuẫn phải kiểm tra nguồn gốc.
- Lượt A03 trước thiếu bản draft checker ở red. `run` chụp inputs **trước launch**,
  gồm file untracked do caller chỉ định, rồi lưu command/raw streams/receipt và
  phát hiện input đổi trong run. Không phục dựng artifact lịch sử còn thiếu.
- Bản cài của hai skill được cập nhật có guard so với bản trước và backup. Không
  chỉ sửa bản repository rồi để các lượt sau chạy skill cũ.

Hướng dẫn/commands chính nằm tại [M2_WORKFLOW.md](M2_WORKFLOW.md), không sao chép
toàn bộ quy trình vào báo cáo này. Output phải mới; protected baseline dùng chung
cho lát cắt vẫn phải snapshot/verify riêng. Helper không phải producer bundle,
approval parser hoặc semantic validator; inventory không tự bao phủ dependencies
ngoài các input khai báo và hai capture tools tự kèm.

## Kiểm tra và giới hạn

- 12 synthetic controls: snapshot trước child, giữ draft red sau sửa, raw streams
  và exit code, input mutation/deletion, timeout, launch error, output overwrite,
  missing/escape/duplicate input, symlink và previous snapshot corruption/deltas.
- CLI thực với child cố ý exit 7 giữ exit 7; input thiếu bị chặn trước launch.
- Thử `docs` trên tài liệu repository: lần tiếp theo không đổi 12 tài liệu, tổng
  111.240 bytes, không cần nạp lại nội dung vào context. Revision cuối bổ sung
  handoff vào danh sách; delta thật ghi nhận tài liệu thay đổi, không giả định
  snapshot cũ đã chứng minh đọc/duyệt.
- Python syntax, frontmatter giữ nguyên và local skill links đã kiểm tra. Không
  rerun Java/Maven vì đây là helper/prose-only. `quick_validate.py` của hệ thống
  thiếu PyYAML như lượt trước; không ghi nhận formatter đó đã pass.
- Bốn protected roots được verify bằng before snapshots: corpus, spike-results,
  manifest và source legacy. Receipt snapshot nhầm tên `SPIKE_RESULTS.md` bị
  missing đã giữ nguyên; snapshot source legacy bổ sung trước các thay đổi.

Raw evidence: [workflow-capture-20260927](runs/workflow-capture-20260927/).
`initial-draft/` lưu helper/test trước test đầu tiên; mỗi revision kiểm tra có
input snapshot riêng. Các red controls ở đây là lỗi cố ý, không phải lỗi M2.

Đây là giảm thao tác lặp và bịt lỗ hổng provenance có kiểm tra thực tế. Chưa có
phép đo đủ để kết luận M2 nhanh hơn bao nhiêu; lượt triển khai sản phẩm tiếp theo
cần ghi elapsed wall time, phạm vi tests và số lần đọc lặp để so sánh cùng scope.
