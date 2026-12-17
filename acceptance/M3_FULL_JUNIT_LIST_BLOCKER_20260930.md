# M3 — blocker riêng của full JUnit: List/boxed Integer

Ngày 30/09/2026. Lượt này chỉ chẩn đoán lỗi List đang có; không sửa `List<Integer>`, boxed `Integer`, oracle, bounds, hoặc chạy full JUnit. Quyền Mức A/M3 ở `FINAL_APPROVAL.md`; thứ tự Reference → String → Array trước List ở `M3_WORKFLOW.md` và checkpoint hiện hành. Chẩn đoán không phải List semantic pass hoặc quyền mở full gate.

## Hai triệu chứng đã tách

1. Saved full build `acceptance/runs/m3-continue-full-build-20260928-01/surefire-reports/jcat.domain.ReferenceSliceTest.txt`: `listEmptyNullUnboxingDualAndAliasReplay` nhận `1` khi Java oracle đòi `7` ở `M3References.first(List<Integer>)`; `solverFindsStringAndListWitnessesAndNativeBounds` dừng ở `JAVA_REPLAY_FAILED`. Raw này có 166 JUnit, 1 failure + 1 error; không ghi lại thành kết quả full build mới.
2. Chạy chẩn đoán mới trên bản copy source của lượt này tại `acceptance/runs/m3-ref-string-array-20260930-01/list-diagnostic/` (2 test chẩn đoán, process exit 0; `phase.json` có input hashes): `first([7,9])` cho model `1`, Java replay bác; `get([7,9],0)` cho `7` và replay đạt. `dual` cho `21`, `alias` với hai list khác ID cho false, cùng replay đạt. Seed null và empty của `first` replay đạt. Solver chỉ chạy `first` (không có String): witness List không rỗng với tám số 0 cho model `1`, Java replay bác; null và empty replay đạt. Vì vậy lỗi mixed test cũng tái hiện bằng **riêng List**, không cần quy cho String.

## Nguyên nhân trong đường thực thi hiện tại

`M3References.java:9` có `return a.size()==0?-1:a.get(0);`. `LibraryRegistry` nhận resolved `List.get(int)`; `PrimitiveExecution.java:431-433` giữ payload `Integer` trong `SymbolicReference.boxed`, còn `Value.bits=1` là mã reference nội bộ. `get` được return trực tiếp đi qua `unbox` ở `PrimitiveExecution.java:364-378`, nên lấy payload `7`.

Với nhánh `get` của biểu thức ba ngôi, `ControlFlowGraph.java:325-329` chọn promotion bằng cách so `Sort`; từ `REFERENCE` sang `INT32` nó tạo `cast:int`. `PrimitiveExecution.java:286-290` chạy cast này qua overload `convert(Value, JavaPrimitive)` tại dòng 461-463. Overload đó chuyển `value.bits` và `value.term` trực tiếp, nên nó chuyển mã reference `1` thành giá trị int `1` thay vì unbox payload. Nhánh `-1` vẫn đúng. Đây là nguyên nhân chung phù hợp cả failure trực tiếp và solver witness replay failure; không có bằng chứng cho một lỗi String riêng trong hai triệu chứng này.

## Điều kiện quay lại List và full gate

Lát cắt List kế tiếp cần hạ conditional numeric promotion qua unboxing Java 11 trên cả concrete và symbolic term, giữ null-unboxing NPE, thứ tự đánh giá và trace. Kiểm riêng `first` nonempty/empty/null, `get` trực tiếp, dual/alias, wrong-outcome control và solver witness; giữ nguyên Java oracle. Sau đó chạy full JUnit từ source cuối, rồi full M2 primitive + M3 profile từ đúng tested build theo workflow. **Full JUnit/full gate chưa chạy trong lượt này**; blocker vẫn mở cho đến khi sửa và kiểm định List theo lệnh tiếp theo của người dùng.

