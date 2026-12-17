# M2 — review evidence và cải tiến workflow, 27/09/2026

## Kết luận

Nút thắt lớn là vòng kiểm định quá rộng trong lúc sửa từng lỗi, compile/replay
lặp và backlog nghiệm thu chưa được chuyển thành deliverables có điểm kết thúc.
Hai skill có các nguyên tắc cần thiết; cách áp dụng đang tạo thêm thao tác và
context. Lượt này cải tiến workflow/harness/skill, không sửa Java semantics và
không đóng A03/A04/primitive A05. Ước lượng kỹ thuật ~70% M2 từ lượt đánh giá trước
không tăng chỉ vì có thêm kiểm tra hoặc tài liệu workflow.

## Phạm vi đã đọc và giới hạn

- Inventory toàn bộ 126 thư mục `acceptance/runs/m2-*`: 244.942 files, 246.679.499
  bytes. Đọc/hash 72.711 file receipts, summaries, JUnit XML, stage reports,
  compile/replay timing và stdout/stderr theo các tên capture chuẩn.
- Có 3.065 receipt files, 1.805 CLI receipts sau khử bản sao receipt trong từng
  run. Đây là lịch sử quan sát, không phải 1.805 acceptance cases độc lập hay toàn
  bộ CPU time. Copy giữa các run và overlap phải được xét trước khi cộng thời gian.
- [Inventory cuối](runs/workflow-audit-final-20260927/inventory.json) và
  [summary](runs/workflow-audit-final-20260927/summary.json): 0 read errors.
  Không semantic-validate tất cả artifact nhị phân, mọi constraints/model hoặc
  từng CFG trong 244.942 files. Source/golden claims dùng change reports và
  validation đã lưu; không dựng lại evidence còn thiếu.
- Rà các báo cáo thay đổi M2, current audit và code runner/replay/skill. Đối chiếu
  log task gốc, dòng 111–735 của lượt “tiếp tục M2”, không dùng summary làm số đo:
  [session metadata](runs/workflow-change-20260927/session-analysis-v2.json).
  Trường `documentReadCalls` là calls có nhắc đường dẫn tài liệu, gồm cả hash
  capture; không đồng nghĩa mỗi call đều đọc lại tài liệu. Record đầu dùng sai
  schema log được giữ riêng, record v2 sửa cách đọc `custom_tool_call`/`phase`.
- Read-only legacy audit trên saved spike: `LEGACY_INCOMPLETE`, exit 2 như contract.
  Không chạy legacy runner hoặc nâng outer success thành semantic pass.
- Không giả lập việc đọc từng lịch sử task M0/M1 hay mọi reference cache ở lượt
  này. Đây là review toàn inventory M2 hiện có, không chứng nhận toàn dự án.

## Số đo và điểm yếu

| Quan sát | Evidence | Tác động / kết luận có thể dùng |
|---|---|---|
| Lượt implementation trước mất 36,23 phút, 65 tool calls, 19 commentary messages | Log task metadata, không cộng token_count hoặc tool durations thành active work | Một lỗi reliability được sửa; lượng orchestration/kiểm định lớn so với thay đổi. Không gán mọi thời gian còn lại là lãng phí |
| Full JUnit 504,995 giây; CfgTest 363,981 giây | `m2-emission-final-20260927/tests/receipt.json`, JUnit XML | CfgTest chiếm ~72% wall build; có nhiều independent replay/compile trong suite |
| Profile cuối: 176 CLI; wall 19,49 phút; summed CLI time 38,95 phút | Receipts `m2-emission-profile-20260927` | Hai worker đã giảm thời gian đợi, nhưng chưa là benchmark 1-vs-2 trên cùng revision/load |
| 892 compile receipts: 1.458,971 giây; 892 replay receipts: 255,732 giây | Original + instrumented process receipts của profile đó | Compile ~62,4% summed CLI time; hướng tối ưu đáng thử. Đừng lấy 24,32 phút compile cộng vào 19,49 phút wall |
| Matrix tuần tự bị dừng để đổi orchestration | `m2-emission-final-20260927`: 10 CLI receipts, 9 không bị interrupt; receipt `cli-narrow-byteBranch-2` interrupted | Có phần chạy dở tránh được nếu lựa chọn scheduling từ đầu. Checkpoint JUnit vẫn hợp lệ, không cần build lại chỉ để đổi runner |
| Ba Maven timeout 180 giây và hai interrupted receipts trong inventory | Stage red/green-2/green-3; queue-full và emission-final | Cần phân biệt outer timeout/environment/harness với product defect; không tăng product budgets. Red/control có lỗi dự kiến không được đếm là bug |
| `m2-stages-green-2/3/4/5` có cùng saved Java source inventory | Đối chiếu hash source trực tiếp | Rerun cùng code có thể cần cho environment/harness repair; lặp chỉ có ích nếu ghi rõ giả thuyết thay đổi và lý do. Cùng source chưa chứng minh cùng toolchain/load/config |
| Queue-final 176 CLI/46 PARTIAL; emission-profile vẫn 176/46 | Stage reports | Kiểm định thêm tăng độ tin cậy nhưng không đóng acceptance gap. 46 là 23 configurations × 2 repeats |
| Handoff/report tích lũy nhiều “mới nhất” và next slice cũ | M2_CONTEXT_HANDOFF/M2_REPORT/plan/architecture | Tốn thời gian chọn checkpoint, có nguy cơ làm lại capability đã xong. Đặt entrypoint hiện tại ở đầu, giữ lịch sử bên dưới |

Không kết luận skill tự nó gây toàn bộ chậm tiến độ. Numeric/CFG/lifecycle có
độ khó thật; Java oracle và negative controls từng bắt lỗi thiết kế/trace mà
output replay đơn thuần không bắt được. Giữ chúng, giảm phần lặp không có claim mới.

## Cải tiến đã thực hiện

1. Hai `SKILL.md`: đọc required docs theo revision/diff, chia sẻ baseline của cùng
   change interval, chọn reproducer/neighbors/final regression trước khi chạy,
   dùng timing cũ để chọn timeout/scheduling. Checker/docs-only không tự kích hoạt
   full Java suite. Không giảm acceptance scope hoặc tự cấp quyền/approval.
2. `run_m2.py --build-only`: full JUnit, dependency fingerprints, domain compile/
   scan và preservation; không chạy matrix CLI. Snapshot thất bại thì dừng trước
   build/engine, thay vì tiếp tục khi không giữ được baseline.
3. `run_m2_profile.py --select`, `--first-repeat`, `--plan-only`: feedback theo
   dependency và plan review từ tested build. Default vẫn 176 runs/two repeats.
   Selected/plan-only có label riêng, executedRuns=0 khi chỉ lập plan; no-match/
   empty selection bị từ chối. Không gán full-profile pass cho subset.
4. Thêm `audit_m2_workflow.py` để đọc saved evidence có thể tái lập thay vì viết
   lại scripts phân tích sau mỗi lượt; hash các file đã đọc, ghi scope/error rõ ràng.
5. [M2_WORKFLOW.md](M2_WORKFLOW.md): entrypoint/gap board A03 → A04 → primitive
   A05, commands, dependency-based test selection và final closure. AGENTS,
   handoff và validation index trỏ về entrypoint này; không nhân bản full backlog
   vào mỗi historical report.

## Kiểm tra cải tiến

- [Planner controls](runs/workflow-planner-tests-20260927/summary.json): 6/6,
  gồm full 176, first repeat 88, queue subset 4, union 4, unmatched và empty
  intersection refusal. Không launch Java trong controls này.
- [Build-only controls](runs/workflow-build-only-controls-fixed-20260927/summary.json):
  2/2 synthetic orchestration controls: vẫn lập full-test/boundary/verify calls,
  không có CLI matrix; snapshot failure không có build/Java/javac calls.
  Không coi fake receipts của controls là JUnit/JNI evidence thực.
- [CLI smoke thật](runs/workflow-profile-smoke-20260927/summary.json): 1 run từ
  build đã test, exit 0, 13,158 giây. CFG/stage checkers đạt với output riêng:
  [CFG](runs/workflow-change-20260927/smoke-cfg-result.json),
  [stage](runs/workflow-change-20260927/smoke-stage-result.json).
- [Source match](runs/workflow-change-20260927/source-match.json): current product
  src/POM vẫn khớp build 109 tests đã lưu. Không rerun 109/176 chỉ vì sửa workflow.
- Bốn protected roots snapshot/verify trước/sau đều đạt. Inventory/hash các file
  evidence đã đọc được đối chiếu giữa hai lần audit; historical corruption finding
  của `m2-casts-red` vẫn giữ nguyên, không sửa/reseal.
- Lỗi thao tác trong lượt audit được giữ: gọi checker thiếu output argument đã
  được sửa và chạy lại; mock build-only ban đầu nhầm `mvn -version` là test đã được
  sửa. `quick_validate.py` thiếu PyYAML ở cả system/bundled Python; không báo formatter
  pass. Frontmatter không đổi so với trước; kiểm tra metadata/prose/link tại repo.
  Không thêm dependency mạng chỉ để kiểm tra frontmatter vốn giữ nguyên.

## Tối ưu tiếp và tác động kỳ vọng

Feedback queue có thể chạy 4 case thay vì 176 trong lúc sửa lỗi liên quan, rồi
chạy toàn profile một lần khi chốt. Đây là giảm lượng công việc, chưa là benchmark
speedup 44 lần hay cắt 97,7% thời gian hoàn thành M2.

Compile reuse cần prototype đo riêng. `JavaReplay` nhúng concrete input/expected
outcome vào source driver: cache theo fixture source đơn thuần sai. Key phải giữ
driver/source/instrumented bytes, toolchain/classpath/options; replay JVM/output
vẫn riêng và có invalidation controls. Chưa triển khai cache vào production và
chưa có số đo cải thiện compiler. Không cache solver result/trace hay bỏ Java gốc.

Ưu tiên tiến độ: chuyển các gap A03/A04/A05 thành catalog và deliverable có
criteria/owner/evidence cụ thể, xử lý từng gap đến điểm kết thúc; không tiếp tục
thêm vài test rồi chốt một báo cáo “vẫn thiếu profile/lifecycle/codec” giống nhau.
Khi gặp thiếu review oracle/scope thực, chuẩn bị candidate cụ thể để user review;
không xin lại quyền M0–M5 đã có và không tự đổi oracle để làm xanh.
