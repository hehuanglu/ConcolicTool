# Báo cáo cuối cho người chạy CLI — 27/09/2026

Yêu cầu user: mỗi run cần danh sách test/outcome, BRANCH/MCDC, tỷ lệ và nhánh đã/chưa phủ, thời gian toàn workflow, RAM workflow và tổng thời gian chạy method trên generated inputs.

Implementation: `finaltool/tools/run_report.py` build source hiện hành rồi chạy CLI; emit report.md/report.json cùng receipts và result/ raw. Không thay CFG, solver, bounds, expected behavior hoặc stage oracle. Branch report join edge IDs với verified completed replays; bounded prefixes không có witness credit. MCDC dùng observed masking pairs của engine, tách denominator khỏi edge goals. Source line/snippet từ UTF-16 JDT offset trên snapshot, không coi NodeId ordinal là line number.

`JavaReplay` ghi target-time-nanos.txt quanh đúng một target invocation, ở finally cho cả return/exception. Assertion vẫn thực hiện với outcome model; mismatches fail, stdout marker giữ nguyên. Instrumented timing lưu riêng, không cộng vào original target total. File timing không thuộc ProducerBundle.semantic inventory; driver source thay đổi nhưng giữ stable code để repeat comparison vẫn có ý nghĩa. Raw old runs không được thêm timings giả.

Thời gian wall của runner gồm Maven build + engine + source compile/replay + report assembly, không gồm Python startup/ghi file cuối. RAM: simultaneous sum RSS runner descendants sampled qua ps, không phải sum từng peak hoặc total allocation; shared pages có thể double-count, transient peaks có thể missing. Cold target invocation gồm class initialization và clock/call overhead, không có warmup hoặc repeated benchmark. Build và RAM phụ thuộc cache, workload trên máy; lượt demo chạy cùng regression không dùng làm baseline performance.

Evidence: `runs/reporting-change-20260927/` giữ draft/red/green. Lần red và green đầu có test constructor compile error, không phải semantic red. Old-driver control với test sửa đúng có 3 failures do target timing missing; green-v2 có 3/3 pass, gồm wrong-outcome negative control và single-call check. Python report tests 5/5, thêm saved partial/MC/DC checks; missing timing/CFG không coi zero/full coverage.

Full engine regression/boundary build ở `runs/reporting-final-build-20260927/`. Fresh BRANCH và MCDC end-to-end reports ở `runs/reporting-demo-branch-measured-20260927/` và `runs/reporting-demo-mcdc-measured-20260927/`. Non-escalated initial reports giữ RAM NOT_MEASURED do ps sandbox denial; measured reports lấy ps RSS thành công. Không tự cập nhật milestone acceptance; không claim full matrix rerun hoặc M6 performance/isolation.

Lượt build-only ban đầu timeout tại 600 giây trong CfgTest (exit -9), không có full pass. Domain compile/scan và protected baselines đạt. Full suite retry với harness timeout 1200 giây giữ nguyên product budgets; captured tại runs/reporting-change-20260927/full-regression-retry-v2/.

Kết quả retry: **146/146 JUnit**, 0 failures/errors/skipped, Maven exit 0, khoảng 10:17 phút. Capture không phát hiện inputs đổi trong run. Năm report tests PASS; BRANCH/MCDC measured reports PASS; timing seal present nhưng không thuộc canonical semantic inventory. Corpus/spike-results/CORPUS_MANIFEST.md verified UNCHANGED. Full matrix 260 CLI không rerun vì không thay semantics/coverage; closure cũ không được ghi lại như revision mới.
