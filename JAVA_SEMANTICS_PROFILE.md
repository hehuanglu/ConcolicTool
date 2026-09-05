# Java semantics profile — đầu vào cho plan

Target: Java SE 11; quyết định phạm vi là D01–D17 trong [FINAL_APPROVAL.md](FINAL_APPROVAL.md). Đây là bản đồ tham chiếu, không chứng nhận implementation và không thay oracle review. Nguồn cố định trong [manifest](references/cache/2026-09-03-v3/manifest.json).

## Chuẩn và các nhóm fixture cần lập ở M0

- Integral/char: [JLS §4.2](references/cache/2026-09-03-v3/jls-4.html), [§5.1, §5.6](references/cache/2026-09-03-v3/jls-5.html), [§15.17–15.22, §15.26](references/cache/2026-09-03-v3/jls-15.html). Fixture min/max/zero, wrapping overflow, promotion/narrowing, signed/unsigned shifts và masked distance, division/remainder số âm, MIN/-1, chia zero. Không dùng Z3 Int vô hạn như Java int nếu chưa encoding width.
- Evaluation order/CFG: [JLS §15.7, §15.23–15.26](references/cache/2026-09-03-v3/jls-15.html), [§14.12–14.17](references/cache/2026-09-03-v3/jls-14.html). Fixture side effects, short-circuit, ternary, assignment location, break/continue/return, array và Iterable enhanced-for riêng.
- Binding/identity: [JLS chương 6](references/cache/2026-09-03-v3/jls-6.html), §15.12 invocation. Fixture shadowing, overload, owner hierarchy, hai receivers cùng type, custom `size/get`; JDT snapshot không thay resolved signature contract.
- Heap/arrays/null: [JLS §4.3](references/cache/2026-09-03-v3/jls-4.html), [chương 10](references/cache/2026-09-03-v3/jls-10.html), §15.10, §15.21.3. Fixture alias vs distinct object, fork writes, 1D integral arrays length/index bounds, null receiver; phân biệt reference equality và value equality.
- String: [API Java 11](references/cache/2026-09-03-v3/String.html), [JLS §3.10](references/cache/2026-09-03-v3/jls-3.html). Pin từng owner/name/descriptor trước khi implement bốn models trong plan; không coi mọi overload/method legacy là đã hỗ trợ. Fixture empty, escaping, UTF-16 surrogate/code units, substring boundaries và charAt invalid index. String length/index đo UTF-16 code units, không tự đổi sang Unicode code points.
- List<Integer>/boxing: [List API](references/cache/2026-09-03-v3/List.html), [Integer API](references/cache/2026-09-03-v3/Integer.html), JLS §5.1.7–5.1.8. Profile size/get, hai Lists độc lập và alias, bounds, empty/nonempty, null/unboxing; không dispatch theo tên đơn thuần. List mutable operations không tự được thêm vào scope.
- Exceptions: [JLS chương 11](references/cache/2026-09-03-v3/jls-11.html). Target exception hợp lệ phải có expected outcome và replay; lỗi nội bộ materializer/solver không được đổi thành null hoặc target exception. Full try/catch/finally/resources ngoài v1.

## Bounds là quyết định dự án, không phải Java semantics

D08: loop 3, call depth 3, paths 100, solver 5 giây/query, job 60 giây. D15: String tối đa 16 UTF-16 code units, containers length 0–8, seed 0. Chạm giới hạn báo partial và ghi goals chưa đạt; không suy ra infeasible. Float/double solving và các exclusions theo ledger, không mở rộng từ nội dung cache.

## Gate trước khi công nhận semantics

Map 17 corpus cases và fixtures mở rộng tới rule/descriptor/branch goals; assertions oracle độc lập trên source gốc, có revision và reviewer status. So replay concrete output/exception với candidate, không lấy legacy result làm truth. Cache đủ để lập plan nhưng chưa thay thế các deliverable A01–A08.

## Điểm cần chốt trong plan chi tiết

Cập nhật M0: bốn signatures từ corpus đã được ghi tại [oracle review](acceptance/oracles/REVIEW.md): String.length(), charAt(int), substring(int,int), equals(Object). Null/exception examples và loop PARTIAL policy đã được user duyệt tại [approval-v1.json](acceptance/oracles/approval-v1.json). Những lưu ý dưới đây giữ như yêu cầu kiểm soát chi tiết; không phải yêu cầu duyệt lại ba mục đã trả lời.

- Danh sách chính xác bốn String model signatures/overloads phải được ghi rõ: tài liệu hiện gọi “bốn models” nhưng chưa có registry contract đầy đủ; không tự suy ra từ adapter legacy nhiều methods.
- Policy null elements/boxing và expected target exception từng fixture cần được thể hiện trong oracle matrix để người kiểm định duyệt ở M0.
- Không yêu cầu duyệt lại D01–D17; nếu chốt các chi tiết trên làm đổi scope, chỉ trình riêng phần thay đổi.
