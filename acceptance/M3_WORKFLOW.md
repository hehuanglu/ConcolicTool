# M3 — quy trình triển khai

Revision: m3-workflow-v1 / 28/09/2026. Approval nguyên văn tại
FINAL_APPROVAL.md, log dòng 76. Mức A; không user milestone acceptance.

Bổ sung kế hoạch String ngày 28/09/2026: [M3_STRING_SEQUENCE_PLAN_20260928.md](M3_STRING_SEQUENCE_PLAN_20260928.md). Bản bổ sung áp dụng cho công việc tiếp theo; run đã lưu theo workflow v1 không được ghi hồi tố là đã qua các probe/gate mới. Bốn signatures và bounds bên dưới không đổi.

Bổ sung kế hoạch Array ngày 28/09/2026: [M3_ARRAY_PLAN_20260928.md](M3_ARRAY_PLAN_20260928.md). Lát cắt 1D integral nằm trong phạm vi M3; thiết kế nhiều chiều chỉ là candidate chờ review scope/budget/oracle. Run đã lưu không được ghi hồi tố là đạt các bước mới trong addendum.

Bổ sung hợp đồng reference chung ngày 28/09/2026: [M3_REFERENCE_PLAN_20260928.md](M3_REFERENCE_PLAN_20260928.md). Áp dụng cho thiết kế String và array 1D trước từng vertical slice; không đổi phạm vi M3, bounds hoặc trạng thái saved runs.

Bổ sung định hướng wrapper ngày 28/09/2026: [M3_WRAPPER_PLAN_20260928.md](M3_WRAPPER_PLAN_20260928.md). M3 phải hoàn thiện `Integer` value/null/unboxing trong `List<Integer>` theo oracle; `Boolean`/`Double` và các method wrapper ngoài phạm vi chỉ là candidate, không đổi D01/D10 hoặc saved run verdict.

**Ưu tiên lượt tiếp theo:** [checkpoint reference–String–array](M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md). Theo yêu cầu người dùng, tạm dừng triển khai List trong lượt này để chứng minh hợp đồng dùng chung và semantics riêng của String/array bằng evidence. Đây là thay đổi **thứ tự triển khai**, không xóa `List<Integer>` khỏi M3/A05/A06 hoặc coi checkpoint là M3 closure.

## Entry và phạm vi

M2_TECHNICAL_GATES_READY theo M2_CLOSURE_RESULTS_20260927.md. Kiểm tra source
identity trước dùng lại tested build; không sửa raw PARTIAL/INCOMPLETE.
Đích current checkout `finaltool/`; đường dẫn JCAT trong WORKFLOW.md là lịch sử,
không tự di chuyển checkout. Không tập trung UI/service integration.
A05/A06: bốn signatures String length/charAt/substring(int,int)/equals(Object),
1D integral arrays, List<Integer> size/get, boxed-null/unboxing; reference
identity cho dual/alias containers, typed value graph và ba encoders.
Object fields, enhanced-for, mutable List API không thuộc closure M3.

## Thứ tự

1. Approval record; dirty source/config/toolchain và protected snapshots.
2. Source/API Java 11 oracle matrix/review trước execution; retain old oracles.
3. Typed reference identity/pool và records theo M3 reference plan; graph
   runtime-source-JSON round-trip giữ null, alias, derived object và type.
4. Resolved library registry; mỗi String/array/List vertical slice có concrete
   execution, symbolic constraints, original/instrumented replay, coverage.
5. Focused red/green/negative controls/neighbor regressions mỗi lát cắt.
6. Full JUnit/domain compile/scan rồi full M2 primitive + M3 profile từ đúng
   build; repeat fresh processes và checker controls. Selected != final gate.
7. Baseline verify; authoritative report, index/handoff, scoped technical verdict.

Cho checkpoint trước List, áp dụng bước 1–5 lên reference, String và array 1D; bước 6 là full M2 primitive regression cộng profile String/array theo scope checkpoint. Báo cáo bước 7 phải ghi `List<Integer>` là chưa kiểm định trong lượt này. Full M3 profile và exit A05/A06 chỉ xét sau lát cắt List và các gate còn lại.

## Evidence và commands

Session `acceptance/runs/m3-20260928/` giữ source-before, dirty patch/status,
8 protected snapshots (bao gồm saved M2/build/reference cache), pinned copied
Maven cache. Mỗi phase exclusive-create. Dùng change_session.docs/run; đọc docs
một lần theo revision rồi hashes/diff. Capture draft implementation, fixtures,
checks/profile trước first red. Không gọi legacy runner hoặc scripts từ cache.

Focused timeout chọn theo receipts; outer compile/test timeout độc lập product
budgets. Build copy mới và `mvn -o`, Java 11 `-proc:none`, pinned JNI. Final full
build dùng run_m2.py --build-only, rồi profiles trên build đó. Product đổi sau
build phải invalidate/retest affected profile trước claim.

Giữ loop=3/depth=3/paths=100/query=5000ms/job=60000ms/string=16 UTF-16/container=8/
seed=0. SAT/UNSAT/UNKNOWN/ERROR riêng; process/solver/materialization/driver/oracle
riêng. Coverage goals có witnesses/dispositions; bound không infeasible.

## Stop gates

Dừng capability nếu thiếu oracle/source authority hoặc môi trường không kiểm
chứng được; tiếp tục phần độc lập. Unsupported explicit, error không null.
Scope/bounds/D changes cần user review; routine Java 11 decisions và oracle
supplements review theo ủy quyền M3, không giả user quote riêng cho từng oracle.
Không tự ghi milestone signoff, chuyển M4, merge/deploy/cutover/M6–M7/project thật.
