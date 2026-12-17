# Frontend cục bộ — 27/09/2026

Theo yêu cầu người dùng trong task hiện tại: upload một file Java, chọn loại test, bấm Run, nhận kết quả; giao diện chữ đơn giản và bật để thử. Đây là phạm vi tiện ích chạy cục bộ đã được yêu cầu rõ ràng. Không ghi nhận phê duyệt toàn M6–M7, milestone signoff, merge/deploy/cutover.

## Thay đổi

- `finaltool/tools/serve_frontend.py`: HTTP server bind 127.0.0.1, một worker, mỗi upload/run có thư mục mới, giữ request/receipts/stdout/stderr. Dùng runner `run_report.py` hiện hành; không thay semantics hoặc oracle.
- `finaltool/tools/frontend.html`: file picker → danh sách method → BRANCH/MCDC → Run → test/outcome, coverage edges, MC/DC pairs, time/RSS/target timing, diagnostic và links Markdown/JSON/ZIP.
- `finaltool/tools/java/jcat/frontend/UploadMethods.java`: lấy package và danh sách method qua JDT và resolved bindings; signature thực dùng cho CLI. Constructors bị loại, overloads giữ descriptor riêng. Lowerer hiện hành cung cấp thông báo capability. Parse không chạy target source.
- `finaltool/tools/test_frontend.py`: HTTP checks trên server thực. README root/finaltool hướng dẫn thao tác, đường dẫn input/output và giới hạn.

Startup compile engine và helper bằng cache hiện có; helper dùng Java release 11, annotation processing tắt. Engine source không thay đổi trong lượt này. Không dùng build compile-only làm chứng nhận regression Java; bằng chứng của lượt này là adapter compile, HTTP checks và real pipeline/replays trên các cases bên dưới.

## Kiểm tra thực tế

Server đang chạy: `http://127.0.0.1:8787`.
Session: `acceptance/runs/frontend-live-20260927-v2`.

Browser đã thao tác nút Nạp ví dụ, chọn mode/Run, upload MyAtoi qua file chooser và kiểm tra kết quả render. Console không có warning/error khi kiểm tra. Trang được giữ mở cho user.

- Browser BRANCH: `upload-c6e56af0ad28438fbfd71fc60bed602c/run-3cd6d954ca224c05bf5c2cb26d46b41c/report/report.json`. Calculator: 4 tests, 4/4 CFG goal edges, tất cả replay/trace PASS. 22.744 giây; peak sampled tree RSS 261.20 MiB; tổng original method calls 2.679375 ms.
- HTTP MCDC: `upload-c9925949ef5644a1b2db7acd69f23057/run-33ac8e871de5472c8266f611140cbeef/report/report.json`. Calculator: 4 tests, 4/4 CFG edges, 2/2 condition witness pairs; tất cả replay/trace PASS.
- Browser MCDC: `upload-ee6b15043b00482698113b9ba56ffc07/run-42a1563cbd2b4471a7c129577c6813ed/report/report.json`. Calculator: 4 tests, 4/4 edges, 2/2 condition pairs; số liệu và cả hai bảng hiển thị thực. 24.109 giây; peak sampled tree RSS 284.52 MiB; tổng original method calls 2.739292 ms.
- Browser upload MyAtoi: `upload-fc05dee3e3114f358e4f66db524695fc/run-816a1216818c4036b661c6e69ff300b7/report/report.json`. Method đúng `com.thealgorithms.strings.MyAtoi#myAtoi(Ljava/lang/String;)I`; source SHA-256 `156110498def15b6b42f9a25d64f6e5f71b34cfc95d53783621ceb5b1579e238`, khớp file user. Process UNSUPPORTED_OBJECT_NULL/String; solver/materialization/driver/oracle NOT_RUN; không tests, coverage N/A, target time NOT_RUN. 12.926 giây; sampled tree RSS 261.27 MiB.

15 HTTP checks đạt, gồm malformed/empty Java, traversal filename, cross-origin, non-object JSON, resolved overloads và comment không bị nhận làm method, source hash, invalid method/mode, MCDC real replay và ZIP chứa báo cáo/source đúng bytes. Kết quả: `acceptance/runs/frontend-change-20260927/http-checks-v2/checks.json`, job JSON cùng thư mục. Pre-run input capture/commands/stdout/stderr/receipt: `http-capture-v2/`. Five existing Python report tests cũng đạt. Không rerun full Maven suite vì không đổi engine Java semantics/runner; đây không thay evidence closure M2.

## Preservation và giới hạn

Evidence skill snapshots trước execution: `acceptance/runs/frontend-change-20260927/before-0.json` (corpus), `before-1.json` (spike-results), `before-2.json` (CORPUS_MANIFEST). Verification sau các runs: tất cả UNCHANGED. User source không chỉnh sửa. Lần bật đầu bị sandbox chặn bind socket; giữ session lỗi `frontend-live-20260927`. Lần HTTP check đầu bị sandbox chặn connection; giữ `http-capture/` và `http-checks/`, không coi là product failure/pass. Sau quyền hệ thống, server và HTTP E2E chạy thật ở phiên v2.

Frontend chỉ là một-file/local wrapper của primitive capability. Không thêm String/calls/objects/arrays, dependency resolution, JUnit exporter, cancellation API hay capability release. Jobs được lưu trong RAM của phiên; artifacts trên đĩa được giữ. Chỉ một worker, tối đa 4 jobs kể cả đang chạy/chờ. Bounds/seed và stage/oracle verdicts giữ nguyên từ engine. Oracle primitive vẫn PARTIAL, raw fullM2 INCOMPLETE; các thành công trên không tự chứng nhận A09–A12/M6–M7 hoặc mọi Java 11 source.

## Sửa lỗi nạp `FibonacciNumbers.java` sau phản hồi người dùng

Nguồn thực: `/Users/hahoangloc/Working/Lab/ProjectsToTest/Algorithms-master/src/main/java/com/github/pedrovgs/problem7/FibonacciNumbers.java`, SHA-256 `91dfa93709b9d1068ff2b7e562efd202a8b5a045343d6ad6a8d281f99982bb3e`. Adapter trước đây trả lỗi upload khi JDT phát hiện `UNSUPPORTED_IMPLICIT_RECEIVER`, dù các binding của bốn method đã có. Bước discovery nay chỉ từ chối Java compile/unresolved binding errors; các diagnostic capability được giữ để hiển thị. Diagnostic trùng lặp được gộp. Instance methods nhận nhãn rõ `INSTANCE_METHOD_UNSUPPORTED` và Run bị khóa ở cả UI và API, tránh gọi engine rồi hiển thị lỗi `FRONTEND_DIAGNOSTICS` không liên quan method được chọn. Không thay frontend JDT hay primitive engine semantics.

Đã reload trang và upload đúng source trên browser: hiển thị bốn methods `getIterative(long)`, `getRecursive(long)`, `getRecursiveWithCaching(int)`, `validateInput(long)`; 0 method runnable, nút Run disabled và nêu lý do. Session đang chạy: `acceptance/runs/frontend-live-20260927-fibonacci-fixed-v2`. Kiểm tra HTTP với fixture instance/implicit-call và sample MCDC thật: `acceptance/runs/frontend-fibonacci-fixed-v2-checks/checks.json` (bao gồm chặn API Run cho instance method). Lượt chạy thật trước khi khóa Run được giữ tại session `frontend-live-20260927-fibonacci-final`, status process FAIL/coverage NOT_RUN do engine global diagnostic; không nâng thành test/coverage của Fibonacci.
