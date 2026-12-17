# JCAT finaltool

Đây là engine đang phát triển cho Java 11, CLI primitive M2. Entry point: `jcat.cli.PrimitiveCheck`. Package frontend là parser/JDT. Trang web cục bộ tại `tools/frontend.html`, server `tools/serve_frontend.py` bọc CLI để upload một file → chọn method → Run → xem/tải báo cáo; chưa là dịch vụ M6 đã nghiệm thu.

Hướng dẫn build, cache dependencies, chuẩn bị source, CLI arguments, output và cách đọc giới hạn nằm trong [README của repository](../README.md). Mở riêng `finaltool/` trong Java IDE để tránh import source snapshots acceptance.

- Engine: `src/main/java/jcat/`.
- Regression: `src/test/java/`; Maven reports: `target/surefire-reports/`.
- Input ví dụ: `examples/primitive/src/main/java/demo/Calculator.java`.
- Evidence lịch sử nằm trong `../acceptance/runs/`. CLI Java ghi vào thư mục output được truyền lúc gọi.
- `tools/serve_frontend.py` nhận HTTP và phục vụ trang web. `tools/frontend_jobs.py` quản lý upload, khám phá method và hàng đợi chạy.
- `tools/run_report.py` đọc và định dạng kết quả. `tools/local_runtime.py` dùng chung cho build, cấu hình thư mục và chạy subprocess.
- Cache, thư viện JNI và output mặc định của hai công cụ Python nằm trong `.local/`.

CLI hỗ trợ static và instance primitive methods trong scope đã kiểm định; return `void` được ghi riêng, không tạo value giả. Instance cần constructor không tham số truy cập được và body không dùng fields/calls. Các stages process/solver/materialization/driver được báo riêng; oracle vẫn PARTIAL và fullM2 vẫn INCOMPLETE. Replay Java thành công, witness một cạnh hoặc khớp hash không tự chứng nhận đầy đủ semantics/coverage. Xem [báo cáo M2](../acceptance/M2_CLOSURE_RESULTS_20260927.md).

Báo cáo cuối: từ root repository chạy `python3 -B finaltool/tools/run_report.py --coverage BRANCH` (hoặc MCDC). Runner tạo `report.md`, `report.json`, metrics và raw artifacts trong output mới. Xem README root để đổi project/method và hiểu cách đo.

Frontend: từ root chạy `python3 -B finaltool/tools/serve_frontend.py`, đợi dòng `FRONTEND=`, mở http://127.0.0.1:8787. Nhấn **Nạp ví dụ chạy được**, **Nạp ví dụ void/instance** hoặc chọn file Java của bạn, chọn method, BRANCH/MCDC và **Run**. Các file được lưu ở `.local/runs/frontend-session-*/upload-<id>/`; mỗi lượt có output riêng. Frontend chạy cùng profile với CLI, bao gồm [mảng `int`, `long` và `boolean` nhiều chiều](../JAVA_SEMANTICS_PROFILE.md#mảng-int-nhiều-chiều--01122026). Method chưa đủ điều kiện vẫn hiện nhưng nút Run bị khóa kèm lý do. Diagnostic của file không làm lỗi bước chọn method nếu Java vẫn parse/bind được.

Bounded CLI checkpoint wbm-v1 mở Integer/Boolean/Character reference records và
27 exact wrapper/integral Math signatures. Scope, conversions, cache identity
guards và exclusions được ghi trong [matrix](../acceptance/profiles/wrapper-math-context-v1.json)
và [closure report](../acceptance/INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md).
List<Integer> vẫn chỉ size/get; đây không là general Object/container support.
Frontend eligibility có profile riêng; CLI capability không tự mở UI hoặc real projects.

Exploration extension: `ConcolicExplorer` remains the compatible facade; the default
algorithm now lives in `jcat.domain.exploration.algorithms.PrefixNegationExplorer`.
New callers can register/select implementations through a caller-owned immutable
registry. See [structure and extension guide](docs/exploration.md).

Default CLI exploration now has a120s budget and returns verified partial results on exhaustion. See [execution budget and concrete display](docs/execution-budget.md) for the separate replay allowance, report fields and CFG pinch controls.

Both built-ins are selectable from Java, CLI/report runner and the localhost
exploration dropdown: `prefix-negation` remains default;
`legacy-coverage-directed` uses missing goals, seeded weighted DFS and verified
observed prefixes. Use `--exploration legacy-coverage-directed` with
`PrimitiveCheck` or `tools/run_report.py`; `--list-exploration` on the CLI returns
installed IDs/policies. See [selection, contracts and evidence](docs/exploration.md).
