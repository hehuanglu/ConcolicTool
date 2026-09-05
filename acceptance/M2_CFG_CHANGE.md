# M2 — CFG BRANCH/MC/DC và switch: kết quả kiểm tra

Đã hoàn thành slice CFG cấp lệnh dưới đây; **M2 vẫn INCOMPLETE**. Chưa chuyển M3.

## Yêu cầu và phạm vi

User yêu cầu hai CFG BRANCH/MC/DC riêng; switch nối trực tiếp tới từng case,
chỉ cạnh chọn case được tính phủ nhánh, không tính chạy tiếp qua nhãn case.
User tiếp tục, trích nguyên văn:

> case default xử lí đúng theo semantic của Java
> tiếp tục M2 với những thông tin chúng ta đã trao đổi

Nguồn: message user tại log task `01a06262-21b7-7653-83f0-d48249ae0098`,
`rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:3279`,
timestamp `2026-09-03T16:29:33.849Z`. Đây là quyền tiếp tục M2, không phải nghiệm thu.

Yêu cầu trước về tạm hoãn null và hai CFG ở cùng log, message user dòng 3256,
timestamp `2026-09-03T16:27:23.606Z`. Không ghi thêm phê duyệt M6/M7 hoặc tự
thay đổi trạng thái nghiệm thu trong FINAL_APPROVAL.

Invariant: selector được tính một lần; case khớp được ưu tiên hơn default dù
default nằm trước; no-match vào default hoặc ra khỏi switch nếu không có default;
fall-through đi theo thứ tự source; break thoát switch gần nhất; return thoát method.
Default viết trong source là một cạnh chọn riêng. No-match không có default vẫn
có cạnh thực thi nhưng không cộng vào số nhánh case theo yêu cầu người dùng.
Java semantics và policy đếm coverage là hai phần tách biệt.

Nguồn Java: cache `references/cache/2026-09-03-v3/jls-14.html`, §14.11,
§14.15, §14.17; `jls-15.html` §15.23–15.24. RC-5/6, D02/04/08/16, A03/04/05.
Không sửa oracle M0 đã pin. Fixtures mới là regression dẫn xuất theo Java và yêu
cầu hiện tại, không tự gắn nhãn đã được người dùng duyệt riêng.

Phạm vi lượt này: CFG cho các lệnh primitive hiện có, if và integral switch;
MC/DC tách điều kiện &&/||/! của if. Chưa chứng nhận MC/DC bằng cặp độc lập,
chưa toàn bộ CFG biểu thức/loops. Object/null tạm hoãn, báo unsupported rõ;
không biến lỗi nội bộ thành target NullPointerException. Không M3/M6/M7.

## Bằng chứng

Before: `acceptance/runs/m2-cfg-before-{source,corpus,spike,manifest,legacy}.json`.
Kết quả sau sửa tại [m2-cfg-validation/summary.json](runs/m2-cfg-validation/summary.json):

- **74 tests**, không failures/errors/skips (60 tests cũ + 14 CFG tests).
- **80 CLI runs**: 24 cấu hình/hàm cũ + 8 hàm CFG mới × 2 chế độ, mỗi cấu hình
  chạy hai lần; 40 cặp, không cộng các số unit test lịch sử vào tổng hiện tại.
- **222 Java original replays + 222 instrumented replays đạt**; 422 sự kiện
  điều kiện/lựa chọn được đối chiếu. 422 không phải số nhánh đã phủ: sự kiện
  switch có cả predicates false cho các case không được chọn.
- **2.054 cặp file được chọn giống hệt**: CFG/goals/config/IR, queries/models,
  inputs/driver/model trace/edge trace/control trace và reports; không chuẩn hóa
  bỏ giá trị semantic. Không so timing, absolute command paths hoặc class files.
- 80 báo cáo stage và 80 bộ CFG/edge witnesses consistent; đây không phải
  chứng nhận Java toàn diện, MC/DC hoặc full evidence bundle.
- Domain compile độc lập và lexical boundary check đạt. Source/POM hiện tại
  khớp bản build đã kiểm tra. SHA inventory source của run:
  `5b2fd6c93308e9551637e51138e0716db0375bc47cd8d9625ad139ecff02db9a`.
- Baseline giữ nguyên: corpus 149 files, spike 76, manifest 1, legacy source 225.
  Các run lỗi/repair/control và run cuối đều được snapshot + verify tại thư mục
  validation. Hash pass chỉ chứng minh tính toàn vẹn trong phạm vi kiểm tra.
- [Trace controls](runs/m2-cfg-trace-controls/summary.json): 8 tình huống đạt
  kỳ vọng (2 bản nguyên vẹn và 6 bản cố tình sai). [Edge controls](runs/m2-cfg-edge-controls/summary.json):
  4 tình huống đạt kỳ vọng (nguyên vẹn, sai loại goal, sai đường đi, sai sự kiện).
  [Reference controls](runs/m2-cfg-reference-controls/summary.json): 2 rejection
  đúng UNSUPPORTED. Đây là kiểm tra bộ kiểm định, không phải 14 ca Java pass.

Run thực: [m2-cfg-regression-2/summary.json](runs/m2-cfg-regression-2/summary.json).
[So sánh lặp](runs/m2-cfg-validation/repeat.json),
[stage consistency](runs/m2-cfg-validation/stages.json),
[CFG consistency](runs/m2-cfg-validation/cfg.json).
Oracle vẫn PARTIAL: fixtures mới dẫn xuất từ Java/yêu cầu hiện tại, chưa có phê
duyệt riêng cho toàn bộ fixture spec; không tự ghi nhận approval/nghiệm thu.

### Lịch sử lỗi và sửa

- `m2-cfg-red`: hai tests compile được nhưng fail vì thiếu ControlFlowGraph và
  SwitchStatement unsupported. Đây là thiếu capability trước sửa, không phải
  bằng chứng tool cũ trả sai giá trị cho case này.
- `m2-cfg-green-1`: 11 tests, 7 errors do adapter mới gọi API SwitchCase chỉ dùng
  từ JLS14. Đã kiểm tra source JDT cache và sửa sang getExpression cho AST.JLS11;
  không thay target Java, oracle, expected outputs hoặc giới hạn.
- `m2-cfg-green-2`: 13 focused tests đạt, gồm Java original/instrumented replay.
  Kiểm tra tiếp tìm thấy điều kiện no-match dùng operator `&&` chưa có trong
  solver contract. `m2-cfg-solver-red` tái hiện bằng Z3 thật: SOLVER_ERROR,
  UNSUPPORTED_OPERATOR. Sửa sang conjunction `&` cho các Term boolean thuần;
  không đổi Java short-circuit hoặc thêm fallback. Bổ sung regression sinh đủ
  ba kết quả case 1/case 2/default rồi replay Java.
- `m2-cfg-solver-green`: regression Z3 thật đạt sau sửa conjunction.
- `m2-cfg-regression-1` dùng bản sao source trước sửa conjunction: unit tests
  cũ của thời điểm đó đạt nhưng CLI switch thất bại. Giữ toàn bộ run này;
  không dùng unit green của nó để tuyên bố end-to-end pass.
- `m2-cfg-reference-controls`: hai CLI controls (null local và String switch)
  trả process UNSUPPORTED; solver/materialization/driver/oracle NOT_RUN và không
  có input được sinh. Đây là rejection trước execution, không chứng minh Java NPE.
- `m2-cfg-stage-checker-red`: checker stage cũ chưa đọc record SWITCH_ALTERNATIVE
  nên báo unknown runtime event. Sửa parser mapping, vẫn kiểm tra origin và
  trùng ID, không sửa trace/expected/model. `m2-cfg-stage-checker-green` kiểm tra
  lại cùng run lỗi solver: metadata consistent nhưng process vẫn FAIL; không
  nâng run lỗi đó thành semantic pass.

## Cấu trúc đã thêm

- `finaltool/src/main/java/jcat/domain/ControlFlowGraph.java`: immutable node/edge,
  BRANCH/MCDC builder; source ID/span/origin; CASE/DEFAULT/NO_MATCH phân biệt.
- `PrimitiveLowerer`: Java 11 integral switch/case/break; object/null diagnostic.
- `PrimitiveExecution` + `ConcolicExplorer`: chạy trên đồ thị, giữ ordered edge
  trace; selector một lần; predicates solver không bị tính thành coverage goals.
- `BranchInstrumentation`: selector probe trên bản sao Java; MCDC đo các điều
  kiện if được tách. Probe selector tính kết quả khớp nhãn từ giá trị selector
  Java thật; không phải instrumentation ở thân case. Đây là giới hạn của phép đo.
- `PrimitiveCheck`: coverage argument tùy chọn BRANCH/MCDC; emit CFG,
  coverage-config, edge traces và goals có/chưa có witness.
- `CfgTest`, `CfgControls.java`: structural assertions, Java replay, negative
  same-output/wrong-case và solver exploration; fixtures mới không sửa oracle M0.

## File để kiểm tra trực tiếp và lệnh tái hiện

- [BRANCH switch/fall-through](runs/m2-cfg-regression-2/cfg-BRANCH-fallThrough-1/cfg-BRANCH.txt).
- Cùng hàm short-circuit: [CFG BRANCH](runs/m2-cfg-regression-2/cfg-BRANCH-shortCircuit-1/cfg-BRANCH.txt)
  và [CFG MCDC](runs/m2-cfg-regression-2/cfg-MCDC-shortCircuit-1/cfg-MCDC.txt).
- [Các cạnh có/chưa có witness](runs/m2-cfg-regression-2/cfg-BRANCH-fallThrough-1/cfg-goals.txt).
  Mỗi thư mục input-N chứa cfg-edge-trace.txt và branch-replay/branch-trace.txt.

Từ root repository, dùng **tên output mới** cho mỗi lần:

```sh
python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-cfg-NEW
python3 -B acceptance/harness/validate_stage_reports.py acceptance/runs/m2-cfg-NEW acceptance/runs/m2-cfg-NEW-stages.json
python3 -B acceptance/harness/validate_cfg_run.py acceptance/runs/m2-cfg-NEW acceptance/runs/m2-cfg-NEW-graphs.json
```

Lệnh/environment/stdout/stderr/exit code từng invocation nằm trong các thư mục
tests/ và cli-*/ của run. Các scripts kiểm tra cùng SHA lưu trong validation/tool-hashes.json.
Quy trình hai skill đã buộc giữ red/green, thêm negative controls, sửa từ lỗi
quan sát được và tách integrity khỏi semantic claim; không đổi oracle để làm xanh.

## Giới hạn và bước M2 còn lại

1. CFG hiện chủ yếu ở cấp lệnh. Cập nhật sau báo cáo này: ternary ở return và
   ternary/logical RHS trực tiếp của assignment/initializer đã thành CFG thực thi;
   nested control expression vẫn là tree, xem `M2_EXPRESSION_CFG_CHANGE.md`.
   Divide/remainder
   exception đã có exceptional exit và cạnh THROW ở biên statement/decision;
   xem `M2_CFG_THROW_CHANGE.md`. Sub-expression throw site vẫn chưa là node riêng.
2. MCDC tách &&/||/! ở if; toán tử boolean không short-circuit (&/|/^) còn được
   đánh giá trong cây biểu thức. Chưa có nhóm decision/pairs và chứng minh mỗi
   điều kiện độc lập làm đổi kết quả. Không công bố phần trăm MC/DC.
3. Cập nhật sau báo cáo này: while/do/basic-for và unlabeled break/continue đã
   có CFG cyclic với bound 3 trả PARTIAL; xem `M2_LOOP_CFG_CHANGE.md`.
   Enhanced-for, labeled controls và reference/string/enum/boxed switch chưa hỗ
   trợ; không tự chuyển M4.
4. Constant controls vẫn bị loại khỏi phép đo boolean để giữ compile-time
   semantics. Các goals chưa có witness không được coi là infeasible.
5. CLI/report nội bộ, không API M6. Full evidence contract và gate M2 chưa đóng;
   replay PASS hoặc artifact giống nhau không phải nghiệm thu toàn engine.
6. Tiếp theo M2 cần hoàn thiện CFG biểu thức và trace đối chiếu theo node/cạnh,
   rồi hoàn thiện đánh giá MC/DC bằng cặp kiểm thử có oracle được kiểm định.
