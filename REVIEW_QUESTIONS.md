# JCAT — câu hỏi cần người kiểm định quyết định

Điền câu trả lời ngay dưới `Trả lời:`. P0 chặn acceptance/spec; P1 chặn thiết kế chi tiết; P2 có thể chốt sau.

## Cập nhật cho vòng duyệt cuối — 2026-09-03

Các câu hỏi gốc và ô trả lời được giữ nguyên. [FINAL_APPROVAL.md](FINAL_APPROVAL.md) đề xuất câu trả lời D01–D17 tương ứng Q1–Q17; chưa coi đó là ý kiến người dùng. Có thể phê duyệt toàn bộ bộ quyết định hoặc nêu riêng mã D cần sửa, không bắt buộc điền lại 17 ô. Q17 cần project/path + revision và quyền chạy trước M7, không chặn M0–M6 trên corpus đã có.

## P0 — semantics và tiêu chí thành công

### Q1 — Semantics số nguyên Java

Engine phải mô hình `int`/`long` đúng overflow two's-complement bằng bit-vector, hay dùng mathematical integer và chỉ kiểm tra range ở boundary?

Tác động: oracle cho `primitive-overflow`, solver encoding và tính tương thích Java.

Trả lời:

### Q2 — Định nghĩa một case “success”

Có đồng ý tách năm trạng thái: process completed, path solved, value materialized, driver compiled/executed, semantic oracle passed? Mức nào được tính vào KPI acceptance?

Tác động: `list-get-size` hiện chỉ đạt process completed; aggregate 13/4 không phải correctness score.

Trả lời:

### Q3 — Contract collection/array/null

Representation canonical cho array và `List` là gì? Empty, null, unresolved và unsupported có phải bốn trạng thái phân biệt không? Output `List<Integer>` mong muốn là runtime list, Java fixture hay JSON array?

Trả lời:

### Q4 — Oracle cho corpus

Ai/nguồn nào quyết định expected inputs/path coverage cho từng case? Có cho phép nhiều model hợp lệ, và so sánh theo branch coverage hay exact concrete values?

Trả lời:

### Q5 — Ngưỡng cutover

Điều kiện bỏ engine mutable-AST là 100% corpus semantic pass, không regression trên project thật, hay cutover theo capability? Case unsupported phải fail-fast hay fallback?

Trả lời:

## P1 — phạm vi và policy kiến trúc

### Q6 — Snapshot spike có được merge như bridge không?

Giữ ba thay đổi spike như bản vá chuyển tiếp, hay chỉ dùng làm bằng chứng rồi triển khai thẳng typed IR? Nếu giữ, điều kiện xóa JDT node-property snapshot là gì?

Trả lời:

### Q7 — Mock/call-boundary policy

Project-local call mặc định inline, execute concrete hay mock? Ưu tiên hỗ trợ static, instance, constructor, object/array return, overload và side effects thế nào?

Trả lời:

### Q8 — Loop/path completeness

Giới hạn loop unrolling, recursion, path count và timeout là gì? Khi vượt giới hạn, result là partial-with-diagnostic hay failure?

Trả lời:

### Q9 — Determinism contract

Artifact nào phải byte-identical? Có loại duration/timestamp khỏi canonical output không? Khi có nhiều solver models, chọn model canonical hay chỉ yêu cầu cùng coverage?

Trả lời:

### Q10 — Heap, alias và null

V1 cần object identity, field mutation, alias, arrays-of-objects và null dereference đầy đủ, hay chỉ primitive/immutable subset?

Trả lời:

### Q11 — Package/project shapes

Cần hỗ trợ ngay Maven/Gradle multi-module, nested source roots, generated sources, JPMS và default package ở mức nào? Package relocation có bắt buộc không?

Trả lời:

### Q12 — Java/toolchain support

Java releases, preview features, Lombok/annotation processors và dependency resolution nào là acceptance target đầu tiên?

Trả lời:

## P2 — vận hành và bằng chứng còn thiếu

### Q13 — Request isolation/concurrency

Hai service cần chạy bao nhiêu job đồng thời? Có yêu cầu reproducible dưới concurrent load và tenant isolation không?

Trả lời:

### Q14 — End-to-end transport validation

Có bắt buộc rerun upload → artifact → unit-testing qua HTTP thật trong môi trường cho phép bind socket trước khi chấp nhận baseline không?

Trả lời:

### Q15 — Input domains

Domain mặc định cho `char`, Unicode String, array/List length, floating special values và unconstrained references là gì? Có phải cấu hình và ghi vào manifest không?

Trả lời:

### Q16 — Diagnostic policy

Marker chung, caught exception và substituted `null` phải làm job fail, degraded hay warning? Diagnostic có cần stable error code + source provenance không?

Trả lời:

### Q17 — Dữ liệu project thật

Có project/method đại diện nào được phép dùng làm acceptance suite ngoài corpus tổng hợp không? Cần snapshot/version và chính sách bảo mật nào?

Trả lời:
