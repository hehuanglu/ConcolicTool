# JCAT validation index

## Mục tiêu kiểm định

Đây là điểm bắt đầu để kiểm định audit, corpus, crash deep dive và spike mà không trộn baseline với kết quả thử nghiệm.

## Báo cáo tổng hợp để kiểm định — 03/09/2026

[Hiện trạng và đối chiếu tool gốc](acceptance/REVIEW_CURRENT_VS_ORIGINAL.html): tách tool gốc/spike/finaltool, inventory toàn bộ sản phẩm, workflow/API, CFG, 17 case, bằng chứng, 11 root causes và gate M0–M7. Lượt tổng hợp chỉ đọc/kiểm tra evidence đã lưu, không chạy lại Java hoặc triển khai tính năng. Source/POM mới khớp bản build kiểm chứng; xem phương pháp và giới hạn trong báo cáo, không dùng số tests làm phần trăm hoàn thành.

## Tiến độ triển khai mới nhất

[M2_LABELED_CFG_CHANGE.md](acceptance/M2_LABELED_CFG_CHANGE.md): CFG nay phân
biệt label khai báo và target label, nối đúng outer `continue` và labeled block
`break`. Run cuối có 84 tests, 104 CLI runs, 262 Java gốc + 262 instrumented
replays và 2.776 cặp canonical files giống nhau. Enhanced-for và nested
expression CFG còn thiếu; oracle PARTIAL, M2 INCOMPLETE.

[M2_LOOP_CFG_CHANGE.md](acceptance/M2_LOOP_CFG_CHANGE.md): `while`, `do-while`
và basic `for` nay là CFG thực thi có back/continue/break edges; `for continue`
đi qua update và bound 3 trả PARTIAL rõ ràng. Run cuối có 83 tests, 96 CLI runs,
250 Java gốc + 250 instrumented replays và 2.572 cặp canonical files giống nhau.
Enhanced-for và nested expression CFG còn thiếu; labeled controls đã được bổ
sung ở báo cáo mới hơn phía trên. Oracle PARTIAL, M2 INCOMPLETE.

[M2_EXPRESSION_CFG_CHANGE.md](acceptance/M2_EXPRESSION_CFG_CHANGE.md): ternary
ở return và ternary/logical RHS trực tiếp của assignment/initializer nay là CFG
decision thực thi được, giữ short-circuit/side effects qua Java replay. Run cuối
có 81 tests, 84 CLI runs và 2.236 cặp canonical files giống nhau. Nested control
expression vẫn chưa hạ; loop CFG cơ bản đã được bổ sung ở báo cáo mới hơn phía
trên. Oracle PARTIAL, M2 INCOMPLETE.

[M2_CFG_THROW_CHANGE.md](acceptance/M2_CFG_THROW_CHANGE.md): CFG hiện có cạnh
`THROW` và exceptional exit riêng cho divide/remainder exception trong các
expression đã hỗ trợ. 79 tests và 84 CLI runs đạt; validator đọc lại 84 CFG và
bác THROW target bị sửa giả. Đây mới là exceptional flow ở biên statement,
chưa phải CFG biểu thức đầy đủ; oracle vẫn PARTIAL và M2 vẫn INCOMPLETE.

[M2_MCDC_CHANGE.md](acceptance/M2_MCDC_CHANGE.md): thêm nhóm quyết định và cặp
chứng minh masking MC/DC quan sát được cho điều kiện short-circuit trong `if`.
Hai đường kết quả đúng/sai được giữ riêng dù sau đó nhập lại cùng một lệnh.
Kết quả cuối: **78 tests, 84 CLI runs, 238 Java gốc + 238 instrumented replays**;
42 cặp cấu hình chạy hai lần cho 2.242 file canonical giống nhau. Validator đọc
lại đủ 84 run và bác ba dạng evidence bị sửa giả. Đây chưa phải chứng minh
infeasible, unique-cause MC/DC hoặc CFG biểu thức đầy đủ; M2 vẫn chưa hoàn thành.

[M2_CFG_CHANGE.md](acceptance/M2_CFG_CHANGE.md): tiếp tục theo yêu cầu CFG
BRANCH/MCDC riêng và switch/default đúng Java; object/null tạm hoãn. Có CFG
thực thi cấp lệnh, cạnh chọn case riêng với fall-through; chưa phải CFG đầy đủ
của mọi biểu thức hoặc chứng nhận cặp MC/DC. Báo cáo HTML phía trên là ảnh chụp
hiện trạng trước lượt CFG này, không phải mô tả source mới nhất.
Kết quả: **74 tests, 80 CLI runs, 222 Java gốc + 222 instrumented replays đạt**;
2.054 cặp artifacts được chọn giống nhau, bốn baseline không đổi. Logs lỗi và
repair được giữ; đây là lịch sử trước cập nhật MC/DC bên trên. M2 chưa hoàn thành.

[M2_TRACE_CHANGE.md](acceptance/M2_TRACE_CHANGE.md): đo if/ternary/short-circuit trên bản sao Java và đối chiếu với mô hình; **60 tests, 102 lượt replay Java gốc + 102 lượt instrumented đạt**. 48 báo cáo khớp artifact; 939 cặp file được chọn giống nhau. Giữ lỗi đếm sự kiện trong test và bằng chứng sửa. M2 vẫn thiếu CFG đầy đủ, phần trace còn lại và full evidence contract; chưa chuyển M3. Những số liệu dưới đây là lịch sử.

[M2_STAGES_CHANGE.md](acceptance/M2_STAGES_CHANGE.md): thêm báo cáo từng bước và nguồn sinh đầu vào. Run `m2-stages-green-5` đạt **53 tests + 88 lượt Java replay**, 40 báo cáo khớp artifact và hai tình huống lỗi được ghi nhận đúng. Các run lỗi/timeout trước đó được giữ nguyên, không xóa khỏi lịch sử. M2 vẫn chưa hoàn thành vì thiếu CFG/trace nhánh độc lập và evidence contract đầy đủ; chưa chuyển M3. Số 45/88 bên dưới thuộc revision long trước.

[M2_LONG_CHANGE.md](acceptance/M2_LONG_CHANGE.md): thêm long/mixed integral casts, **45 tests + 88 lượt Java replay đạt**; có red/green evidence và baseline không đổi. M2 còn CFG/branch trace độc lập cùng stage contract đầy đủ, chưa chuyển M3. Các mục sau là lịch sử các lượt trước.

[M2_STORAGE_CHANGE.md](acceptance/M2_STORAGE_CHANGE.md): biến/tham số/kết quả byte/short/char, **37 tests + 66 lượt Java replay đạt**; giữ trước/sau sửa và kiểm tra baseline không đổi. Long, CFG/trace độc lập và full stage contracts vẫn còn; chưa qua gate M2. Các số casts/M1 dưới đây là lịch sử các lượt trước.

Cập nhật casts: [M2_CAST_CHANGE.md](acceptance/M2_CAST_CHANGE.md) — thêm biểu thức chuyển kiểu byte/short/char, **32 tests + 42 lượt replay Java gốc đạt**; giữ trước/sau sửa. Chưa có storage kiểu hẹp, long hoặc coverage trace độc lập; M2 vẫn chưa qua gate. Số 27/26 dưới đây thuộc lượt trước.

[M0_CLOSURE.md](acceptance/M0_CLOSURE.md): ba quyết định đã được duyệt, giữ bound 3 + PARTIAL và Mockito theo hợp đồng. [M1_REPORT.md](acceptance/M1_REPORT.md): frontend/contract skeleton trong finaltool; 15 tests đạt. [M2_REPORT.md](acceptance/M2_REPORT.md): phần int/boolean đã triển khai, 27 tests và 26 lượt đối chiếu Java gốc đạt; có log lỗi trước sửa và kiểm tra baseline không đổi. **M2 chưa hoàn thành**, chưa chuyển M3–M5; chưa có chứng nhận phủ nhánh độc lập/toàn engine.

## Thứ tự đọc đề xuất

### Phê duyệt cuối — revision 2026-09-03

1. [FINAL_APPROVAL.md](FINAL_APPROVAL.md) — đọc trước: phạm vi v1, 17 quyết định đề xuất và mẫu phê duyệt.
2. [PROPOSED_ARCHITECTURE.md](PROPOSED_ARCHITECTURE.md) — ownership/IR/contracts đã chỉnh sau rà soát.
3. [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) — M0–M7, dependencies, exit gates, rollback.
4. [ACCEPTANCE_CRITERIA.md](ACCEPTANCE_CRITERIA.md) — A01–A12 và bằng chứng phải có.

**Mức A đã được phê duyệt**, D01–D17 và M0–M5, bằng lời user nguyên văn tại log dòng 1047 (xem ledger). Mức B/M6–M7 chưa xin duyệt. Phê duyệt không đồng nghĩa milestone đã đạt.

### Cache và hướng dẫn trước khi lập plan chi tiết

- [AGENTS.md](AGENTS.md): hướng dẫn toàn repository, approval/evidence gates.
- [JAVA_SEMANTICS_PROFILE.md](JAVA_SEMANTICS_PROFILE.md): mapping chuẩn Java 11, scope/bounds và các chi tiết cần chốt.
- [TOOLCHAIN.md](TOOLCHAIN.md): môi trường quan sát được, native-path gaps và runbook.
- [Reference cache](references/README.md): 15 nguồn pin version/hash, hướng dẫn verify/refresh.

### Khi cần đối chiếu bằng chứng

1. `CORPUS_MANIFEST.md` — baseline bất biến và nhãn trước sửa.
2. `ROOT_CAUSE_REPORT.md` — RC-1 đến RC-11 và mức bằng chứng.
3. `CRASH_DEEPDIVE.md` — chuỗi nhân quả của bốn crash mục tiêu.
4. `SPIKE_REPORT.md` — before/after và giới hạn kết luận.
5. `PROPOSED_ARCHITECTURE.md` — kiến trúc đích và migration plan.
6. `KNOWLEDGE_EXTRACTED.md` — semantics/heuristics cần bảo toàn.
7. `REVIEW_QUESTIONS.md` — quyết định cần người kiểm định trả lời.

## Phân vùng bằng chứng

- `corpus/`: input, runner và artifacts baseline; không ghi đè khi đánh giá spike.
- `spike-results/`: bằng chứng rerun sau ba thay đổi spike.
- `CORPUS_MANIFEST.md`: nhãn baseline, không tự động đổi sau spike.
- `SPIKE_REPORT.md`: diễn giải experimental; `success*` không phải semantic correctness.

## Checklist kiểm định nhanh

- Xác nhận branch `codex/spike-validate` và chỉ ba vùng engine thuộc scope spike.
- Build `original-tool/core-engine/cfg` phải thành công.
- Đối chiếu raw log của bốn target cases với `SPIKE_REPORT.md`.
- Kiểm tra 17 cases có artifact riêng và baseline không bị rerun ghi đè.
- Đọc riêng các gate process, solver, materialization, compile/run và semantic oracle; không dùng 13/4 như correctness score.
- Xác nhận hai determinism runs có driver giống hệt nhưng result/trace khác.
- Kiểm tra quyền Mức A trong `FINAL_APPROVAL.md`; không xin duyệt lại D01–D17 hoặc suy ra quyền Mức B.

## Trạng thái hiện tại

- Baseline 8 crash giảm còn 4 crash process-level trong phạm vi spike; không thấy regression crash mới.
- Hai String cases đạt clean target outcome.
- Enhanced-for hết crash mục tiêu nhưng canonical array reporting vẫn thiếu.
- List dispatch đã sửa, materialization chưa đúng.
- Determinism, mock generation, logical assignment generation và nested-source relocation vẫn lỗi.
- Heap/alias, overflow, path completeness, concurrency và service E2E chưa có oracle đủ mạnh.

## Lưu ý chất lượng bằng chứng sau rà soát

17 status files là kết quả lưu từ ngày 02/09, không phải rerun ngày 03/09. Runner dùng marker để phân loại; `success` không bảo đảm không có caught exception. Shared driver/trace paths không chứng minh freshness sau lỗi sớm. Run logs determinism có extension `.log` nên cần đưa vào evidence bundle một cách có chủ đích dù Git ignore. Các giới hạn này được xử lý ở M0/A01, không chỉnh sửa artifact baseline để che thiếu sót.
