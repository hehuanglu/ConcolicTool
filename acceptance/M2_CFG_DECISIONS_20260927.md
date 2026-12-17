# M2 — quyết định CFG theo ủy quyền

Ngày 27/09/2026. Quyền quyết định kỹ thuật từ user tại
[FINAL_APPROVAL.md](../FINAL_APPROVAL.md), log dòng 757, timestamp
2026-09-26T20:12:32.463Z. Đây là review của assistant trong phạm vi ủy quyền,
không giả thành user sign-off cho từng expectation hoặc milestone acceptance.

## M2-CFG-01: giữ labeled statements theo source

Java 11 [JLS 14.7/14.15/14.16](../references/cache/2026-09-03-v3/jls-14.html)
xác định label scope, break target và continue target. Mỗi labeled statement
phải giữ identity/span của chính construct, không ghi đè label của child.
Chuỗi `outer: inner: ...` giữ hai scopes: `break` có thể nhắm mỗi labeled
statement; `continue inner` hợp lệ nếu inner trực tiếp label một iteration
statement. Không biến outer label của labeled statement thành loop alias.

Quyết định: IR giữ một wrapper `label` cho từng construct; CFG phát node/edge
NORMAL từ wrapper tới body. Labeled break tới continuation sau construct;
continue được đăng ký chỉ cho body while/do/basic-for trực tiếp và target đúng
condition evaluation hoặc for-update. Body/condition effects không chạy thêm
lần do wrapper; synthetic/source provenance phân biệt rõ.

Oracle dự kiến: fixtures chained block break, while/do/for continue trên
source gốc Java 11; expected values và target anchors suy từ source/JLS trước
red, original JVM kiểm chứng độc lập. Control sai `continue outer` khi outer
label một labeled statement phải bị Java compiler/frontend bác. Bound 3,
path/query/job limits giữ nguyên. Không bỏ coverage goals để làm xanh.

## M2-CFG-02: scope và cách kết luận

M2 tiếp tục primitive static methods, integral/boolean, if/ternary/logical,
assignment, switch integral, basic for/while/do và labeled break/continue.
Enhanced-for array/List thuộc phần runtime/heap của M4 theo dependency hiện
hành; giữ explicit unsupported trong M2 và không coi A03 toàn dự án đã đóng.
Float/double, reference library calls và try/catch/finally ngoài primitive
slice giữ diagnostic hiện hành. Không dùng exclusion để né source hợp lệ
trong phần syntax đã hỗ trợ như chained labels.

Golden CFG phải kiểm source mapping cùng control targets và evaluation order;
byte/hash/replay pass riêng lẻ không đủ đóng A03. Missing witness vẫn PARTIAL
nếu chưa có proof; hai repeats M2 không thay five-run M6. A04 lifecycle/numeric
và primitive A05 typed codec/producer bundle vẫn cần deliverable riêng.

Các profile v1–v3 lịch sử giữ `CANDIDATE_NOT_APPROVED` và receipts nguyên bytes.
Ủy quyền mới cho phép assistant review/chọn expectation tiếp theo bằng Java
11; không retroactively đổi receipts hoặc user reviewer status của chúng.

## M2-CFG-03: basic-for declaration initializers

Red source-mapping test phát hiện `VariableDeclarationExpression` trong
`for(int i=0;...)` bị unsupported, dù basic-for thuộc syntax M2. Quyết định:
lower mỗi declaration fragment thành typed assignment theo binding identity,
giống local declarations, giữ source riêng và thứ tự trái sang phải. Tất cả
initializers chạy một lần trước condition; updater list chạy đúng thứ tự,
kể cả sau continue. Không đưa variables ra ngoài lexical scope bằng text keys.
Java 11 JLS 14.14.1/14.4 là căn cứ; reference/uninitialized declarations ngoài
contract vẫn explicit unsupported. Đây là mở rộng implementation trong basic
for đã được hỗ trợ, không nới bounds hoặc dùng exclusion né case hợp lệ.
