# Audit và sửa hướng dẫn chạy — 27/09/2026

## Kết luận và phạm vi

Nguồn phát triển hiện hành là `finaltool/src` + `finaltool/pom.xml`. So sánh toàn bộ 36 file source/test và POM với snapshot `m2-closure-final-v2-20260927/build` không có khác biệt, không có file snapshot thừa. Không có cơ sở dùng Git HEAD cũ để rollback tất cả thay đổi M2 đã được ủy quyền. Đối chiếu này xác nhận identity source, không phải audit chứng minh mọi ngữ nghĩa Java 11.

Lượt này kiểm tra source identity, entry point/arguments, frontend/runtime constraints, Maven POM/cache, raw stage reports, saved test reports và hướng dẫn sử dụng; không thực hiện review ngữ nghĩa đầy đủ từng dòng engine. Báo cáo gate kỹ thuật giữ nguyên kết luận scoped; raw `fullM2=INCOMPLETE` không được sửa thành PASS.

## Những điểm đã sửa

1. README trước dùng Maven cache mặc định, trong khi receipt build cuối dùng cache riêng có `com.microsoft:z3:4.16.0`. Lệnh mới chỉ đúng cho môi trường/cache được nêu rõ; không giả định clone mới sẽ build ngay.
2. Các lượt demo trước dùng classes từ snapshot acceptance. Đó là lượt chạy bản đã lưu, không phải build source hiện hành. Lượt sửa này compile 21 source files vào `finaltool/target/classes`, rồi chạy main với classes vừa compile.
3. Lời báo cáo trước nói chạy qua Terminal VS Code không chính xác cho lượt `cli-branch-02`: command được thực thi bằng exec shell sau khi thao tác UI chưa xác nhận được. Không lấy UI attempt làm bằng chứng chạy thành công.
4. Đã bỏ `.vscode/settings.json` do assistant thêm; nó loại trừ toàn bộ original-tool/corpus và nhiều thư mục khỏi Java import mà chưa xác nhận IDE hết lỗi. Hướng dẫn chuẩn là mở riêng Maven project `finaltool/` và chạy CLI đủ arguments. Chưa chứng nhận nút Run/Debug của Java extension hoạt động; lượt này không kiểm tra IDE.
5. README phân biệt Java frontend với giao diện web, generated input/Java assertion runner với JUnit suite xuất sẵn, model replay với independent semantic oracle. Chưa có frontend/API upload-to-result của engine mới.
6. Thêm input mẫu riêng `finaltool/examples/primitive/`, không dùng fixture/output transient làm project chuẩn. Đồng bộ README finaltool để tránh thông tin primitive/trace lỗi thời.

## Bằng chứng

- [Source identity audit](source-audit.json): all source/test files + POM match saved final build.
- [Build receipt](build-receipt.json), [stdout](build-stdout.txt), [stderr](build-stderr.txt): offline Maven compile và dependency classpath, exit 0. Lượt này không chạy JUnit lại.
- Saved JUnit XML tại `../../runs/m2-closure-final-v2-20260927/surefire-reports/`: 143 tests, 0 errors/failures/skipped, đã đọc tổng số từ XML; không chỉ chép số narrative.
- [CLI receipt](cli-receipt.json), [stdout](cli-stdout.txt), [stderr](cli-stderr.txt), [raw report](canonical-cli/run-status.json): fresh demo từ classes source hiện hành. Kết quả cụ thể bên dưới.
- `before.patch` và `before-status.txt` ghi trạng thái trước khi sửa tài liệu/config. Bản sao thư mục `before/` đã được dọn ngày 30/11/2026.

## Giới hạn integrity lịch sử

Git status đầu lượt cho thấy 46 tracked class files trong `acceptance/runs/m2-casts-red/build/target/` khác HEAD. Chưa xác định lần ghi hoặc tác giả bằng Git diff; không được kết luận snapshot lịch sử bất biến toàn repo. Danh sách ở `documentation-check.json`. Giữ nguyên hiện trạng để điều tra provenance, không ghi đè bằng bản HEAD rồi gọi đó là evidence gốc đã được bảo toàn.

Snapshot corpus/spike-results/CORPUS_MANIFEST.md của lượt này chỉ chứng minh chúng không đổi trong lượt sửa này; không chứng minh mọi lượt trước đã bảo toàn. Run/demo cũ được giữ nguyên.

## Kết quả fresh demo

CLI exit 0; 4 input hoàn tất. Process/solver/materialization/driver: {"process": "PASS", "solver": "PASS", "materialization": "PASS", "driver": "PASS", "oracle": "PARTIAL"}. Witness 4/4 CFG edge goals; fullM2=INCOMPLETE. Không suy ra semantic certification hoặc user sign-off từ lần smoke này.
