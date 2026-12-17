# M2 — vòng triển khai và kiểm định

Áp dụng từ 27/09/2026. Đây là cải tiến cách làm trong scope đã duyệt, không đổi
oracle, bounds, acceptance criteria hoặc quyền M6–M7. Đánh giá và evidence:
[M2_WORKFLOW_REVIEW_20260927.md](M2_WORKFLOW_REVIEW_20260927.md).
Helper capture/preflight và kiểm tra thực tế:
[M2_WORKFLOW_CAPTURE_20260927.md](M2_WORKFLOW_CAPTURE_20260927.md).

## Điểm bắt đầu hiện tại

27/09, sau [closure package](M2_CLOSURE_RESULTS_20260927.md):
**M2_TECHNICAL_GATES_READY**. A03/A04/primitive A05 đủ điều kiện đóng kỹ thuật
trong profile primitive: 143 JUnit, full176 + supplement84 CLI, 638+638 replay,
130 repeat pairs; source/POM đúng tested build, baseline/cache không đổi.
Golden v4 đã phủ 88/88 pinned configs; mọi goal thiếu có reviewed source
argument, separate source-input witness hoặc bound disposition. Giữ raw
INCOMPLETE/PARTIAL, chưa tự ghi milestone signoff. Review closure report và
giới hạn (đặc biệt outer oracle producer chain); không khởi động lại các gap
đã xong từ các checkpoint bên dưới. Không cần full JVM rerun cho docs-only.

27/09, sau [labels/for-init](M2_LABELS_INITIALIZERS_CHANGE.md): user đã ủy quyền
quyết định kỹ thuật/giới hạn M2 theo Java 11; authority tại FINAL_APPROVAL,
[decisions](M2_CFG_DECISIONS_20260927.md). Không xin lại routine technical
decisions. Chained label source/targets và basic-for declaration initializers
đã sửa; 115 tests, full176 + supplement28 CLI, 486+486 replays đạt scoped checks.
Full matrix vẫn 46 PARTIAL, supplement 8 MC/DC PARTIAL; M2 INCOMPLETE. Tiếp tục
declarations chưa initializer, remaining A03 golden/evaluation identity và trace
contracts; sau đó A04 và primitive A05. Legacy candidate metadata giữ nguyên,
không dùng ủy quyền để đổi receipts hoặc tự nghiệm thu thiếu gate.

27/09, sau value/trace: [A03 value change](M2_A03_VALUE_CHANGE.md),
[v3 review package](profiles/M2_A03_CANDIDATE_V3_REVIEW.md) có 27 nhóm/49 configs;
còn 39 configs chưa golden. Tiếp tục condition/selector compositions,
queue/initializer goldens và boolean-value/divisor/loop trace contracts có
evaluation identity. Projected single-evaluation patterns không thay loop
pairing hoặc full graph equivalence. Candidate review vẫn pending; saved
matrix còn 46 PARTIAL, M2 INCOMPLETE.

27/09, sau expansion: [A03 expansion](M2_A03_EXPANSION_CHANGE.md) có 17 nhóm/33
configs; còn 55 configs chưa golden trong full saved matrix. Tiếp tục
assignment/initializer/nested expression goldens và remaining trace contracts.
Xem capture limitation/reconciliation trong report; không coi selected pass là
A03 closure. Candidate review vẫn pending.

27/09: [A03 candidate/profile](M2_A03_PROFILE_CHANGE.md) đã có 10 nhóm golden/19
configs, inventory đầy đủ 23 configs PARTIAL và selected fresh evidence. Tiếp
tục mở rộng/review golden/trace gaps; không làm lại bộ catalog hoặc kết luận A03
đã đóng từ selected pass. Metrics xác nhận giảm phạm vi kiểm tra, chưa là engine
speedup benchmark. Snapshot cả draft checker mới trước lần red đầu tiên.

Gate M2 vẫn INCOMPLETE. Checkpoint sản phẩm: [emission change](M2_EMISSION_CHANGE.md),
109 JUnit, 176 CLI, 46 coverage PARTIAL. Các dòng “mới nhất” trong báo cáo lịch sử
chỉ nói về revision của báo cáo đó; không lấy chúng làm backlog hiện tại.

| Thứ tự | Khoảng trống cần đóng | Deliverable có thể kiểm tra | Điều kiện kết thúc lát cắt |
|---|---|---|---|
| 1 | A03: primitive golden/profile và trace scope | Catalog versioned liên kết fixture, NodeId/source roles, control sites, goals, exclusions và witnesses với run cụ thể | Đối chiếu structural golden + original/instrumented trace; mọi mục thiếu có lý do riêng. Candidate oracle/scope mới phải review, không tự đổi expected behavior |
| 2 | A04: numeric compositions và native lifecycle | Matrix biên/toán tử/tổ hợp cùng SAT/UNSAT/UNKNOWN/ERROR; reproducer hủy trong native solve và evidence đóng context | Java replay/negative controls và lifecycle thực đạt; không dùng cancellation giữa hai candidate thay native in-flight cancel |
| 3 | Primitive A05: typed codec và producer bundle | Round-trip runtime/source/JSON, versioned bundle phát tại producer với source/config/oracle/tool hashes và verdict từng stage | Original Java compile/run khớp; phân biệt unsupported/error; checker từ chối thiếu/sai producer artifacts |
| 4 | Chốt A03/A04/primitive A05 | Báo cáo từng criterion liên kết evidence bản cuối | Đủ gate và review cần thiết; full regression/repeat vẫn giữ. Không tự đánh dấu nghiệm thu |

46 PARTIAL là 23 cấu hình chạy hai lần, không phải 46 lỗi độc lập. Phân loại từng
goal: chưa có witness, bound, trace exclusion, thiếu oracle/profile hoặc product
defect. Không ép tất cả thành PASS bằng bỏ goals; không suy infeasible từ queue rỗng.

## Chọn mức kiểm tra trước khi sửa

1. Ghi một invariant/gap và tiêu chí kết thúc; đọc required docs/skill của revision
   hiện tại một lần. Đọc phần thay đổi khi tiếp tục, không load lại cả bộ vì mỗi tool call.
2. Dùng một bộ before snapshots + source/config/toolchain/dirty fingerprints cho
   cả lát cắt. Giữ raw red/failure, output riêng cho mỗi run và verify cuối interval.
3. Iteration: reproducer, negative control liên quan và neighboring tests. Thay
   frontend/CFG/execution: CfgTest/JdtFrontendTest/BranchReplayTest; thay numeric:
   PrimitiveSliceTest/LongSliceTest; thay CLI/stage: StageReportingTest; thay checker:
   controls của checker đó. Đây là hướng chọn, phải mở rộng theo dependency thực.
4. Final product revision: full JUnit/boundary checks một lần, rồi CLI profile từ
   đúng build đã test. Code đổi sau đó phải kiểm định lại phần bị ảnh hưởng.
5. Docs/skill/checker-only không tự kích hoạt full JVM profile. Ghi phạm vi kiểm tra
   thật; “plan-only”, selected feedback và synthetic controls không là semantic pass.

## Commands từ repository root

### Preflight và lưu draft trước khi chạy

Helper dùng chung: `acceptance/harness/change_session.py`. Lần đầu tạo snapshot
tài liệu; lần tiếp theo so với snapshot cũ, chỉ in danh sách changed/unchanged và
lưu diff. Nếu chưa đọc revision hiện tại trong conversation, vẫn phải đọc tài
liệu bắt buộc. `FINAL_APPROVAL.md` vẫn phải được kiểm tra trước khi hành động;
hash không ghi nhận approval và không chứng minh đã đọc. Authority/oracle mâu
thuẫn phải mở nguồn gốc. Skill mới cài có thể khác bản repository: đối chiếu bản
thực dùng trước khi tái sử dụng.

```sh
python3 -B acceptance/harness/change_session.py docs --output acceptance/runs/<session>/docs-start
python3 -B acceptance/harness/change_session.py docs --previous acceptance/runs/<session>/docs-start --output acceptance/runs/<session>/docs-next
```

Trước **lần red đầu tiên**, liệt kê draft implementation/checker, test, profile và
config ảnh hưởng, kể cả file chưa tracked. Mỗi phase có output mới. `run` lưu
bytes/hash trước khi launch, command/cwd/stdout/stderr/receipt và hashes sau chạy;
helper cùng `run_m0.py` tự được đưa vào inventory. Ví dụ kiểm tra helper:

```sh
python3 -B acceptance/harness/change_session.py run --output acceptance/runs/<session>/controls --input acceptance/harness/test_change_session.py --timeout 60 -- python3 -B acceptance/harness/test_change_session.py
```

Input thiếu/symlink/path escape và output đã tồn tại bị từ chối trước launch.
Child lỗi giữ nguyên exit code; timeout, capture error hoặc input đổi trong run
trả nonzero. `phase.json` giữ process outcome riêng với capture status. Thay code
sau red rồi capture green riêng; không phục dựng/redate bản red đã thiếu.

Helper chỉ thực thi argv do caller cung cấp, không đọc command từ evidence.
Caller chịu trách nhiệm quyền chạy, chọn đủ input và mức regression. Capture
không là typed producer bundle, semantic pass hay protected-baseline check;
dùng chung before/after snapshots của evidence skill cho cả lát cắt. Không cần
chạy Java/Maven chỉ để kiểm tra helper hoặc sửa tài liệu/skill.

### Build và CLI profile

Build-only vẫn chạy full tests, domain compile/scan và preservation; không dùng
skipTests. Dependency cache phải tồn tại, đúng hashes và được resolve trước.

```sh
python3 -B acceptance/harness/run_m2.py acceptance/runs/<fresh-build-run> --build-only --maven-repository <pinned-cache>
```

Lập plan hoặc chạy feedback từ build đã test và matrix có 176 case hợp lệ. Mẫu
queue gồm hai methods × hai modes, chỉ repeat đầu. Thư mục output phải mới.

```sh
python3 -B acceptance/harness/run_m2_profile.py acceptance/runs/<tested-build> acceptance/runs/<matrix-template> acceptance/runs/<fresh-plan> --select 'queue-*' --first-repeat --plan-only
python3 -B acceptance/harness/run_m2_profile.py acceptance/runs/<tested-build> acceptance/runs/<matrix-template> acceptance/runs/<fresh-feedback> --select 'queue-*' --first-repeat
python3 -B acceptance/harness/run_m2_profile.py acceptance/runs/<tested-build> acceptance/runs/<matrix-template> acceptance/runs/<fresh-final-profile> --workers 2
```

Default không select vẫn chạy 176 lượt/two repeats; đây chưa là five-run M6.
Matrix template là dữ liệu; runner chỉ chạy CLI cố định, kiểm tra fixture hash
với source repository. Không chạy scripts lấy từ evidence. Caller capture/verify
baseline trước/sau profile và chạy CFG/stage/repeat validators phù hợp; exit 0
của runner chỉ là subprocess outcome. Source build không phải current source nếu
đã sửa code: phải đối chiếu trước khi ghi claim về revision hiện tại.

Ví dụ checker sau profile (output JSON phải chưa tồn tại):

```sh
python3 -B acceptance/harness/validate_cfg_run.py acceptance/runs/<profile> acceptance/runs/<validation>/cfg.json
python3 -B acceptance/harness/validate_stage_reports.py acceptance/runs/<profile> acceptance/runs/<validation>/stage.json
```

Repeat comparison dùng `summarize_m2.py` theo contract hiện tại; không bỏ các
semantic artifacts khác nhau vào telemetry để tạo repeat pass.

Rà soát timing mà không chạy Java/Maven:

```sh
python3 -B acceptance/harness/audit_m2_workflow.py --output acceptance/runs/<fresh-workflow-audit>
```

## Tối ưu tiếp cần đo trước

Compile driver chiếm ~62% summed subprocess time trong profile emission. Thử
prototype compile reuse trong fixture harness riêng trước khi sửa JavaReplay:
cache key phải bao gồm source/instrumented source, driver inputs/assertions,
compiler/toolchain/classpath/options; mỗi replay giữ JVM/output/provenance riêng.
Driver hiện nhúng concrete input: cache chỉ theo fixture source là sai. Không
cache model/outcome/trace hoặc đổi deadline để làm xanh. Chỉ đưa vào sản phẩm sau
invalidation/negative controls và đo cùng nguồn/cùng máy/cùng scope.

Đo wall time và summed subprocess time riêng. Hai worker giảm thời gian đợi nhưng
có thể tăng thời gian mỗi process; không suy SLA/speedup từ hai revision khác nhau.
