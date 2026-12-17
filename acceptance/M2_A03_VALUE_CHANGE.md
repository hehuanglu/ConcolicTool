# M2 A03 — assignment/return và projected trace patterns

Ngày 27/09/2026. Tiếp tục `tiếp tục quy trình M2` trong Mức A hiện hành;
skill áp dụng: `jcat-evidence-validation`. Lát cắt này sửa checker và mở rộng
candidate, không sửa semantics sản phẩm, bounds hoặc baseline oracle/approval.
**M2 INCOMPLETE**, không chuyển M3 hay ghi nhận nghiệm thu.

## Kết quả và phạm vi

[Candidate v3](profiles/m2-a03-candidate-v3.json) giữ nguyên 17 nhóm v2, thêm
10 nhóm/16 method-mode configs: tổng **27 nhóm/49 configs** trên full saved
matrix 88 configs. Còn **39 configs chưa golden**. Đây là phạm vi catalog
candidate, không phải tỷ lệ đóng A03 hay phần trăm hoàn thành M2.

[Gói review](profiles/M2_A03_CANDIDATE_V3_REVIEW.md) ghi từng kỳ vọng mới,
nguồn Java/JLS và giới hạn của contract. Trạng thái vẫn `CANDIDATE_NOT_APPROVED`;
profile không thay oracle đã duyệt. Quyền tiếp tục công việc không là approval
cho kỳ vọng/oracle mới. V1/v2 và ledger approval giữ nguyên.

[Checker](harness/validate_a03_profile.py) nay kiểm tra ordered predicate/value
patterns, với outcome cố định khi contract khai báo. Mỗi predicate phải join
duy nhất tới original-source probe; event dùng JSON boolean, không nhận string
`"true"`. Mỗi trace chiếu lên tập predicates khai báo phải khớp một pattern;
mỗi pattern phải có witness. Bác empty contract, unknown scope/anchor,
unexpected/repeated events, missing values và wrong fixed outcome. Có witness
paths/trace hashes trong output, không dùng kết quả return giống nhau để suy
branch trace đúng. Chỉ hỗ trợ `PROJECTED_SINGLE_EVALUATION`; loop iteration
pairing và toàn bộ boolean-value/divisor traces vẫn cần contract riêng.

Corpus source chỉ được dùng nếu nằm trong catalog candidate hiện hành và hash
khớp. Checker vẫn kiểm tra base oracle/approval hashes, chỉ đọc evidence và
không chạy source/command lấy từ evidence. CFG/stage validators giữ contract
riêng; projection không thay strict control-trace checks của chúng.

## Red, sửa checker và kiểm định

Session mới: [m2-a03-values-20260927](runs/m2-a03-values-20260927/).
Draft checker/test/profile/authoring script/selection được capture trước red.

- [Red](runs/m2-a03-values-20260927/red/process/stderr.txt): 9 controls,
  **8 failures** tái hiện checker bỏ qua contract mới; positive case vẫn đạt.
  [Green](runs/m2-a03-values-20260927/green/process/stderr.txt) và
  [final pattern controls](runs/m2-a03-values-20260927/pattern-controls-final/process/stderr.txt):
  **9/9**. Controls dùng disposable copies, không thay protected evidence.
- [Trace-order regression](runs/m2-a03-values-20260927/order-controls-final/process/stderr.txt):
  **8/8**; [profile controls](runs/m2-a03-values-controls-20260927/summary.json):
  **22/22**. Tổng **39 checker controls**; không cộng thành product JUnit tests.
- Full saved matrix với current checker:
  [v1](runs/m2-a03-values-20260927/v1-compatibility.json),
  [v2](runs/m2-a03-values-20260927/v2-compatibility.json) và
  [v3](runs/m2-a03-values-20260927/saved-final.json) đều consistent trong scope
  candidate. V3 đọc **176 runs/88 configs**, exercise 49 golden configs;
  coverage vẫn **46 PARTIAL runs/23 configs**, không bỏ goals để làm xanh.

### Lỗi authoring được giữ và sửa có chứng cứ

[Lượt saved đầu](runs/m2-a03-values-20260927/saved.json) thất bại
`GOLDEN_TRACE_OUTCOME`: draft đã ghi sai outcome của `promotion` là
`2147483647`. Đây là lỗi kỳ vọng candidate, không phải engine regression.
Source `x > 0 ? -2 : 0L` có kiểu `long`; khi nhánh true, `-2L >>> 1` là
`Long.MAX_VALUE`, cast về `int` cho **-1**. Review nguồn/JLS và chạy
[Java gốc độc lập](runs/m2-a03-values-20260927/original-oracle/) xác nhận
**18 source-derived candidate assertions** đạt (15 fixed-outcome checks và
3 division checks, gồm zero exception). Chỉ sau đó sửa draft chưa được duyệt.
Không sửa source, baseline oracle hoặc evidence để khớp output engine.
Draft sai/receipt thất bại vẫn lưu trong `red/`, `green/`, `saved/` input captures.
Assertions Java độc lập này không là JUnit mới hay acceptance đã review.

## Fresh CLI, replay và stages

[Fresh run](runs/m2-a03-values-fresh-20260927/summary.json) chạy riêng 16 configs
mới × hai repeats, từ đúng tested emission build: **32/32 CLI**, **76 original
+ 76 instrumented replays**. Không chạy lại 176 CLI hoặc JUnit vì product
source không đổi. [JUnit provenance](runs/m2-a03-values-fresh-20260927/junit-provenance.json)
ghi rõ 109 tests được kế thừa từ tested build, `newJunitExecution=false`.

[A03](runs/m2-a03-values-20260927/fresh-a03.json),
[CFG](runs/m2-a03-values-20260927/fresh-cfg.json),
[stage](runs/m2-a03-values-20260927/fresh-stage.json) checks consistent.
Process/solver/materialization/driver đều PASS 32; **oracle PARTIAL 32**.
Coverage PASS 30, PARTIAL 2: `branch-effects` hai repeats còn FALSE edges của
`++a>0` và `a++>0` không có witness. Candidate không xóa edges hoặc suy solver
infeasibility từ các observed patterns; proof vẫn `NOT_PRODUCED`.

[Repeat comparison](runs/m2-a03-values-20260927/fresh-repeat.json):
**16 pairs/1.003 canonical file pairs, zero differences**, giữ concrete values,
models, sources và traces; chỉ loại timing/absolute argv/runtime logs/classes
theo contract hiện hành. Hash match không chứng nhận Java semantics.

## Capture, bảo toàn và giới hạn

[CLI capture](runs/m2-a03-values-20260927/fresh-capture/phase.json) và
[final validation capture](runs/m2-a03-values-20260927/final-validation/phase.json)
đều `CAPTURED`, declared inputs không đổi trong run, child exit 0. CLI capture
ghi runtime/orchestration inputs; final validation capture ghi checker/profile,
oracle và validator inputs riêng. Không đổi receipt lịch sử hoặc giả lập typed
producer bundle từ capture metadata.

[Final checks](runs/m2-a03-values-20260927/final-checks.json) xác nhận sáu
before/after snapshots: corpus, spike-results, manifest, legacy source,
finaltool source và candidate v2. Source/POM khớp tested build; runtime classes
trước/sau khớp. Các fingerprints của sáu artifacts mỗi run do A03 inventory
trên 176 saved runs vẫn khớp audit trước; inventory này không bao phủ mọi byte
của saved run. Giữ dirty changes ban đầu và historical integrity finding của
`m2-casts-red`; không sửa finding đó.

[Counts](runs/m2-a03-values-20260927/counts.json) ghi dữ liệu cuối. CLI wall
time ~186 giây trên máy hiện tại với hai workers; đây là observation cho selected
scope, không là speedup/SLA benchmark hoặc elapsed time của toàn bộ M2.

## Điểm tiếp tục

Ưu tiên A03 condition/selector compositions và queue/bounded initializer
goldens trong 39 configs còn thiếu; mở rộng boolean-value/divisor và loop trace
contracts có evaluation identity, không tái dùng single-evaluation contract cho
loops. Review concrete candidate v3 trước khi dùng làm acceptance oracle.

Sau A03, A04 numeric compositions/native in-flight cancel và primitive A05
typed runtime/source/JSON codec/full producer bundle vẫn là deliverables độc lập.
Ước tính maturity ~65% trong [audit trước](M2_PROGRESS_AUDIT_20260927.md) giữ
nguyên baseline/giới hạn của audit đó; không tự nâng % từ số golden vừa thêm.
