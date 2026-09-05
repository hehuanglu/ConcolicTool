# M2 — dấu vết điều khiển từ Java thực thi

Phạm vi Mức A, D02/D04/D08/D12/D16, A03/A05. Thêm đối chiếu độc lập cho if, ternary và short-circuit &&/|| trong static integral slice hiện có. Không thay numeric semantics, bounds, oracle M0 hoặc mở M3/M6. Nguồn quy tắc: cache Java 11 revision 2026-09-03-v3, JLS 14.9 và 15.7/15.23/15.24/15.25; Java gốc + assertions đã duyệt vẫn là oracle kết quả.

Invariant: chạy source gốc không sửa trước; chạy bản sao có chèn probe dựa AST/span trong JVM khác; probe trả nguyên boolean, không đánh giá lại expression hay RHS bị bỏ qua. Join bằng NodeId/role, so thứ tự và giá trị với mô hình. Hai nhánh có cùng kết quả vẫn phải phát hiện trace sai. Không lấy model-trace làm runtime trace. Constant controls không được rewrite nếu làm mất compile-time constant semantics; phải công bố giới hạn, không tính là đã đo. Không tuyên bố phủ hết nhánh hay đóng M2 chỉ từ trace subset.

Before: `runs/m2-trace-before.json` (51 files); baseline corpus/spike/manifest/legacy kiểm tra bằng snapshot `runs/m2-start/`. Giữ dirty user/legacy, output mới mỗi run. Kế hoạch: test red thiếu runtime trace, AST adapter + Java replay độc lập, negative control sai nhánh cùng output, regression/baseline/evidence rồi cập nhật kết quả thật.

## Lỗi quan sát được và cách sửa

- `m2-trace-red`: 55 tests, hai failures đúng vì chưa có runtime trace; toàn bộ 53 bài cũ đạt. Đây là thiếu capability, không phải engine đã trả sai giá trị Java.
- `m2-trace-green`: 60 tests, 59 đạt. Một assertion mới đếm sai số sự kiện short-circuit cho chuỗi `x!=0 && ++a>0 && a++>0` khi x=0 (kỳ vọng 2, thực tế 3). Không có trace mismatch hoặc replay mismatch.
- `m2-trace-diagnostic`: lưu source gốc/bản instrumented/site mapping và log thật để xác định nguyên nhân. JDT biểu diễn `(x!=0 && ++a>0) && a++>0` thành hai node && lồng nhau; với x=0 có hai quyết định short-circuit false, sau đó if false. Cả hai lần tăng a không chạy; source gốc và instrumented đều trả 0. Assertion trước giả định AST phẳng nên sai. Chỉ sửa assertion số sự kiện 2→3 và thêm kiểm tra giá trị 0; không sửa engine, expected Java outcome, oracle catalog hoặc bounds để làm xanh.

## Kết quả cuối của phần thay đổi

[Run green-2](runs/m2-trace-green-2/summary.json) đạt **60 tests, không failure/error/skip**: 53 bài trước, hai bài CLI đòi runtime trace và năm bài kiểm tra trace/side effects/constant semantics/target exception. Negative control cố ý đảo quyết định mô hình trong khi cả hai nhánh vẫn trả 1 bị `JAVA_BRANCH_TRACE_MISMATCH`; đây là lỗi giả lập của test, không phải khuyết tật Java đã quan sát. JUnit logs và test source được lưu, thư mục tạm của test này đã được JUnit dọn; không quảng bá là có raw negative trace tồn tại sau run.

- 24 hàm/case chạy hai lần, **48 CLI; 102 lượt replay source Java gốc + 102 lượt replay bản sao instrumented**. 88 lượt từ bộ cũ và 14 lượt từ bốn fixture mới: cùng output/nhánh khác, side effects, constants và nested OR/ternary. Đây là lượt thực thi, không phải đầu vào duy nhất.
- [Kiểm tra 48 báo cáo](runs/m2-trace-validation/reports.json) xác nhận 102 inputs có trace verdict/receipts khớp; tổng **118 sự kiện điều khiển** được đo trong phạm vi này. Case không đi qua probe có trace rỗng; không tính nó là đã phủ một nhánh. Oracle toàn case vẫn PARTIAL.
- [So sánh hai lần chạy](runs/m2-trace-validation/comparison.json): **939 cặp file được chọn giống từng byte**, gồm source instrumented, site map, runtime trace, expected trace, driver và kết quả. Không bỏ giá trị cụ thể; chưa phải gate năm lần M6.
- [Bốn kiểm tra bộ kiểm định](runs/m2-trace-validator-controls/summary.json): bản sao không sửa được chấp nhận; đảo event, xóa trace hoặc đổi replay receipt thành exit 1 đều bị từ chối. Chỉ thay đổi bản sao dùng làm test, không sửa run gốc. Đây là kiểm tra tính nhất quán, không xác thực nguồn bằng chứng hay tự chứng minh Java đúng.
- [Hai lỗi CLI cũ](runs/m2-trace-stage-controls/summary.json) vẫn được ghi đúng: lỗi biên dịch và kiểu chưa hỗ trợ. Domain compile/scanner và bốn baseline corpus/spike/manifest/legacy đều đạt.
- [Seal các run trước](runs/m2-trace-failure-validation/summary.json), [seal/validation run cuối](runs/m2-trace-validation/summary.json) giữ command, stdout/stderr, receipts và hash công cụ. Source finaltool khớp bản build lưu lại; không đổi dependency/native version. Mọi log lỗi trước sửa được giữ nguyên theo hai skill JCAT; checksum chỉ là kiểm tra byte, không thay oracle.

## Ví dụ để kiểm định

Với `if(x>0)return 1;else return 1;`, chỉ kiểm tra giá trị 1 không phân biệt được nhánh. Xem [đầu vào ban đầu](runs/m2-trace-green-2/branch-sameOutput-1/input-0/values.txt), [trace false của đầu vào đó](runs/m2-trace-green-2/branch-sameOutput-1/input-0/branch-replay/branch-trace.txt) và [trace true của đầu vào tiếp theo](runs/m2-trace-green-2/branch-sameOutput-1/input-1/branch-replay/branch-trace.txt). [Site map](runs/m2-trace-green-2/branch-sameOutput-1/instrumented-source/branch-sites.txt) liên kết ID về vị trí trong source snapshot.

`BranchInstrumentation` lấy control sites từ AST/source registry, không từ runtime decisions do interpreter tạo. Nó chỉ sửa bản sao source theo span; wrapper nhận boolean đã được Java đánh giá, ghi ID/value rồi trả nguyên value. `JavaBranchReplay` chạy JVM riêng, đối chiếu output/exception và chuỗi sự kiện. Java gốc không sửa vẫn được compile/replay trước. Độc lập ở phần thực thi, **không phải parser độc lập**: site IDs vẫn dùng JDT/source registry chung. Có kiểm tra package-qualified owner, nested operators, side effects và source bytes không đổi.

## Giới hạn và bước tiếp theo

- Đây là **selected control trace**, chưa phải full CFG hoặc chứng nhận phủ nhánh. Chưa đo boolean-value goals và divisor-nonzero checks; constant controls được loại rõ trong `branch-sites.txt` để giữ compile-time semantics. Chưa liệt kê đầy đủ mục tiêu chưa đạt/infeasible.
- Khi trace sai/lỗi compile hoặc chạy instrumented, process FAIL, branchTrace FAIL và oracle FAIL; driver PASS nếu lượt source gốc đã thành công trước đó. Trace PASS chỉ là nhóm sự kiện đã chọn khớp; không nâng oracle thành PASS.
- Instrumentation thêm lượt compile/run nhưng giữ deadline job 60 giây, query 5 giây và subprocess 15 giây. Tests đạt không chứng nhận SLA, cancellation, arbitrary source sandbox hoặc toàn bộ Java syntax/Unicode naming. Các run thực thi ngoài sandbox chỉ dùng fixture repository đã biết.
- Full evidence/result contract, CFG cạnh đầy đủ và phần trace còn thiếu vẫn thuộc M2. Chưa chuyển M3, chưa làm UI/API M6; không có quyết định mới cần người dùng trả lời trong phạm vi đã duyệt.

## Chạy lại

Dùng tên output mới, JDK11/dependencies/native đã pin:

```sh
python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-TRACE-NEW
python3 -B acceptance/harness/validate_stage_reports.py acceptance/runs/m2-TRACE-NEW acceptance/runs/m2-TRACE-REPORTS-NEW.json
python3 -B acceptance/harness/test_trace_evidence.py acceptance/runs/m2-TRACE-NEW acceptance/runs/m2-TRACE-CONTROLS-NEW
python3 -B acceptance/harness/summarize_m2.py acceptance/runs/m2-TRACE-NEW acceptance/runs/m2-TRACE-COMPARE-NEW.json narrow-byteBranch narrow-shortBranch narrow-charBranch narrow-effects storage-byteStep storage-byteBranch storage-shortStep storage-charStep storage-locals storage-guarded long-overflow long-mixed long-division long-shift long-narrowing long-conditional branch-effects branch-sameOutput branch-constants branch-nested
```
