# M2 — không bỏ các candidate còn lại khi một path chạm bound

Ngày 22/09/2026. Tiếp tục M2 từ `M2_CONDITIONS_CHANGE.md`; không M3–M5,
không đổi architecture hoặc policy D08. Liên quan D02/D04/D08/D16,
A03/A04 và primitive A05. Source gốc Java 11 và replay output/exception là
oracle theo profile/cache `2026-09-03-v3`; không dùng legacy output.

Invariant: loop bound 3 chỉ làm path đó incomplete. Các candidate đã xếp hàng
vẫn được xử lý trong path/time budget. Không replay hoặc dùng partial outcome
để sinh constraints mới; không ghi partial path thành witness hoàn tất. Toàn
exploration vẫn PARTIAL dù các candidate sau chạy xong.

Finding trước sửa: `ConcolicExplorer` dùng `break` khi `outcome.partial`, nên
candidate loop-bound đầu tiên làm mất các candidate hoàn tất phía sau. Reproducer
đặt nhánh `x < 0` chạy bốn vòng trước nhánh `x > 0`; seed 0 sinh cả hai candidate.
Biến thể thứ hai kiểm tra target exception phía sau candidate bị bound.

Evidence trước sửa: `runs/m2-queue-20260922/before/`, code/config/oracle hashes,
Git revision + dirty patch, JDK/Maven receipts và bốn protected snapshots.
Run ngày 27/09 tiếp tục sau lượt bị ngắt. Hai reproducer scheduling đã xanh
trên BRANCH/MCDC; test CLI provenance sau đó đỏ vì không có bounded path record.
`PrimitiveExecution.Outcome` nay giữ CFG node chạm bound; explorer giữ các
`boundedPaths` riêng khỏi tests đã replay. CLI emit input values, model decisions,
CFG prefix và `bound.txt`, không tạo outcome hoặc driver cho path incomplete.
Stage report công bố `boundedPathContract=CFG_PREFIX_V1`, SAT producer và
downstream NOT_RUN; prefix không tham gia edge/MC/DC witness credit.

Maven cache mặc định trống ở ngày 27/09. Lượt `green/` dừng ở plugin resolution,
không phải semantic failure. `restore-z3/` và `green-restored/` dùng cache riêng
trong run, tải lại dependency version đã pin, không sửa POM. Toàn bộ 20 runtime
dependency JARs khớp hash inventory ngày 08/09; JNI hashes được giữ riêng.
Rà soát budget phát hiện thêm regression của bước bỏ qua bounded path: nếu chỉ
đếm tests đã replay thì path bị bound không tiêu tốn path budget. `red-budget/`
tái hiện budget 2 nhưng seed + bounded + queued complete thành 3 attempts. Guard
nay đếm `tests + boundedPaths`; giới hạn 100/3 không thay đổi. Checker cũng bác
report có tổng attempts vượt `pathLimit`. Run matrix bắt đầu trước sửa budget
được giữ như run trung gian; chỉ source cuối mới dùng cho validation cuối.
M2 chưa hoàn thành. Validation cuối được ghi bên dưới.

## Implementation và validation cuối

Source chính thay đổi: `ConcolicExplorer` giữ riêng bounded candidates, tiếp tục
queue và tính chúng vào budget; `PrimitiveExecution` giữ bound node;
`RunReport` ghi SAT/seed producer và downstream NOT_RUN; `PrimitiveCheck`
dùng chung `writePath` cho completed/bounded evidence. Không thay CFG builder,
solver encoding, Java oracle, expected outputs hoặc bounds 3/100.

Tests: `CfgTest` có hai reproducer value/target-exception, negative control
bounded seed không replay/sinh constraints, và budget 2; `StageReportingTest`
kiểm tra CLI giữ provenance mà không tạo outcome/driver/witness giả. Đây là
5 regressions bổ sung so với suite 99 tests của checkpoint conditions.
Fixture `BoundedQueue.java` được thêm ngoài corpus/catalog đã pin.

- [Red/green](runs/m2-queue-20260927/): `red-contract` thiếu bounded records;
  `green-contract` đạt 4 focused tests; `red-budget` tái hiện 3 attempts trong
  budget 2; `green-budget` đạt. Hai scheduling reproducer đỏ trước sửa nằm ở
  [run ngày 22/09](runs/m2-queue-20260922/red/), xanh ở `green-restored`.
  `source-change.patch` đối chiếu riêng source trước lượt 27/09, giữ dirty edits
  của các lượt trước. Run `m2-queue-full-20260927` bị ngắt để chuyển sang source
  sau sửa budget; receipts và protected verification vẫn được giữ.
- [Run source cuối](runs/m2-queue-final-20260927/):
  `python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-queue-final-20260927 --maven-repository <cache riêng đã resolve>`.
  **104 JUnit tests, 0 failures/errors/skipped; 176 CLI runs đạt**: matrix cũ
  168 runs cùng 8 queue runs (2 methods × 2 modes × 2 fresh processes).
  Domain compile độc lập và lexical boundary scanner đều exit 0.
- [Validation tổng hợp](runs/m2-queue-validation-final-20260927/summary.json):
  **446 Java original + 446 instrumented replays; 8 bounded prefixes** không
  được replay/credit. CFG checker đọc đủ 176 runs; stage checker đạt consistency.
  **88 pairs, 6.254 cặp canonical files, 0 differences**, gồm bounded artifacts.
  Đây không phải gate A09/M6 hoặc chứng nhận tất cả tổ hợp Java.
- Controls cuối: 11 CFG, 5 MC/DC, 4 trace và 17 bounded-prefix checker verdicts
  đều đúng; 2 negative CLI cases compile failure/unsupported đúng stage.
  Corruptions mới gồm missing input, SAT producer giả, frontier/prefix sai,
  downstream PASS giả, fabricated outcome, orphan record, credit incomplete
  path và report vượt budget. Checker cũng đọc lại 168 bundles cũ không lỗi.
- Corpus, spike-results, manifest và legacy source khớp snapshots trước lượt
  27/09 và trước matrix; source và POM khớp build đã test. `git diff --check` đạt.
  Helper source-match ban đầu so inventory **chỉ src** với **src + POM**, nên
  báo `pom.xml` thiếu; giữ [finding](runs/m2-queue-validation-final-20260927/source-checker-finding.json).
  Kiểm tra sửa lại so src đúng phạm vi và POM riêng với pre-test snapshot,
  có [receipt](runs/m2-queue-validation-final-20260927/source-check/receipt.json).
  Không sửa product source/expected/oracle để làm kiểm tra này đạt.

**46 runs coverage PARTIAL**: 38 runs còn missing goals từ checkpoint trước và
8 queue runs chạm bound. Danh sách đầy đủ nằm tại
[missing-goals.json](runs/m2-queue-validation-final-20260927/missing-goals.json).
Không nâng PARTIAL thành milestone completion; full M2 vẫn INCOMPLETE.

## Đối chiếu gate còn thiếu

- A03: recursive consumer CFG và source provenance đã có từ checkpoint trước;
  lượt này bổ sung prefix có frontier thật khi chạm bound. Golden/profile nghiệm
  thu versioned chưa bao quát mọi tổ hợp primitive; trace vẫn là CFG control
  contract, chưa chứng nhận constants/boolean-value/divisor events của solver.
- A04: numeric replay/bit-vector tests hiện có được chạy lại. Test sequential
  SAT/UNSAT/ERROR/cancel-before-solve/close đã có, nhưng cancellation khi solve
  đang chạy và closure evidence đầy đủ chưa đạt gate. Không suy native resource
  closure chỉ từ solver trả đúng status.
- Primitive A05: completed paths và bounded prefixes có statuses/provenance
  riêng. Typed runtime/source/JSON round-trip và producer-owned full versioned
  milestone bundle còn thiếu. `run-status.json` vẫn là báo cáo stage nội bộ.
- Thiếu witness không được đổi thành infeasible. MC/DC vẫn chỉ ghép hai inputs
  khác nhau theo contract hiện có; giữ missing goals và PARTIAL.
- Bounded records hiện được emit khi `explore` trả về; nếu một solver/driver
  failure sau đó làm `explore` ném lỗi, CLI chưa lưu các bounded attempts đã gặp.
  Cần bổ sung emission tại thời điểm gặp bound và kiểm tra failure/cancel trước
  khi coi artifact lifecycle hoàn chỉnh. Không phát hiện blocker buộc redesign.

Điểm tiếp tục cụ thể: hoàn thiện bounded-attempt emission trên error/cancel,
rồi primitive trace/coverage exclusions, versioned golden/profile và codec/
lifecycle/evidence gate như dependency ở checkpoint trước. M3–M5 chưa triển khai.
