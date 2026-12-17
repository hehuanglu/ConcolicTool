# Audit hiện trạng M2 — 27/09/2026

**Kết luận: M2 vẫn INCOMPLETE.** Primitive vertical slice đã có implementation
và regression evidence đáng kể; cả ba gate A03, A04 và primitive A05 còn PARTIAL.
Chưa đủ căn cứ nghiệm thu M2 hoặc chuyển M3 theo dependency hiện hành. Phần còn
lại có công việc implementation, coverage và lifecycle thực tế, không chỉ cập
nhật hồ sơ.

Audit này chỉ đọc source và evidence đã lưu, chạy lại các checker Python và so
hash. **Không chạy lại Java, JUnit, Maven hoặc runner legacy; không sửa engine,
oracle, expected behavior, approval hoặc evidence cũ.** Các số tests/replays bên
dưới thuộc run đã lưu, được kiểm tra lại trong audit này.

Evidence audit mới: [summary.json](runs/m2-current-audit-20260926T183051Z/summary.json).
Tên thư mục dùng UTC ngày 26/09; ngày địa phương Asia/Ho_Chi_Minh là 27/09.
Mỗi checker giữ command, stdout, stderr, exit code và thời gian riêng; script
audit, checker hashes, dirty patch, source hashes và kết quả chi tiết được lưu
trong thư mục này. Verdict là **CONSISTENT_NOT_CERTIFIED**.

## 1. Revision và phạm vi

- Branch `main`, HEAD `a2f60aeb7a076585248bc4ed4331cd469724590f`.
- Worktree có source/harness/docs modified và nhiều evidence mới untracked;
  HEAD một mình không đại diện implementation hiện tại. Audit giữ nguyên các
  dirty changes và lưu `git diff --binary`, status cùng source inventory hiện tại.
- Mức A có approval M0–M5 theo ledger; approval không đồng nghĩa milestone pass.
  Mức B/M6–M7 chưa được ledger ghi nhận. Audit không tạo approval mới.
- Điểm đối chiếu mới nhất là `M2_QUEUE_CHANGE.md` và
  `m2-queue-final-20260927`, tiếp sau `M2_CONDITIONS_CHANGE.md`.
- Source của `finaltool/src` hiện tại khớp toàn bộ inventory của snapshot build
  đã test. POM hiện tại, build POM và POM trước lượt queue có cùng hash:
  [source-match.json](runs/m2-current-audit-20260926T183051Z/source-match.json).

## 2. Tiến độ implementation đã có

| Nhóm | Hiện trạng đã đối chiếu | Giới hạn |
|---|---|---|
| Primitive execution | boolean, byte, short, char, int, long; cast/promotion/narrowing, bit-vector overflow/shifts, division/remainder và target ArithmeticException; locals theo binding identity | Slice method static; không chứng nhận mọi tổ hợp Java primitive |
| CFG và evaluation order | if, ternary, logical short-circuit, assignment/return; recursive condition/selector consumers; switch/default/fall-through; while/do/basic for, labeled break/continue, exceptional edges trong slice | Full versioned acceptance golden/profile và trace contract còn thiếu |
| Replay | Java source gốc chạy riêng; bản sao instrumented đo selected CFG control sites; join NodeId/source provenance | Control trace không bao gồm mọi constant/boolean-value/divisor event |
| Coverage | BRANCH goals và observed masking MC/DC witnesses; evaluation ordinals; missing goals rõ ràng | Không có infeasibility proof; MC/DC chỉ ghép hai inputs khác nhau |
| Bound và queue | Tiếp tục candidates sau path bị bound; tính completed + bounded paths vào budget; bound 3, path limit 100 giữ nguyên | Bounded artifacts chưa được emit ngay khi gặp bound |
| Stage reporting | Tách process/solver/materialization/driver/oracle; SAT/seed producer; bounded prefix không replay hoặc nhận witness credit | Stage report chưa phải full milestone evidence manifest/typed codec |

String/array/List, object/null/heap, calls/mocks, service và enhanced-for được
hoãn sang capability tương ứng theo handoff. Không tính chúng là đã hoàn thành
M2, cũng không đưa toàn bộ scope M3–M5 vào mẫu số để đánh giá M2. Loop CFG đã có
không đồng nghĩa heap/alias hoặc toàn M4 đã xong.

## 3. Kết quả audit evidence gần nhất

Checker CFG và checker stage chạy lại trên saved run đều exit 0. Counts đọc
trực tiếp từ reports/receipts và JUnit XML khớp báo cáo queue:

| Chỉ số | Kết quả |
|---|---:|
| JUnit trong run đã lưu | 104 tests, 0 failures/errors/skipped |
| CLI reports và successful receipts | 176/176 |
| Original Java replay / instrumented replay | 446 / 446 |
| Bounded prefixes | 8, không replay/credit |
| Fresh-process comparison pairs đã lưu | 88 |
| Canonical file pairs kiểm tra lại | 6.254, 0 differences |
| Coverage PASS / PARTIAL | 130 / 46 runs |
| Overall oracle PASS / PARTIAL | 0 / 176 runs |

Stage totals: process/materialization/driver PASS ở 176 runs; solver PASS ở 166,
NOT_RUN ở 10. NOT_RUN không tự được tính thành solver pass. Oracle PARTIAL ở
tất cả runs là trạng thái report hiện tại, dù concrete replay đạt; không phải
446 Java replay failures.

46 coverage PARTIAL tương ứng **23 cấu hình, mỗi cấu hình chạy hai lần**. Trong
đó 8 queue runs tương ứng 4 cấu hình bị bound; 38 runs còn lại thiếu edge hoặc
MC/DC witnesses. Có cả constant branches và loop/short-circuit/condition goals;
không được kết luận toàn bộ 46 là lỗi engine, hoặc tất cả đều infeasible. Chi
tiết nằm trong [counts.json](runs/m2-current-audit-20260926T183051Z/counts.json).
130/176 cũng không phải phần trăm hoàn thành milestone.

Các artifacts được chọn so repeatability gồm IR/CFG/source map, constraints,
models, values, drivers, control traces, status và bounded prefixes. Scope này
loại compiled classes, runtime logs và telemetry; hai repeats chưa thay gate
A09 yêu cầu năm runs và isolation tại M6.

Corpus, spike-results, CORPUS_MANIFEST.md và legacy source khớp **snapshots trước
run cuối**, và khớp snapshots trước/sau audit. Reference cache
`2026-09-03-v3` verify exit 0. Đây là byte consistency, không phải chứng nhận
authenticity hoặc Java correctness.

## 4. Findings còn mở

### F1 — Bounded evidence có thể mất khi failure xảy ra sau đó

`ConcolicExplorer` chỉ giữ bounded attempt trong list tại dòng 50 và trả list
khi explore kết thúc. CLI chỉ ghi `bounded-*` sau lời gọi explore tại dòng 78.
Nếu replay callback hoặc solver xử lý candidate tiếp theo ném exception,
explore không trả về; CLI vẫn ghi failure status trong finally nhưng chưa nhận
bounded records đã gặp.

Nguồn: [ConcolicExplorer.java](../finaltool/src/main/java/jcat/domain/ConcolicExplorer.java),
[PrimitiveCheck.java](../finaltool/src/main/java/jcat/cli/PrimitiveCheck.java).
Đây là finding từ code review, chưa có failure-injection run mới trong audit.
Không suy mọi cooperative cancellation đều gây mất evidence: đường break trả
về bình thường vẫn có thể emit list. Error/cancel lifecycle phải có test riêng.

**Ảnh hưởng:** provenance/lifecycle còn thiếu, chặn claim artifact lifecycle hoàn
chỉnh. Cần emit hoặc checkpoint producer-owned bounded record khi attempt xảy
ra, giữ query/input/prefix/frontier và downstream NOT_RUN ngay cả khi run fail.

### F2 — Coverage và acceptance profile chưa đủ đóng A03

Recursive lowering/source mapping đã vượt snapshot handoff 06/09. Không dùng
các đoạn lịch sử còn ghi “nested expression chưa lower” để mô tả toàn source
hiện tại. Tuy vậy, golden/profile versioned, full primitive composition matrix
và runtime trace exclusions vẫn chưa hoàn tất. Missing goals chưa có proof
infeasible; không sửa expected goals để làm coverage xanh.

### F3 — A04 lifecycle mới có kiểm tra tuần tự

Test hiện có kiểm tra SAT/UNSAT/error, cancel trước solve, close lặp và solve
sau close. `Z3Solver` có cancel/context interrupt và CLI dùng try-with-resources,
nhưng chưa có evidence đủ cho cancellation khi native solve đang chạy và
resource closure trên các error/cancel paths. Code có close không tự chứng minh
lifecycle gate đạt. Numeric replay đã có nhưng matrix nghiệm thu D01 chưa kín.

### F4 — Primitive A05 chưa có codec/bundle đầy đủ

`run-status.json` tự khai `jcat-m2-stage-report`, fullM2 INCOMPLETE và oracle
PARTIAL; điều này nhất quán với evidence. Chưa có full producer-owned versioned
milestone bundle cùng typed runtime/source/JSON round-trip đầy đủ. Không được
biến report thành manifest bằng metadata suy đoán rồi công nhận semantic pass.

### F5 — Integrity của một bundle lịch sử không còn đạt seal

So tương đối toàn bộ files với `m2-casts-red-seal.json` phát hiện **46 files khác
hash, tất cả là `.class` dưới build/target**. Không có file thêm/xóa so seal;
source/log/report và các files ngoài 46 classes đó vẫn khớp inventory đã seal.
Seal ghi root cũ `/Users/hahoangloc/Working/JCAT/...`, workspace nay ở
`ConcolicTool`; audit ghi riêng root migration và so relative bytes để không
nhầm đổi đường dẫn với đổi nội dung.

Chi tiết hash từng file:
[historical-seal.json](runs/m2-current-audit-20260926T183051Z/historical-seal.json).
Không xác định người, thời điểm hoặc nguyên nhân thay đổi. Không phục hồi/rebuild
classes hay sửa seal trong audit. Bundle này **không còn full byte-integrity
pass**; kết luận không được mở rộng thành tất cả historical runs đã hỏng.
Finding này không phủ nhận source-match và saved regression counts của run cuối.

## 5. Đánh giá theo gate và thứ tự hoàn thiện

| Gate M2 | Verdict hiện tại | Điều kiện còn thiếu |
|---|---|---|
| A03 primitive CFG/evaluation order | PARTIAL, implementation tiến xa | Versioned golden/profile, trace scope và từng missing goal có witness/proof hoặc disposition được review |
| A04 primitive semantics/lifecycle | PARTIAL | Numeric composition matrix và evidence native in-flight cancel/error/closure |
| Primitive A05 | PARTIAL | Emit attempts trên failure, typed codec round-trip, producer-owned evidence bundle |

M2 đã qua giai đoạn skeleton và có vertical slice chạy được, có independent
Java replay, control trace và corruption checks trong evidence ledger. So
checkpoint conditions, suite tăng 99 → 104 tests, matrix 168 → 176 CLI runs và
430 → 446 replays mỗi loại; increment tập trung vào queue/bound/provenance/budget,
không làm ba acceptance gates tự chuyển thành PASS.

Ưu tiên tiếp tục:

1. Giữ bounded attempts ngay tại producer; failure-injection sau bound, solver
   error, driver error và cancel phải giữ evidence thật, không replay/credit giả.
2. Chốt primitive golden/profile và phân loại 23 cấu hình PARTIAL. Tách thiếu
   witness, giới hạn exploration, constant/infeasible và policy MC/DC hiện hành;
   giữ trace exclusions explicit và review mọi thay đổi expected/scope.
3. Bổ sung in-flight cancellation và closure evidence; đối chiếu numeric matrix
   với D01/A04 thay vì chỉ cộng số tests.
4. Hoàn tất primitive codec và full versioned producer bundle; kiểm từng gate
   trước khi đề nghị nghiệm thu M2.
5. Ghi nhận disposition của historical integrity finding, giữ nguyên files/seal
   cũ và dùng output mới cho mọi kiểm tra sau này.

Không có baseline về effort/capacity, trọng số deliverables hoặc thời gian chạy
để cho phần trăm tiến độ/ETA đáng tin. Đánh giá phù hợp hiện tại là **phần lõi đã
tiến xa; nghiệm thu còn thiếu ở cả 3/3 gate**. Source review trong phạm vi này
chưa cho thấy căn cứ buộc đổi kiến trúc; đây không phải kiến trúc đã được chứng
nhận hoặc cam kết thời gian hoàn tất. M3–M5 vẫn chưa triển khai theo ledger hiện
hành; M6–M7 không thuộc audit này.
