# M2 — số nguyên long và phép chuyển kiểu

Phạm vi Mức A/D01/D03/D04/D12, RC-4/5/11, A04/A05: thêm long cho literal, biến, tham số/kết quả, phép toán, cast và driver trong static-method slice hiện có. Không thay scope float/double, loops/heap, API hoặc quyền M6–M7.

Invariant theo JLS Java 11 §4.2, §5.1.2/5.1.3/5.6, §15.17–15.19/15.25/15.26 trong cache 2026-09-03-v3: long là 64 bit có dấu và wrap; int vẫn wrap 32 bit trước khi được promote. Dịch bit theo kiểu vế trái, mask 31 hoặc 63, không theo kiểu vế phải. Cast long sang int/byte/short/char giữ bit thấp; int sang long mở rộng dấu. Ternary dùng kiểu kết quả đã resolve nhưng chỉ chạy nhánh được chọn; compound assignment thu hẹp sau phép toán.

Oracle: D01 và policy Java replay đã duyệt, nguồn Java gốc và các test dẫn xuất từ JLS; không gán phê duyệt riêng cho fixture mới, không sửa catalog/FeatureCandidates đã pin. Snapshot trước sửa `runs/m2-long-before.json`; đã verify bốn snapshot bảo vệ tại `runs/m2-start/`. Giữ .DS_Store/legacy dirty và tất cả run trước.

Kế hoạch: tái hiện unsupported long; giữ red run; mở rộng IR/value/solver/driver không mất 32 bit cao; test boundary, mixed promotion, casts, shifts/division, side effects và negative controls; chạy lại toàn suite/corpus với output mới. M2 vẫn chưa hoàn thành nếu thiếu CFG/trace và stage contract đầy đủ.

## Kiểm tra trước/sau

Kết quả mới nhất: **45 tests đạt; 88 lượt Java replay lưu artifacts**. M2 vẫn INCOMPLETE.

- [Run trước sửa](runs/m2-long-red/tests/stdout.txt): 44 tests; 37 tests cũ đạt, 7 tests long chưa đạt (1 failure solver trả ERROR, 6 errors unsupported long). Source test đã compile; không gọi đây là lỗi setup hoặc chứng minh engine từng âm thầm trả sai số.
- [Run sau sửa](runs/m2-long-green/summary.json): 45 tests đạt, không failure/error/skip. Gồm 37 bài cũ đã cập nhật kiểm tra unsupported sang float/double (long là capability mới), 7 bài long và một bài kiểm tra biểu thức symbolic giữ đúng int overflow. Các giá trị kỳ vọng Java không đổi để làm xanh; những tập kết quả int cũ dùng `Math.toIntExact` khi API Value.bits chuyển sang long.
- Có 150 tổ hợp số long/toán tử kiểm tra solver với Java (`/`, `%`, `<<`, `>>`, `>>>`), gồm MIN/MAX/âm/0 và khoảng dịch -1/64/65. Kiểm tra model giữ Long.MIN_VALUE đầy đủ và negative control bác bỏ phép cộng kiểu bão hòa ở Long.MAX_VALUE.
- Java replay kiểm tra long lớn hơn int, tăng Long.MAX_VALUE, mixed promotion, MIN literal, casts, ternary và compound assignment; chia 0 được ghi đúng target ArithmeticException. Bài `int MAX + 1 + long 0` phải ra -2147483648, không phải +2147483648; kiểm tra cả concrete replay và solver term.
- 20 hàm/case chạy hai lần bằng process mới: 66 lượt replay cũ + 22 lượt long, tổng 88. Mỗi lần giữ source snapshot, inputs, typed driver, compile/replay command/stdout/stderr/receipts và query artifacts nếu có. Đây là lượt chạy, không phải 88 đầu vào duy nhất hay mục tiêu coverage.
- [So sánh giới hạn](runs/m2-long-green-review.json): 482 cặp file mô hình/solver/driver/values/results giống từng byte, không bỏ giá trị cụ thể khi so sánh. Chưa phải gate determinism toàn hệ thống/năm lần M6.
- Domain compile độc lập và scanner đạt; corpus/spike/manifest/legacy khớp snapshot trước sửa. [Kiểm tra toàn vẹn](runs/m2-long-validation/summary.json) lưu command/receipts/tool hash và seal red/green, chỉ chứng minh byte không đổi từ lúc chốt, không thay semantic oracle.

Ví dụ để kiểm định: [các đầu vào tìm được cho overflow](runs/m2-long-green/long-overflow-1/), [driver cho chia 0](runs/m2-long-green/long-division-1/input-0/JcatReplay.java), [báo cáo JUnit](runs/m2-long-green/surefire-reports/jcat.domain.LongSliceTest.txt). Mở `input-N/values.txt` và `JcatReplay.java` cạnh nhau để thấy giá trị 64 bit và phép gọi Java gốc.

Lệnh trước/sau: `python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-long-red`, rồi cùng lệnh với `m2-long-green`. Source/POM của mỗi revision ở `build/`; không sửa run đã lưu. Summary: `python3 -B acceptance/harness/summarize_m2.py acceptance/runs/m2-long-green acceptance/runs/m2-long-green-review.json narrow-byteBranch narrow-shortBranch narrow-charBranch narrow-effects storage-byteStep storage-byteBranch storage-shortStep storage-charStep storage-locals storage-guarded long-overflow long-mixed long-division long-shift long-narrowing long-conditional`. Dùng tên output mới nếu chạy lại.

## Thiết kế thực tế

`JavaPrimitive.LONG` dùng INT64; Expr.literal/Value.bits/Terms.literal giữ long. Value INT32 vẫn được chuẩn hóa 32 bit sau từng phép toán. Binary promotion dựa từng cặp operand, không dùng kiểu cuối toàn chuỗi. Ternary chỉ evaluate nhánh được chọn rồi chuyển sang kiểu đã resolve. Solver encode constants/model theo 32/64 bit, sign-extend int sang long, extract bit thấp khi narrowing; shift mask theo vế trái. Driver phát suffix `L` cả inputs và expected outcomes.

Các lớp sửa: domain JavaPrimitive/Terms/PrimitiveIr/PrimitiveExecution, frontend PrimitiveLowerer, solver Z3Solver, driver JavaReplay; thêm LongSliceTest, fixture LongExpressions và mở rộng harness. Không nâng dependency hoặc sửa M0 oracle. IR/values thay đổi nội bộ được snapshot theo run; không so byte giữa hai revision như cùng schema.

## Giới hạn

Đây là kiểm tra phần numeric được nêu, không chứng nhận mọi tổ hợp Java integral. Không có full CFG cạnh, trace nhánh độc lập hoặc stage result/evidence bundle đầy đủ nên A03–A05 toàn M2 vẫn PARTIAL. Case không có nhánh chỉ sinh seed trong CLI; những đầu vào biên có thêm trong unit tests, không giả làm chứng nhận phủ miền số. Solver không được gán PASS cho case không hề có query. Float/double, loops/heap/calls tổng quát chưa được mở bởi thay đổi này. Chưa chuyển M3 và không làm UI/API M6.

Hai skill yêu cầu giữ nguyên red run, kiểm tra Java gốc và không nâng test/byte-integrity pass thành milestone approval. Không có câu hỏi mới cần người dùng quyết định trong phạm vi đã duyệt.
