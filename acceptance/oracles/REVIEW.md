# Oracle candidates v1 — đã được người dùng duyệt

Cập nhật: user “approve all”, timestamp **2026-09-03T11:06:25.781Z**, log gốc dòng **1689**, sau phần giải thích ba mục bằng ví dụ. [approval-v1.json](approval-v1.json) pin hash catalog/fixtures và nguồn nguyên văn. Giữ bound 3, báo PARTIAL cho while ngoài bound; Mockito dùng giá trị giả lập theo hợp đồng đã xác định. Các câu hỏi bên dưới giữ như lịch sử review, không yêu cầu trả lời lại. Nội dung catalog và evidence cũ không bị sửa để đổi trạng thái quá khứ.

Nguồn máy đọc: [candidates.json](candidates.json); reviewStatus `PENDING_USER_REVIEW`. Assertions được viết từ source gốc, không lấy output legacy làm expected. Mỗi run lưu source hashes và bản catalog dùng khi chạy. Duyệt D01–D17 không tự duyệt file mới này.

## Inventory 17 cases và phạm vi

- primitive-basic: int/boolean, if và ternary; ba kết quả 0/-1/1.
- primitive-overflow: int addition và comparison; MAX+1 wrap gây nhánh true.
- string-basic: `java.lang.String.length()I`, `charAt(I)C`, && short circuit; null receiver là target NPE.
- string-substring: `length()I`, `substring(II)Ljava/lang/String;`, `equals(Ljava/lang/Object;)Z`; guard tránh substring ngoài bounds trong case này.
- array-index: 1D int array read; normal/bounds/null outcomes.
- list-get-size: `java.util.List.size()I`, `get(I)Ljava/lang/Object;` với Integer generic binding, unboxing; empty/nonempty/null receiver/null element.
- object-field-basic: instance field initialized 7 + parameter; Java wrapping.
- object-alias-shadow: alias=this, parameter cùng tên field, write/read qua cùng identity.
- loop-for-while: for + while, int accumulation; gap giới hạn bên dưới.
- loop-enhanced-for: int[] enhanced-for, accumulation/overflow/null; không đại diện List enhanced-for.
- ternary-return: conditional expression, unary minus; MIN_VALUE negation wraps.
- logical-assignment: local boolean assignment, && và division; x=0 không đánh giá RHS.
- mock-static: local static call score(x)=x*2 rồi +1; candidate chạy helper gốc, mock plan M5 cần typed rule tương đương.
- mock-object-return: local factory trả Result(value=x), field read; fixture không cấp quyền constructor mocking.
- package-basic: alpha.beta package, identity.
- nested-source-root: app.feature gọi app.shared.Helper.increment; source companion cũng được hash/compile.
- repeated-primitive-basic: cùng branches primitive-basic; legacy chạy hai fresh processes và giữ cả hai capture, chưa chứng nhận determinism M6.

Như vậy bốn String methods tối thiểu thực sự cần cho corpus là length(), charAt(int), substring(int,int), equals(Object). Các overload khác không tự được đưa vào v1.

## Những quyết định cần trả lời

1. Bạn có chấp thuận assertions/target exceptions và branch goals trong `m0-oracle-candidates-v1` làm oracle cho các capability tương ứng không? Nếu sửa, nêu case/assertion; chưa dùng chúng để cấp semantic PASS cho engine.
2. `loop-for-while`: while true đòi n>=7 nên không có witness trong for bound 3. Giữ bound 3 và báo PARTIAL cho goal đó, hay duyệt profile kiểm định riêng có bound lớn hơn? Chưa thay config; n=7 chỉ được chạy trong direct Java oracle candidate, không claim đạt trong bounded engine.
3. Hai mock cases: candidate đề nghị mock return/field đúng helper gốc (score=x*2, Result.value=x), không arbitrary return. Nếu ý định của người kiểm định là đánh giá mock boundary với hợp đồng khác, cần chỉ rõ trước M5.

## Fixture mở rộng mới

[FeatureCandidates.java](../fixtures/FeatureCandidates.java) kiểm tra custom size/get, hai Lists khác identity, alias, overflow/promotion/narrowing, short-circuit side effects, UTF-16 và empty List. Đây là ứng viên, chưa phải bộ A02–A08 đầy đủ. Harness có negative control oracle saturating overflow sai và compile failure sau một run thành công; deadline được kiểm tra riêng ở harness, không giả làm Java target semantics. Chưa có kiểm tra đầy đủ user cancellation/descendants.
