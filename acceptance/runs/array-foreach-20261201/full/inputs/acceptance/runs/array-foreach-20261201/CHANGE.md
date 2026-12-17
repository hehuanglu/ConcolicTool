# Enhanced for trên mảng Java 11

Yêu cầu ngày 01/12/2026 mở phần lowering enhanced for cho các kiểu mảng hiện
có. D10 và profile mảng quy định kiểu phần tử. D08 và D16 quy định giới hạn
vòng lặp và trạng thái PARTIAL. A03 kiểm tra CFG và thứ tự đánh giá. A05 kiểm
tra materialization và replay trên Java nguồn.

JLS 11 §14.14.2 yêu cầu giữ tham chiếu của biểu thức mảng một lần, duyệt
theo chỉ số, và gán phần tử vào biến theo binding mỗi vòng. Reproducer
`evaluateOnce` dùng `rows[index++]`, kể cả hàng rỗng. `capturedArray` phân biệt
việc giữ tham chiếu với việc đọc lại biến mảng. Oracle là fixture gốc biên
dịch bằng javac 11. Bộ kiểm tra bao gồm CFG, frontend, Java replay, CLI và
full JUnit với cấu hình corpus/native hiện hành.
