# M0 — bảo toàn workflow tool gốc

Yêu cầu người dùng: “lưu ý: cố bám sát theo workflow của tool gốc / thực hiện theo plan”. Đây là ràng buộc triển khai, không mở rộng quyền Mức B.

Đích triển khai bản hoàn thiện theo yêu cầu tiếp theo: `/Users/hahoangloc/Working/JCAT/finaltool/`. Giữ legacy và evidence ngoài thư mục này; không tự chuyển baseline, overwrite bản cũ hoặc deploy dịch vụ. Các thành phần mới cần đường dẫn cấu hình theo installation root, không mang giả định độ sâu đường dẫn của harness legacy sang sản phẩm mới.

## Workflow giữ lại

### Ghi chú bổ sung — ưu tiên kiểm tra qua API, không tập trung UI

Yêu cầu nguyên văn: “ghi thêm note bổ sung: ko cần tập trung vào frontend, có thể chỉ gửi api request để check”. Áp dụng cho giao diện người dùng: không cần xây/chỉnh UI để kiểm định tool; ưu tiên gửi HTTP requests bằng curl, Postman hoặc test client và kiểm tra response cùng artifacts/kết quả thực tế. Giữ chuỗi preprocess project → chọn method/coverage → chạy kiểm tra → lấy kết quả của tool gốc.

“Semantic frontend” trong M1 là bộ đọc/phân tích source Java bằng JDT, không phải UI; phần này vẫn cần cho engine. API trả HTTP 200 không tự chứng minh test sinh ra đúng: vẫn phải kiểm tra kết quả, lỗi, coverage và bằng chứng theo tiêu chí đã duyệt. Ghi chú này không tự cấp quyền M6–M7 hoặc thay các gate; HTTP E2E của hai service vẫn thực hiện ở M6 khi được duyệt riêng.

README gốc mô tả preprocess qua upload-project-service (8020), rồi unit-testing-service (8006) nhận project/coverage/targetId. Trong engine: chọn method → parse/clone/instrument → CFG → concrete seed → symbolic exploration → compile/run driver → coverage/result. M0 gọi nguyên `CorpusRunner` → `ConcolicTestingWithStub4Libs.runFullConcolic(1, source, method, class, BRANCH)` như runner corpus gốc; không thay concolic bằng một symbolic engine khác.

M0 là adapter kiểm định nội bộ, không phải giao diện sản phẩm mới. Cả source Java gốc và engine snapshot hiện có được giữ riêng. Replay assertions trực tiếp trên source dùng làm oracle candidate, không thay thế pipeline sinh test. Không thay API/schema/coverage options của tool gốc trong M0; HTTP E2E vẫn thuộc M6.

## Những khác biệt có chủ đích của harness

- Mỗi invocation là process/cwd/output riêng; tạo layout `core-engine/cfg/...` cũ bên trong đó để giữ FilePath tương đối mà không ghi vào checkout.
- Build bản sao source hiện có bằng POM hiện có; tạo dependency classpath riêng bằng Maven, không phụ thuộc `/tmp/jcat-corpus-classpath.txt` đã mất. Không dùng build pass làm test pass.
- Input cho legacy nằm trong `/private/tmp/jcat-m0-<unique>/project/src/main/java`, giữ layout nông tương thích thao tác cắt 7 components ở `getRootProjectPath`. Đây là adapter cho giả định cũ, không phải fix RC-8. Source snapshot vẫn lưu trong evidence; đường dẫn workspace tạm được ghi lại và giữ để kiểm tra.
- Lượt m0-001 dùng đường dẫn sâu dưới acceptance/runs, làm legacy chọn nhầm source root. Đã dừng, giữ logs và xác minh baseline; m0-002 dùng layout đã sửa. Không lấy lỗi harness này làm regression semantics của engine.
- Deadline outer process 60 giây; timeout/cancel dừng process group và lưu receipt. Không tuyên bố legacy đã thực thi mọi bound/seed D08/D15.
- Capture artifacts cuối invocation trong cwd mới; không khôi phục constraints/models hay các artifact mỗi path mà legacy không emit. File thuộc run không có nghĩa đủ provenance từng stage/path.

## Chạy lại

```sh
python3 -B acceptance/harness/test_harness.py acceptance/runs/harness-tests-NEW
python3 -B acceptance/harness/run_m0.py --output acceptance/runs/m0-NEW --legacy
```

Output phải là child mới của acceptance/runs. Script chỉ dành cho catalog/source nội bộ đã review; không dùng để chạy project upload tùy ý. Cần JDK11/Maven dependencies đã có để build offline. Source corpus và engine gốc được snapshot trước/sau. Thư mục evidence và scratch không tự bị xóa.

## Gate

M0 chưa được nghiệm thu chỉ vì harness/candidate replay xanh. Oracle candidates cần người dùng duyệt, scope gap loop cần quyết định, và các artifacts chưa emit giữ trạng thái missing. M1 không bắt đầu trước exit gate M0.
