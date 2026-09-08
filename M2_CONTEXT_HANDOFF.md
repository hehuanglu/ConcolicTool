# JCAT — handoff tiếp tục M2

Ngày chốt context: **2026-09-06**. Repository hiện tại:
`/Users/hahoangloc/Working/ConcolicTool`, branch `main`, HEAD
`f2f4491e77b839624f760cc6e93a03061bb041fe`.

## 1. Quyền và gate

- Mức A đã được phê duyệt cho D01–D17 và triển khai M0–M5; bằng chứng nguyên
  văn, timestamp và vị trí log nằm trong [FINAL_APPROVAL.md](FINAL_APPROVAL.md).
- Mức B/M6–M7 chưa xin duyệt. Không merge, deploy, cutover hoặc chạy project
  thật từ handoff này.
- M0 đã đủ điều kiện chuyển tiếp theo
  [M0_CLOSURE.md](acceptance/M0_CLOSURE.md). M1 đã triển khai frontend/contract
  skeleton theo [M1_REPORT.md](acceptance/M1_REPORT.md).
- M2 vẫn `INCOMPLETE`; không chuyển M3 chỉ từ số test hoặc replay xanh.

## 2. Trạng thái code hiện tại trong `finaltool`

Frontend:

- `ProjectEnvironment`, `JdtFrontend`, `SourceRegistry` parse Java 11 với source
  roots/classpath explicit, giữ binding/signature/source identity và diagnostic.
- JDT `ASTNode` và binding chỉ thuộc frontend. Domain không copy/mutate JDT AST
  để làm semantic model.

IR, memory và solver:

- `PrimitiveIr.Stmt` và `PrimitiveIr.Expr` là IR tự định nghĩa, immutable theo
  dữ liệu; `Expr.args` hiện giữ cây expression đệ quy.
- Memory mới chỉ có local primitive: `Map<BindingId, Value>` trong
  `PrimitiveExecution.State`. `Value` giữ concrete bits và symbolic `Term`.
  Mỗi write tạo `State` mới bằng copy map; chưa phải persistent map structural
  sharing và chưa có heap/object/field/static/array/List/reference/null state.
- Integral slice hỗ trợ boolean, byte, short, char, int, long; casts, promotion,
  narrowing, overflow, shifts, division/remainder và target
  `ArithmeticException` trong phạm vi fixture đã chạy.
- `SolverContract` tách SAT/UNSAT/UNKNOWN/ERROR; `Z3Solver` nằm ngoài domain.

CFG, exploration và replay:

- CFG thực thi hiện có node/edge cho `if`, integral `switch` với
  default/fall-through, `while`, `do-while`, basic `for`, break/continue/return,
  labeled break/continue và exceptional `THROW` cho divide/remainder zero trong
  các expression đã hỗ trợ.
- BRANCH và masking MC/DC có witness quan sát được; không có proof infeasible
  hoặc unique-cause MC/DC.
- Ternary ở return và ternary/logical làm RHS trực tiếp của
  assignment/initializer đã được hạ thành CFG. Control expression lồng dưới
  arithmetic/cast/call vẫn còn là expression tree.
- Loop bound là 3; vượt bound trả `PARTIAL`, không replay như kết quả hoàn tất.
- `ConcolicExplorer` sinh input từ seed/query; `JavaReplay` chạy source gốc;
  `JavaBranchReplay` chạy bản sao có probe; `RunReport` tách process, solver,
  materialization, driver, branch trace và oracle verdict.

Run gần nhất của lát cắt labeled-control được ghi tại
[M2_LABELED_CFG_CHANGE.md](acceptance/M2_LABELED_CFG_CHANGE.md): 84 tests,
104 CLI runs, 262 original + 262 instrumented replays và 2.776 cặp canonical
files giống nhau. Verdict evidence là `CONSISTENT_NOT_CERTIFIED`; oracle tổng
thể vẫn `PARTIAL` và M2 vẫn `INCOMPLETE`.

## 3. Quyết định kỹ thuật đã chốt trong context này

### Enhanced-for

Tạm dừng enhanced-for. Chỉ xử lý sau khi runtime String và array core đã được
implement. Không đưa enhanced-for vào lát cắt M2 kế tiếp.

Khi quay lại, `for (T x : object.arrayField)` phải evaluate expression/field một
lần, capture array reference rồi iterate reference đó. Không rewrite thành việc
đọc lại field ở mỗi iteration. Array enhanced-for và List enhanced-for là hai
capability khác nhau.

### Nested expression

Giữ hướng cấu trúc giống ý tưởng tốt của original-tool: expression cha tham
chiếu các expression con như left/right/condition/then/else/receiver/index và
arguments. `finaltool` đã có cây đệ quy qua `Expr.args`, nhưng vai trò child còn
implicit và CFG mới mở các control expression ở vị trí root nhất định.

Không tạo lại toàn bộ hierarchy mutable `AstNode` của legacy. Hướng tiếp tục là
typed immutable semantic IR:

- frontend giữ JDT AST/binding và chuyển sang binding IDs + `SourceRef`;
- domain expression giữ child roles rõ ràng, không giữ JDT/Z3 objects;
- CFG lower recursively các subexpression có control/exception/side effect theo
  evaluation order trái-sang-phải của Java;
- solver chỉ nhận solver-neutral `Term`;
- instrumentation/replay join bằng stable NodeId/source role.

### Variable memory

Local primitive memory hiện đã có và keyed bằng binding identity, không theo tên
text. Field/array/object/reference memory chưa có; không mô tả chúng là đã làm.
Heap đích vẫn là location theo `(ObjectId, FieldId)` và `ArrayId`, nhưng chỉ triển
khai khi vào capability tương ứng.

## 4. Lát cắt M2 kế tiếp

Mục tiêu: **recursive nested-expression CFG trong primitive slice hiện có**.

Phạm vi đề xuất:

1. Làm rõ child roles của expression IR hoặc cung cấp typed accessors thay vì
   để CFG phụ thuộc trực tiếp vào index tùy ý của `args`.
2. Lower recursively ternary và `&&`/`||` khi chúng nằm dưới các expression
   primitive đã hỗ trợ, trước hết dưới arithmetic, cast, assignment/initializer
   và return. Calls, fields, arrays, object/null không được mở ngầm.
3. Bảo toàn left-to-right evaluation, short-circuit, side effects và exceptional
   flow. Chỉ branch được chọn mới được evaluate.
4. Mỗi synthetic CFG node dùng `SourceRef.derived` với role/ordinal ổn định;
   không dùng span giả như source node thật.
5. Mở rộng `BranchInstrumentation` để original Java trace đo đúng nested control
   sites; same-output negative control phải bắt được trace sai.
6. Emit metadata scope mới chính xác; chưa hỗ trợ gì phải giữ explicit
   unsupported hoặc công bố remaining-expression-tree, không claim full CFG.

Fixture tối thiểu cần có trước sửa/negative/replay:

- ternary lồng dưới arithmetic và cast;
- logical short-circuit lồng trong ternary/assignment với RHS có divide-by-zero
  hoặc increment để bắt evaluation sai;
- nested controls có cùng concrete result nhưng khác branch trace;
- compound assignment hoặc return chứa nested control trong phạm vi primitive;
- unsupported call/field/array vẫn bị từ chối, không rơi vào text fallback.

Exit của lát cắt này không phải exit toàn M2. Chỉ claim capability đã chạy khi
focused tests, neighboring regression, original/instrumented Java replay,
domain boundary check và evidence validation đều đạt.

## 5. Khoảng thiếu để đóng toàn M2

- Recursive expression CFG/trace chưa hoàn tất.
- Full evidence bundle/result contract cho A03/A04/A05 chưa hoàn tất.
- Các fixture dẫn xuất mới vẫn cần giữ oracle status chính xác; consistency/hash
  không thay reviewer approval hoặc Java correctness.
- Chưa chứng nhận mọi composition integral thuộc D01.
- Enhanced-for được hoãn có chủ đích; String/array/List/heap/calls/mocks/service
  không được tính vào M2 hiện tại.

## 6. Quy trình bắt đầu ở context mới

1. Đọc `AGENTS.md`, `FINAL_APPROVAL.md`, `VALIDATION_INDEX.md`,
   `JAVA_SEMANTICS_PROFILE.md`, `TOOLCHAIN.md`, `references/README.md`, tài liệu
   architecture/acceptance và handoff này.
2. Dùng skill `jcat-semantic-change`; khi đóng gói/kiểm evidence dùng
   `jcat-evidence-validation`.
3. Kiểm tra dirty worktree và giữ nguyên các `.DS_Store` đang modified/untracked;
   chúng không thuộc thay đổi semantic.
4. Snapshot `corpus/`, `spike-results/`, `CORPUS_MANIFEST.md` và source legacy
   trước run; không chạy runner legacy để đọc evidence.
5. Tạo red fixture đúng semantic Java 11, output directory mới; không sửa oracle
   để làm xanh.
6. Implement hẹp trong `finaltool`, chạy focused + full relevant regression,
   Java replay, branch replay và boundary checks; giữ mọi run lỗi/repair riêng.
7. Cập nhật một change report mới với actual outcomes; không tự đóng M2 hoặc
   chuyển M3.

## 7. Tài liệu/evidence cần giữ

- Approval/scope: `FINAL_APPROVAL.md`, `IMPLEMENTATION_PLAN.md`,
  `ACCEPTANCE_CRITERIA.md`.
- Architecture/profile: `PROPOSED_ARCHITECTURE.md`,
  `JAVA_SEMANTICS_PROFILE.md`, `TOOLCHAIN.md`.
- Baseline/audit: `CORPUS_MANIFEST.md`, `ROOT_CAUSE_REPORT.md`,
  `CRASH_DEEPDIVE.md`, `SPIKE_REPORT.md`.
- Milestone: `acceptance/M0_CLOSURE.md`, `acceptance/M1_REPORT.md`.
- M2 change/evidence ledger: mọi `acceptance/M2_*_CHANGE.md`.
- Raw artifacts: toàn bộ `corpus/`, `spike-results/`, `acceptance/runs/` và
  oracle bundles. Không xóa, sửa hoặc tái sử dụng output path cũ.

