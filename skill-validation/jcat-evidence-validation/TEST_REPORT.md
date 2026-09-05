# jcat-evidence-validation — bằng chứng kiểm thử và sửa lỗi

Ngày: 2026-09-03. Phạm vi: tạo/cài skill và kiểm thử trình kiểm tra evidence; không triển khai engine/M0, không sửa oracle hoặc ghi nhận phê duyệt thay người dùng.

## Kết luận

Skill đã được tạo tại [bản nguồn trong repository](../../skills/jcat-evidence-validation/SKILL.md) và cài tại [thư mục skill cá nhân](/Users/hahoangloc/.codex/skills/jcat-evidence-validation/SKILL.md). Bốn file của bản cài có SHA-256 trùng bản nguồn. Helper chạy bằng Python standard library; không tự gọi Java/Maven/network hoặc execute nội dung manifest.

- Kiểm tra frontmatter bằng validator đi kèm: **PASS**, [receipt](quick-validate-pass-receipt.json).
- Lượt đầu: **40/42**, [summary](run-001/summary.json).
- Sau repair: **42/42**, [summary](run-002/summary.json).
- Chạy suite từ đường dẫn skill đã cài: **42/42**, [summary](run-003-installed/summary.json), [command/output/exit receipt](installed-tests-receipt.json).
- Áp dụng read-only trên 17 case spike thật: **LEGACY_INCOMPLETE**, exit 2 có chủ đích; không cấp semantic pass, [raw receipt](legacy-audit-receipt.json).

Đây là bằng chứng cho cấu trúc skill và hành vi CLI checker; **không phải chứng nhận semantics Java, hoàn tất M0 hoặc pass milestone**. Chưa thực hiện thử nghiệm tự động chọn skill bằng một model/session độc lập; đã kiểm tra thủ công hướng dẫn và thực thi commands của skill trên dữ liệu thật. Không tuyên bố automatic invocation đã được kiểm thử end-to-end.

## Hai lỗi thực tế và repair

1. **Bundle qua symlink chưa bị chặn.** Test `symlink-bundle` yêu cầu invalid nhưng bản đầu trả consistent. [Receipt lỗi](run-001/25-symlink-bundle.json). Sửa checker để kiểm tra symlink của manifest và toàn bộ parent path, không chỉ symlink ở artifact leaf. [Receipt sau sửa](run-002/25-symlink-bundle.json).
2. **So sánh run partial trả sai exit code.** Bản đầu trả invalid/1 thay vì incomplete/2. [Receipt lỗi](run-001/29-partial-comparison.json). Sửa `compare` giữ nguyên trạng thái incomplete và trả 2, không gọi đó là pass hay corrupt evidence. [Receipt sau sửa](run-002/29-partial-comparison.json).

Không đổi expected verdict để làm test xanh. Bản checker lỗi và test runner ban đầu được lưu tại [evidence.py](run-001/evidence.py) và [test_evidence.py](run-001/test_evidence.py); hash checker snapshot khớp `scriptSha256` trong summary lượt lỗi. Test fixtures và từng subprocess receipt được giữ riêng theo lượt, không ghi đè lịch sử lỗi.

## Coverage của 42 kiểm thử CLI

- Positive: bundle consistent, canonical comparison, snapshot/verify unchanged.
- Integrity: tamper/missing/empty artifact, stale run ID, role thiếu, hash sai, file dùng lại, path absolute/traversal/backslash, symlink file/bundle.
- Parsing: schema sai, malformed/duplicate/nonfinite JSON, stage set/status/object sai.
- Claim: caught internal error cùng PASS, review thiếu quote/reference hoặc sai oracle hash, replay sai provenance, partial không thành pass.
- Determinism: thiếu run, duplicate run ID, input context khác, canonical result khác.
- Baseline: refused overwrite, snapshot bên trong baseline, added/deleted/modified files và hidden files.
- Legacy: empty tree, missing log, caught error sau outer success.

Các fixtures là **synthetic validator tests**, gồm review/replay giả lập có nhãn rõ; không phải phê duyệt người dùng hay kết quả JCAT thật. Mỗi receipt lưu command, stdout/stderr, expected/actual exit, timestamp và verdict test. Tests gọi CLI qua subprocess, không chỉ kiểm tra wording trong SKILL.md.

## Áp dụng trên evidence thật và bảo toàn baseline

`legacy-audit spike-results` đọc 17 statuses: 13 declared `success`, 4 declared `crash`. Case `list-get-size` được giữ nguyên status cũ nhưng checker phát hiện sáu marker lỗi ép kiểu Z3 (dòng 36, 58, 75, 92, 109, 126) và result có null tại dòng 137; verdict toàn bộ là incomplete, không clean pass. Không sửa status/log để hợp thức hóa.

Snapshots được lấy **trước lượt legacy audit**, không phải trước khi tạo skill. Verify sau audit và installed tests cho thấy:

- 149 files dưới corpus không đổi: [before](baseline-before.json), [verify receipt](baseline-after-receipt.json).
- 76 files dưới spike-results không đổi: [before](spike-before.json), [verify receipt](spike-after-receipt.json).
- CORPUS_MANIFEST.md không đổi: [before](manifest-before.json), [verify receipt](manifest-after-receipt.json).

Không dùng các snapshots này để tuyên bố đã chứng minh bảo toàn dữ liệu trước thời điểm capture. Không rerun engine và không sửa code engine trong tác vụ skill này.

## Dependency của validator cấu trúc

Validator `quick_validate.py` đi kèm skill-creator cần PyYAML; Python hệ thống và bundled Python ban đầu đều thiếu package này. Hai lỗi đã lưu: [system Python](quick-validate-system-python-receipt.json), [bundled Python](quick-validate-bundled-python-receipt.json). Sau khi được phép truy cập mạng, cài PyYAML 6.0.2 vào `/private/tmp/jcat-skill-validator.MXdRwY` và chạy validator với PYTHONPATH tạm; không đổi dependency của JCAT. Skill/helper tạo ra không cần PyYAML để hoạt động. Thư mục tạm này có thể hết hạn; rerun validator cấu trúc cần môi trường có PyYAML.

## Giới hạn kiểm định

Hashes/run IDs là consistency checks, không chứng minh artifact do một producer đáng tin tạo ra. Các quote/location trong manifest cần người kiểm định đối chiếu log gốc; script không suy ra approval từ câu chữ. Replay receipt không thay thế chạy Java oracle thật. So sánh canonical bytes không chứng minh fresh JVM execution; log markers không liệt kê mọi lỗi. Các giới hạn này được nêu trong skill và contract, không bị che bằng nhãn PASS.

Để gọi lại: `$jcat-evidence-validation` kèm đường dẫn evidence và phạm vi cần kiểm tra. Với rerun hoặc repair engine, phải xác định quyền và nguồn bằng chứng trước; skill không tự cấp quyền đó.
