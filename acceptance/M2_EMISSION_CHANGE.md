# M2 — bounded-attempt emission tại producer

Ngày 27/09/2026. Tiếp tục finding F1 trong `M2_CURRENT_AUDIT_20260927.md`.
Phạm vi M2, D02/D08/D16, primitive A05 và CFG-prefix provenance A03. Mức A
đã duyệt theo `FINAL_APPROVAL.md`; không đổi milestone dependency/scope/oracle.

Invariant: mỗi bounded attempt phải được chuyển tới evidence sink ngay khi
interpreter trả outcome partial, trước candidate/replay/solver tiếp theo.
Input/query producer, CFG prefix và bound frontier phải còn trên đĩa nếu một
failure/cancel sau đó ngăn explorer trả về. Attempt không có completed outcome,
driver/replay hoặc witness credit. Bound 3/path 100/query 5s/job 60s giữ nguyên.

Oracle cho continuation/partial theo D08 và approval M0; Java source gốc và
profile `2026-09-03-v3` vẫn xác định concrete semantics. Failure injection trong
tests là control cho lifecycle, không giả thành Java target exception, user
approval, solver proof hoặc native cancellation certification.

Baseline/source/config/oracle/toolchain và dirty patch trước sửa:
`runs/m2-emission-20260927/`. Snapshot riêng giữ corpus, spike, manifest, legacy
source, bundle lịch sử `m2-casts-red` và run cuối đã audit. Không sửa bundle/seal
lịch sử có integrity finding; giữ dirty worktree trước lượt này.

## Implementation

`ConcolicExplorer.BoundedCheck` là sink solver-neutral riêng với replay callback.
Explorer notify ngay sau bounded execution attempt, trước candidate tiếp theo;
solver-prefix validation không emit thêm attempt. Overloads cũ dùng no-op sink,
giữ behavior và budget. Callback error được propagate, không replay/solve partial
seed hoặc tiếp tục như evidence đã ghi thành công.

`PrimitiveCheck` ghi values/model trace/CFG prefix/bound trong sink, bỏ vòng ghi
sau exploration return. Package-private exploration runner là seam cho capture
tests; CLI không có production flags để tạo lỗi. `RunReport` thêm
`boundedPathEmission=ON_OBSERVATION_V1`; CFG_PREFIX_V1 giữ cấu trúc hiện có.
Failure sau bound giữ job FAIL/NOT_COMPLETED và downstream của bounded path
NOT_RUN. Cooperative thread cancellation trả PARTIAL trước candidate tiếp theo.

Checker CFG dùng chung prefix validator; `--bounded-only` kiểm prefix/source
provenance khi job chưa hoàn tất, không chứng nhận completed witness coverage.
Checker stage chấp nhận bounded record trên failed job chỉ với emission contract
mới và coverage NOT_RUN. Missing artifacts hoặc fabricated completion vẫn bị bác.
Các bundles completed cũ không bị bắt thêm metadata mới hoặc sửa lại evidence.

## Evidence và regression

- Red tại `runs/m2-emission-20260927/red/`: 4 focused tests, 3 failures đúng lỗi,
  0 compile/setup errors. Một overload/seam tối thiểu được thêm để test compile;
  overload ban đầu vẫn gọi sink **sau** explore return, tái hiện behavior trì
  hoãn. Failures là mất bounded record sau replay failure, 0 observations trước
  solver error và 2 replays thay vì 1 khi cancellation đến muộn. Seed cancellation
  là control đạt trên cả trước/sau. Source scaffold/red hashes được giữ riêng.
- Green focused tại `green-focused/`: cả 4 tests đạt. Thêm negative control sink
  error phải propagate, không solve/replay partial seed; full suite kiểm control
  này cùng các tests hiện có.
- `runs/m2-emission-controls-20260927/`: **20 fresh-process synthetic controls**
  trên BRANCH/MCDC, mỗi cấu hình hai repeats: replay-boundary IOException, real
  solver-adapter rejection (non-boolean constraint → ERROR), exceptional cancel,
  bounded-seed cancel và cooperative cancel. Native query recorder vẫn emit
  status/model/constraints cho ERROR; không fabricate ERROR thành Java target
  exception. Tất cả đạt expected exit/stage/exploration verdicts và giữ đúng
  một bounded record. Nguồn product snapshot/runtime hashes và receipts được lưu.
- `runs/m2-emission-validation-20260927/control-stage.json` và
  `control-prefix.json`: cả 20 reports đạt scoped consistency; failure vẫn FAIL.
  `control-repeat.json` so exact selected semantic bytes qua 10 pairs, không
  normalize inputs/outcomes hoặc đổi thất bại thành pass.
- `runs/m2-emission-evidence-controls-20260927/`: **22 expected checker verdicts**
  đều đúng. Controls gồm missing prefix/model, frontier/SAT giả, downstream PASS,
  fabricated outcome/coverage/completion, missing emission contract và orphan
  record. Stage checker không parse frontier; CFG checker chịu trách nhiệm đó.
- Checker đọc lại 176 bundles trước sửa không lỗi. Regression checker cũ: 11 CFG,
  5 MC/DC và 17 bounded-prefix verdicts đều đúng, trên disposable copies của run
  cũ; không sửa source/log/seal gốc.

Full JUnit/build tại `runs/m2-emission-final-20260927/` đã đạt **109 tests, 0
failures/errors/skipped**, domain compile và boundary scan exit 0. Matrix tuần
tự trong run này được ngắt có receipt riêng để chuyển orchestration; không
tính run bị ngắt là complete profile pass. Build/source inventory và toàn bộ
regression receipts được giữ nguyên.

`run_m2_profile.py` tái dùng chính build đã test để chạy matrix 176 cấu hình
run/repeat qua hai fresh processes có outputs riêng tại
`runs/m2-emission-profile-20260927/`. Plan lấy từ receipts của matrix trước,
nhưng mỗi fixture phải khớp hash source repository hiện tại trước khi copy;
không chạy script từ evidence. Không đổi target budgets và không dùng kết quả
orchestration này thay A09/A10/M6. JUnit XML được copy nguyên bytes sang profile
với `junit-provenance.json` trỏ receipt build; không giả thành JUnit chạy lần hai.
Các repeat controls riêng đã đạt **10 pairs / 340 file pairs / 0 differences**.

## Validation cuối

[Summary](runs/m2-emission-validation-20260927/summary.json):

- **109 JUnit tests**, 0 failures/errors/skipped trong build đã pin.
- **176/176 CLI profile runs đạt**, **446 Java original + 446 instrumented
  replays** và **8 bounded prefixes**, không replay/credit các prefixes.
- CFG checker đọc đủ 176 runs, stage checker đạt scoped consistency;
  **88 pairs / 6.254 canonical file pairs / 0 differences**.
- **46 runs coverage PARTIAL** giữ nguyên so checkpoint trước; không đổi goals,
  oracle hoặc policy để nâng nhãn. Full evidence verdict CONSISTENT_NOT_CERTIFIED.
- Source hiện tại khớp inventory và snapshot build đã test; build/product/before
  POM cùng hash. Corpus, spike-results, manifest, legacy source, historical
  `m2-casts-red` và prior final run đều khớp snapshots trước lượt này.
  Finding hash/seal lịch sử vẫn tồn tại như audit đã ghi; không sửa classes/seal.
- Domain compile/lexical boundary scan và `git diff --check` exit 0. Hai mươi
  runtime dependency JARs khớp inventory trước; dùng cache copy riêng, không
  nâng version. Native hashes và exact commands/stdout/stderr/exit receipts giữ
  trong evidence.

Source diff riêng với baseline trước lượt này chỉ gồm 5 files product/test:
ConcolicExplorer, PrimitiveCheck, RunReport, CfgTest và StageReportingTest;
`source-change.patch` giữ độc lập với dirty edits các lượt trước. Harness/checker
sources và hashes, controls và collector scripts cũng được lưu để đọc lại run.

## Giới hạn và điểm tiếp tục

F1 được xử lý cho các failure/cancel paths đã capture. Không claim durability
qua process kill/power loss; nếu evidence sink tự lỗi I/O, job fail và artifacts
thiếu vẫn là missing/invalid. Đây chưa phải native **in-flight** cancellation/
resource closure gate A04. Profile/golden/trace exclusions, missing coverage
goals, numeric compositions, primitive codec round-trip và full versioned
producer bundle vẫn còn. Không đổi oracle, expected behavior hoặc policy MC/DC
để làm xanh. **M2 vẫn INCOMPLETE**, không chuyển M3.
