# Evidence giữ lại — 30/11/2026

Đợt dọn theo chỉ thị trong [sổ phê duyệt](../FINAL_APPROVAL.md) giữ bằng chứng có thể kiểm tra lại cho các mốc chính, các trường hợp đại diện và đầu vào mà công cụ còn dùng.

## Kết quả đo và kiểm tra

- `acceptance/runs/` giảm từ **23.043.640 KiB (21.98 GiB)** xuống **364.292 KiB (356 MiB)** theo `du -sk`. Mức giảm **21.63 GiB (98.4%)**. Bản gzip, các bộ synthetic cũ và bản đóng gói M0 đầu nằm ngoài phép đo này.
- Đã đối chiếu SHA-256 của corpus, spike và corpus manifest với snapshot trước khi dọn. Audit spike vẫn `LEGACY_INCOMPLETE`. Validator đọc 18 bundle M0 v2, tất cả vẫn `INCOMPLETE` như trước.
- Kiểm tra A03 đọc lại 176 lượt lưu với 88 cấu hình. Kết quả `CONSISTENT_CANDIDATE_NOT_CERTIFIED`, với 46 lượt coverage partial. Cả 39 checker tests và 11 scalar-linkage controls đều qua.
- Cặp BRANCH/MCDC giữ lại qua kiểm tra integrity và CFG. Phạm vi kiểm tra là artifact đã lưu và checker, nên kết quả chỉ xác nhận tính nhất quán của chúng. [Danh mục và kết quả kiểm tra](evidence-retention-20261130.json).

## Các bộ cần tra cứu

- **Baseline và M0.** Corpus, spike, manifest, oracle đã duyệt và bản đóng gói M0 v2. Kết quả lần đóng gói đầu còn ở summary. [Corpus manifest](../CORPUS_MANIFEST.md) · [M0 report](M0_REPORT.md) · [M0 v2](bundles/m0-002-v2/validation-summary.json)
- **M2.** Full profile 176 lượt, supplement 84 lượt, golden v4 và báo cáo đóng gate kỹ thuật. Ma trận emission cũ còn phục vụ các bài kiểm tra A03 và profile planning. [Gate kỹ thuật M2](M2_CLOSURE_RESULTS_20260927.md) · [Full profile](runs/m2-closure-full-profile-20260927/summary.json) · [Supplement](runs/m2-closure-supplement-20260927/summary.json)
- **M3 và các lỗi còn giá trị điều tra.** Scope ledger, các verdict theo stage, bản đánh giá giới hạn tài nguyên và các mẫu raw dùng trong checker tests. [Trạng thái M3-NL](status/m3-nl-current.json) · [Verdict theo stage](runs/m3-nl-bounds-20261005-01/stage-verdicts-final.json)
- **Frontend và exploration.** Kết quả tổng hợp của regression theo revision, quan sát UI, receipts HTTP trên localhost và một cặp BRANCH/MCDC có CFG, solver artifacts và Java replay. Benchmark metrics còn lưu thuộc lượt feedback. [Frontend validation](runs/frontend-budget-20261008-01/final-validation.json) · [Exploration gates](runs/legacy-directed-20261008-01/p7-gates/summary.json) · [BRANCH](runs/legacy-directed-20261008-01/directed-profiles/rsa/M3Checkpoint-byteGuard-BRANCH-1/run-status.json) · [MCDC](runs/legacy-directed-20261008-01/directed-profiles/rsa/M3Checkpoint-byteGuard-MCDC-1/run-status.json)
- **Dữ liệu vận hành.** Maven cache theo đường dẫn mặc định của frontend/report CLI, mã nguồn upload, fixtures, acceptance configs và các file tracked đang có thay đổi cục bộ.

## Ảnh hưởng của việc dọn

Đã bỏ workspace, bản build và cache thừa, lượt feedback đã bị thay thế, bản đóng gói M0 đầu, output synthetic trùng lặp, raw telemetry và cả bốn solver logs nén từ lượt dọn trước. Rà soát trước đó đo 24.358.940 KiB trong `acceptance/runs/` trước khi nén bốn log và xác nhận hai cache của frontend-budget và legacy-directed trùng cấu trúc, nội dung. Hai cache đó đã được dọn.

Các báo cáo lịch sử giữ kết luận theo thời điểm chạy. Một số raw links và manifest lịch sử giờ thiếu đầu vào, nên việc kiểm định lại toàn bộ lượt cũ có thể cần tạo run mới. Snapshot lịch sử bao phủ `acceptance/runs/` sẽ thấy phần đã xóa. Git history vẫn lưu dữ liệu từng commit.
