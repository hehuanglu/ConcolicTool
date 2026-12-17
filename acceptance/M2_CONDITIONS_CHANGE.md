# M2 — recursive conditions/selectors và control contract v2

Ngày 08/09/2026. Tiếp tục từ `LEVEL_A_PROGRESS_20260908.md`, chỉ M2 theo
yêu cầu hiện tại; M3–M7 không triển khai. Git base `a2f60aeb`, gồm các thay đổi
chưa commit từ checkpoint trước; chúng được giữ nguyên làm nền, không reset.

## Invariant và đối chiếu gate

Phạm vi D01/D02/D04/D08/D12/D16, A03/A04 và primitive A05. Giữ workflow gốc,
domain không sở hữu JDT/Z3, source gốc là oracle thay vì output legacy. Ngữ nghĩa
theo Java 11 profile và cache JLS 14/15 revision `2026-09-03-v3`: đánh giá
trái-sang-phải, short-circuit, condition của loop được đánh giá lại sau mỗi
back/continue, selector một lần mỗi dispatch, exception dừng evaluation ngay.
Không đổi expected Java output hoặc bounds để làm test xanh.

Trước sửa, `lowerValue` đã dùng cho expression statements nhưng consumer `if`,
loop, switch và atomic MC/DC condition vẫn giữ cây có control. Trace có một số
decision không có probe, `SourceRef.derived().derived()` trỏ về node synthetic,
MC/DC gộp các lần đánh giá trong một input và ném lỗi nội bộ khi condition ném
target exception. Đây là gap/lỗi thực tế, không phải blocker kiến trúc.

## Implementation

- `ControlFlowGraph.prepareValue` tái sử dụng lowerer hiện có, capture value
  trước consumer. BRANCH if vẫn có một **overall decision**, nhưng có CFG con
  cho short-circuit; MCDC vẫn phân rã nhóm điều kiện. Loop back/continue đi qua
  entry đánh giá condition; for continue vẫn đi qua update. Switch dispatch
  dùng selector đã capture. Atomic condition có nested control cũng được lower.
- Short-circuit operand có negation hoặc logical expression con giữ observation
  của đúng giá trị operand, không đảo event hoặc bỏ event của biểu thức cha.
- `SourceRef.derived` giữ origin Java gốc xuyên qua nhiều bước lowering.
  `ControlFlowGraph.sources` và `SourceRegistry.provenance` kiểm tra origin,
  snapshot/file/span rồi emit `cfg-source-map.txt`, gồm cả original entries.
  `DECISION_SITE` nối CFG node tới event identity. Span giả hoặc origin không
  tồn tại bị bác, không được xuất mapping như hợp lệ.
- `BranchInstrumentation` dùng traversal AST nhất quán cho logical operands,
  bỏ các heuristic bỏ probe theo conditional ancestor. Thêm probe cho final
  atomic operands trước đây chưa đo; constants tiếp tục được công bố là excluded
  để không phá compile-time semantics. `JavaBranchReplay` so **toàn bộ** trace
  thực tế với expected selected sites: event thừa/thiếu đều fail.
- `McDcReport` tách từng evaluation, chỉ tạo observation khi decision hoàn tất;
  target exception không tạo outcome và không trộn với loop iteration khác.
  Witness lưu input IDs + evaluation ordinals. Policy vẫn masking observed
  witnesses, bảo thủ chỉ ghép hai input khác nhau; không có proof infeasible.
- `RunReport.coverage` ghi total/witnessed/unwitnessed edge IDs, missing MC/DC
  conditions, bound và trạng thái PARTIAL. Không biến exploration queue rỗng
  thành coverage hoàn tất. Header `mcdcPairs=NOT_IMPLEMENTED` cũ đã được sửa thành
  trạng thái report thực tế; oracle tổng thể vẫn PARTIAL.

`coverage-config.txt` khai báo `traceContract=CFG_CONTROL_SITES_V2` và scope
recursive primitive control. Checker hỗ trợ đọc evidence v1 cũ, không sửa lại
baseline hoặc nâng nhãn các run cũ.

## Test và evidence trước/sau

Run phát triển: [m2-conditions-20260908](runs/m2-conditions-20260908/).

- `before/`, `before-hashes.json`, `patch-before/`, `revision/`, JDK/Maven
  receipts và bốn fingerprint corpus/spike/manifest/legacy được tạo trước test.
- `red-structure/`: 2 tests thất bại, thiếu ternary decision trong golden mapping
  và hidden `?:` trong if node. `green-conditions/`: 4 focused tests đạt,
  bao gồm while/do/for continue, selector effects và source mapping.
- `regression-conditions/`: 96 tests, một assertion cấu trúc cũ đếm đúng một
  BRANCH node thất bại do nay có CFG expression con. Sửa assertion để kiểm tra
  riêng overall decision và các subnodes; không đổi kết quả Java expected.
- `red-contract/`: thiếu probe, origin synthetic trung gian và target exception
  gây `INVALID_MCDC_CONDITION_EDGE` đều được tái hiện trước sửa.
- `green-contract/`: behavior đã đạt, còn assertion đếm 3 events thay vì 5 khi
  thêm probe final atoms. Cập nhật số event và giữ assertion original source bytes,
  side effects, zero/short-circuit cùng strict trace replay.
- `red-loop-observation/`: bản build riêng chỉ phục hồi `McDcReport` từ source
  trước lượt này, giữ test hiện tại. Java gốc replay đúng nhưng MC/DC mất witness;
  test đỏ xác nhận lỗi gộp iterations. Có hash/provenance riêng cho phép phục hồi
  này; không thay `finaltool` hoặc ghi đè evidence đã lưu.
- `regression-contract/`: 99 tests đạt. `contract-source/` lưu source của lượt này.
  Run full bên dưới chạy lại cả metadata/provenance xuất ra sau đó.

Tests mới/cập nhật kiểm tra nested control trong if/while/do/for/switch/ternary/
logical leaf ở BRANCH và MCDC; golden decision/source spans; mapping giả; thiếu
probe; exception giữa decision; loop evaluation độc lập. Fixtures mới nằm trong
`ConditionConsumers.java`, không sửa catalog oracle M0.

## Validation profile đầy đủ của implementation hiện tại

[m2-conditions-full-20260908](runs/m2-conditions-full-20260908/) dùng bản sao
source/build riêng và native JDK/JDT/Z3 đã pin. Harness `run_m2.py` chạy lại matrix
cũ 104 CLI runs, thêm 24 nested-evaluation-order và 40 condition-consumer runs.
Mỗi cấu hình có hai fresh processes. Bộ JUnit của snapshot này: **99 tests đạt**.
Validation cuối ngày 22/09/2026 nằm tại
[m2-conditions-validation-20260922](runs/m2-conditions-validation-20260922/summary.json):
168/168 CLI runs đạt; 430 original + 430 instrumented replays; 84 cặp cấu hình,
6.006 cặp canonical files không khác biệt. CFG checker đọc đủ 168 runs không lỗi;
stage checker đạt consistency. Source hiện tại khớp snapshot build, không suy
diễn kết quả của source khác. Đây là validation lại evidence ngày 08/09, không
phải tuyên bố đã chạy lại toàn bộ Java suite vào ngày 22/09.

Negative controls được chạy lại ngày 22/09: 11 CFG, 5 MC/DC, 8 trace controls
đều đúng verdict; hai CLI negative controls compile failure/unsupported cũng
đúng stage. Corpus, spike, manifest và legacy source khớp fingerprint trước run.
Vẫn có **38 runs coverage PARTIAL**; không nâng chúng thành milestone PASS.

Checker v2 không chỉ so hai trace giống nhau: nó dựng lại control events từ CFG
edge path, kiểm tra mọi decision có probe hoặc constant exclusion, join origin/
span về source snapshot, đọc lại witness evaluation và đối chiếu missing goals
với `run-status.json`. Negative controls thêm origin/span giả, missing probe,
cùng sửa cả actual+expected trace, PASS coverage giả và evaluation ordinal giả.
Đây là kiểm tra consistency có giới hạn, không phải một Java parser/oracle độc lập
hoặc chứng nhận mọi chương trình Java.

## Gate M2 chưa đóng

- A03 tiến thêm rõ rệt ở recursive consumers, golden/source provenance và CFG
  control trace. Chưa có bộ golden/profile nghiệm thu versioned bao quát mọi
  tổ hợp primitive được plan yêu cầu; chạy hai lần cùng implementation không
  thay oracle/golden độc lập.
- Coverage missing/infeasible vẫn phân biệt: thiếu witness không được suy ra
  infeasible. MC/DC không ghép hai evaluations của cùng một input. Constants,
  boolean-value events và divisor predicates của solver chưa phải full runtime
  trace contract được chứng nhận, dù control edges và target exceptions đã replay.
- A04 cần audit closure/cancellation và toàn bộ numeric/profile gate theo evidence
  matrix, không suy từ tổng số tests. A05 chưa có full versioned milestone bundle
  được producer emit, cùng typed canonical primitive codec/evidence round-trip
  hoàn chỉnh. `run-status.json` là stage report, không giả thành full manifest.
- Không có sign-off M2 hoặc quyền chuyển M3 từ báo cáo này. Không sửa oracle,
  corpus/baseline/manifest, không merge/deploy. Không phát hiện lý do buộc redesign.

Điểm tiếp tục: xử lý findings của full checker trước; sau đó hoàn thiện primitive
trace/coverage exclusions và profile/golden gate, typed primitive evidence/codec
và lifecycle checks; chỉ đóng M2 khi từng requirement có verdict/evidence thật.
