# Level A — checkpoint implementation ngày 08/09/2026

Tiếp tục ngày 27/09/2026: [bounded queue/provenance và path budget](M2_QUEUE_CHANGE.md).
Checkpoint bên dưới là lịch sử; M2 còn cần đủ A03/A04/primitive A05.

Lượt tiếp tục chỉ M2: [recursive conditions/selectors và control contract v2](M2_CONDITIONS_CHANGE.md).
Các số liệu và phần thiếu bên dưới giữ làm checkpoint đầu vào lịch sử; báo cáo
mới ghi implementation, evidence và điểm tiếp tục sau lượt này. M2 chưa đóng gate.

## Phạm vi và kết luận

Tiếp tục yêu cầu hiện tại: plan cũ, chỉ Level A (M0–M5), không redesign,
không M6/M7. Nền Git là `a2f60aeb` trên `main`; thay đổi lượt này chưa commit.
Workflow preprocess → chọn method/coverage → concolic/driver/replay → result
không đổi. Legacy vẫn ở `original-tool/`; không sửa hoặc xoá legacy/baseline.

**Level A chưa hoàn thành.** Lượt này sửa các lỗi correctness có reproducer
trong M2, không triển khai M3–M5 trước khi M2 đủ gate của plan.
Không có quyết định mới hoặc quyền mới cần người dùng phê duyệt cho lát cắt này.

## Đối chiếu toàn bộ Level A với code

- **M0 / A01:** gate chuẩn bị/oracle đã có trong `M0_CLOSURE.md`; corpus,
  approval sidecar và harness tồn tại. Điều này không có nghĩa mọi run mới đã
  có full evidence bundle hoặc mọi capability Level A đã đúng.
- **M1 / A02:** `JdtFrontend`, `SourceRegistry`, `ProjectEnvironment`,
  `Semantics` có binding/signature/receiver/source identity và diagnostics;
  frontend tests nằm trong suite chạy lại. Domain compile độc lập không cần
  JDT/Z3. Parse được String/List/object/call không đồng nghĩa runtime hỗ trợ.
- **M2 / A03, A04, phần primitive A05 — còn thiếu:** static integral/boolean
  IR, solver adapter, CFG if/switch/loop/labeled controls, primitive encoders,
  original replay, selected branch replay và stage reports đã có. Commit nền
  đã có recursive lowering cho control descendants trong expression statements;
  handoff cũ mô tả chỉ root expression là không còn chính xác. Các tổ hợp còn
  lỗi được sửa bên dưới. Cần hoàn thiện golden/source mapping, nested control
  trong mọi vị trí condition/selector, danh sách coverage goals chưa đạt,
  full trace/evidence contract và kiểm định toàn profile trước khi đóng M2.
- **M3 / A05, A06 — chưa triển khai runtime:** `PrimitiveLowerer` vẫn từ chối
  reference/null và method invocation. Chưa có library registry thực thi
  String length/charAt/substring/equals, array/List size/content, typed reference
  codec, UTF-16/bounds/null/alias và negative dispatch replay.
- **M4 / A03, A07 — một phần loop dùng được, heap chưa có:** while/do/basic for,
  break/continue/labels đã có; bound 3 báo PARTIAL. Chưa enhanced-for array/List,
  ObjectId/FieldId/ArrayId memory, alias/field/shadow và path-fork heap isolation.
  Local map hiện tại không được quảng bá là bounded persistent heap.
- **M5 / A04, A08 — chưa triển khai:** chưa local-call execution policy,
  immutable mock plan, mock return fixtures và typed relocation tích hợp.
  Frontend parse package/method binding và driver gọi method đơn lẻ chưa đủ A08.
- **A09–A12 / M6–M7:** ngoài scope, không triển khai hoặc dùng kết quả lượt này
  để tuyên bố determinism release, concurrency, service E2E, merge/deploy/cutover.

## Các lỗi đã sửa trong M2

Invariant theo D01/D02, A03/A04/A05 và Java 11 profile đã duyệt; nguồn quy tắc
là cache `references/cache/2026-09-03-v3/jls-15.html`, các mục evaluation order,
conditional promotion và compound assignment. Oracle độc lập là compile/run
Java gốc của chính fixture, đối chiếu cả kết quả lẫn exception; không dùng output
legacy làm expected. Catalog/approval oracle M0 không sửa.

`ControlFlowGraph`:

1. Phân biệt evaluation của temporary với return thật. `return x=(cond?7:9)`
   không còn kết thúc sai hoặc `NO_RETURN`.
2. Capture giá trị cũ của local trước RHS compound assignment có control:
   `y=3; y+=(cond?(y=5):2)` cho 8 hoặc 5, không đọc lại y sau side effect.
3. Giữ promotion của ternary trước parent operator; nhánh int -2 trong ternary
   int/long phải unsigned-shift ở 64 bit trước khi cast về int.
4. Lower extended arithmetic operands theo liên kết trái; phép chia đầu ném
   exception trước khi đánh giá conditional operand tiếp theo. Không capture
   tất cả operands rồi mới thực hiện các phép chia.

`JavaBranchReplay` và `BranchInstrumentation.Plan`:

- Lưu coverage mode trong plan, chọn control sites từ CFG tĩnh toàn method và
  expression events, giao với AST probe sites. Không suy ra tập sites từ trace
  model đã chạy: cách cũ bỏ sót model event cũng đồng thời bỏ event JVM khỏi
  kiểm tra và có thể PASS sai nếu output giống nhau.
- Emit `selected-control-sites.txt` cho mỗi replay. Đây vẫn là projection,
  chưa phải full trace; constants và event ngoài contract không được chứng nhận.
- Negative control cố ý bỏ toàn bộ decision nhưng giữ output đúng nay bị bác
  bằng `JAVA_BRANCH_TRACE_MISMATCH`; test flip branch cùng output vẫn đạt.

Test/fixture: thêm 5 tests trong `CfgTest`, 1 negative control trong
`BranchReplayTest`, sáu methods trong `fixtures/NestedEvaluationOrder.java`.
`harness/run_nested_order.py` chạy fixture trong build/source copy riêng;
`summarize_m2.py --only` tái sử dụng checker cũ cho subset được gọi tên rõ ràng,
đồng thời so cả file selected sites. Không tạo aliases giả cho corpus cases.

## Evidence và kết quả

- [Red/green và suite](runs/m2-level-a-order-20260908/): `red/` ghi NO_RETURN và
  8 khác 10; `red-promotion/` ghi -1 khác 2147483647; `extended-order/` ghi trace
  mismatch do division order; `red-omitted-trace/` ghi missing events được chấp
  nhận trước sửa. `green-focused/` có 3 tests đầu đạt. Không xoá log thất bại.
- [Suite cuối](runs/m2-level-a-order-20260908/final-suite/receipt.json):
  `mvn -o -q -f finaltool/pom.xml -Djcat.native=<repo>/original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin test`:
  **92 tests, 0 failures/errors/skipped**, 181 giây. XML được lưu riêng trong
  `surefire-reports/`, tổng ở `junit-summary.json`.
- `full-suite/` là run trung gian; có test lẻ chạy trùng lúc nên không dùng
  reports ở lần đó làm bằng chứng cuối. `final-suite/` chạy lại sau khi kết thúc
  các lượt Maven trước. Build CLI sau đó dùng cây output riêng, không ghi target
  của suite này.
- [CLI](runs/m2-nested-order-cli-20260908/summary.json):
  `python3 -B acceptance/harness/run_nested_order.py acceptance/runs/<tên-mới>`:
  **24/24 process đạt**, 6 methods × 2 coverage modes × 2 fresh processes.
  Có **56 original + 56 instrumented replays**, 208 query records.
- [So sánh](runs/m2-nested-order-cli-20260908/repeat-comparison.json):
  12 cặp cấu hình, **708 cặp canonical files**, không khác biệt; không normalize
  giá trị/model/constraint/driver. Không phải A09 (5 runs toàn profile).
- [Stage checker](runs/m2-nested-order-cli-20260908/stage-validation.json):
  24 reports, `CONSISTENT_NOT_CERTIFIED`. Process/solver/materialization/driver
  đạt trong các fixture này; oracle tổng thể vẫn PARTIAL, full M2 INCOMPLETE.
- `domain-compile/` và `domain-scan/` đạt: compile domain với classpath rỗng,
  lexical scan không có direct JDT/Z3 dependency. Không chứng nhận transitive
  isolation/security từ lexical scan đơn lẻ.
- `corpus-before.json`, `spike-before.json`, `manifest-before.json` và các
  `preserve-*` receipts xác nhận baseline khớp. Source/pom/oracle hashes,
  Git HEAD/dirty patch và JDK/Maven receipts được lưu. Source/config hashes của
  reproducer đầu không được chụp riêng trước sửa: dùng Git base + các red logs;
  không trình bày fingerprint sau sửa như snapshot trước sửa. CLI build/source
  copy có inventory trước chạy; `junit-provenance.json` ghi suite nguồn được copy.

## Giới hạn và điểm tiếp tục

Chưa chạy lại toàn bộ matrix CLI 104 runs trước đây, chưa emit/validate full
milestone manifest. Bằng chứng mới chỉ cho 6 regression fixtures cùng suite
92 tests; không chứng nhận mọi tổ hợp primitive hoặc toàn Level A.

Tiếp tục M2 theo dependency: hoàn thiện recursive condition/selector CFG và
golden provenance → trace/goals contract → full primitive profile/evidence gate;
sau đó mới M3 String/array/List/codec → M4 enhanced-for/heap → M5 calls/mock/
relocation. Không yêu cầu duyệt lại quyền Level A đã có và không đổi plan để
đánh dấu các phần chưa làm thành hoàn tất.
