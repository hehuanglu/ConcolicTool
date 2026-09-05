# M2 — biến, tham số và kết quả byte/short/char

## Kết quả dễ kiểm định

Đã bổ sung khả năng dùng byte/short/char làm biến có khởi tạo, tham số và kết quả trong hàm static. Ví dụ byte 127 tăng một lần thành -128; char 0 giảm một lần thành 65535. Phép `x++` trả giá trị trước khi tăng, `++x` trả giá trị mới. Đầu vào byte 128 không hợp lệ và bị từ chối, không tự sửa hộ.

- [Trước sửa](runs/m2-storage-red/tests/stdout.txt): 36 tests, bốn errors do `UNSUPPORTED_M2_TYPE: byte/short`. Source test biên dịch được; đây là capability chưa có, không phải lỗi cài đặt hay bằng chứng từng trả sai số im lặng.
- [Sau sửa](runs/m2-storage-green/summary.json): **37 tests đạt**, 0 failures/errors/skips (15 M1 + 22 M2). Có thêm một negative control từ chối đầu vào sai miền. Assertion từng yêu cầu storage là unsupported được thay bằng kiểm tra hành vi vừa triển khai; không đổi expected Java để làm xanh.
- **66 lượt đối chiếu Java gốc lưu artifacts**, từ 14 hàm/case chạy hai lần bằng process mới: 42 lượt corpus/casts cũ + 24 lượt storage mới. Số này là lượt replay, không phải 66 đầu vào duy nhất hay 66 mục tiêu nhánh.
- [So sánh hai lần chạy](runs/m2-storage-green-review.json): 389 cặp file được chọn giống từng byte. Giữ nguyên giá trị cụ thể; đây chưa phải gate determinism toàn hệ thống/năm lần M6.
- Bốn kiểm tra corpus/spike/manifest/legacy source không đổi; domain compile độc lập và scanner đạt. [Kiểm tra evidence](runs/m2-storage-validation/summary.json) lưu commands, receipts, tool hash và seal của cả red/green; chỉ xác nhận toàn vẹn byte từ lúc chốt.

Ví dụ có thể mở xem: [driver gọi đúng overload byte](runs/m2-storage-green/storage-byteStep-1/input-0/JcatReplay.java), [giá trị char giảm từ 0](runs/m2-storage-green/storage-charStep-1/input-0/values.txt), [ràng buộc miền byte](runs/m2-storage-green/storage-byteBranch-1/query-0/constraints.smt2). Driver/compile/replay receipts nằm cạnh từng đầu vào; source gốc được snapshot trong từng case. Tests còn đối chiếu byte 127, short 32767, char 65535 và phép gán thay đổi vế phải.

Không có nhánh trong byteStep/shortStep/charStep nên CLI hiện chỉ sinh đầu vào ban đầu cho các hàm đó; kiểm tra biên nằm thêm trong unit tests. Không dùng `partial=false` làm chứng nhận phủ mọi giá trị hoặc nhánh Java gốc. Solver được kiểm tra trên truy vấn có nhánh; case không truy vấn solver không được gán solver PASS vì replay thành công.

## Phạm vi và thiết kế đã áp dụng

Scope: Mức A D01/D03/D04/D12, RC-4/5/11, A04/A05; continue M2, no M3 or services. Support local variables, parameters and returns of byte/short/char in the existing static-method slice. Long, arrays/heap, loops and full branch-trace gates remain excluded from this change, not removed from the plan.

Invariant: preserve declared Java type separately from the int32 solver carrier. Assignment and compound assignment/increment write back with Java narrowing; postfix returns the old value, prefix the narrowed new value. Arithmetic promotes narrow operands to int. Input constraints enforce byte [-128,127], short [-32768,32767], char [0,65535]. Materialization rejects out-of-range values and emits typed literals so overloaded original methods are not confused.

Authority/oracle: existing D01 and approved FeatureCandidates.java byte promotion/wrap rule; Java 11 JLS §5.1.3, §5.2, §5.6, §15.14.2/15.15 and §15.26.2 in pinned cache 2026-09-03-v3. New tests derive from these rules and replay original Java; no new per-fixture user approval is invented, no pinned oracle bytes change.

Preservation: snapshot `runs/m2-storage-before.json`; the four existing protected snapshots in `runs/m2-start/` were verified before edits. Preserve user .DS_Store and three dirty legacy files. New run directories for old implementation, repair and regression.

Plan: add reproducing tests (old unsupported capability is not a silent-wrong-result claim); add declared-type metadata/conversions/range constraints/typed driver arguments; replay edge cases and both branches with negative controls; retain raw evidence and report remaining M2 gaps.

Các file chính: `domain/JavaPrimitive.java`, `PrimitiveIr.java`, `PrimitiveExecution.java`, `ConcolicExplorer.java`, `frontend/PrimitiveLowerer.java`, `driver/JavaReplay.java`, `cli/PrimitiveCheck.java`, tests và `acceptance/harness/run_m2.py`. Kiểu khai báo được ghi trong values/IR; format artifact nội bộ thay đổi, không so byte với run trước như cùng schema. Không thay dependency/native bundle hoặc M0 oracle.

Lệnh chạy: `python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-storage-red` trước sửa; cùng lệnh với `m2-storage-green` sau sửa. Source/POM mỗi run giữ trong `build/`. Summary: `python3 -B acceptance/harness/summarize_m2.py acceptance/runs/m2-storage-green acceptance/runs/m2-storage-green-review.json narrow-byteBranch narrow-shortBranch narrow-charBranch narrow-effects storage-byteStep storage-byteBranch storage-shortStep storage-charStep storage-locals storage-guarded`. Luôn dùng tên run/report mới khi tái hiện.

## Còn thiếu

M2 vẫn **INCOMPLETE**: chưa có long, CFG đầy đủ cạnh/trace nhánh độc lập, stage contract/evidence bundle hoàn chỉnh và kiểm định toàn bộ tổ hợp kiểu/toán tử. Chưa chuyển M3, chưa có service API/UI. Hai skill kiểm soát thay đổi/evidence yêu cầu giữ red run và không nâng replay đầu ra thành chứng nhận coverage. Không có câu hỏi mới cần người dùng quyết định trong phạm vi hiện tại.
