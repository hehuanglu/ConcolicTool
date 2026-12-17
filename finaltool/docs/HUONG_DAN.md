# JCAT — hướng dẫn sử dụng

JCAT sinh dữ liệu kiểm thử cho một method Java bằng thực thi concolic: kết hợp chạy cụ thể với ràng buộc symbolic, giải bằng Z3, rồi chạy lại Java để kiểm tra kết quả và trace. Công cụ dựng đồ thị luồng điều khiển (CFG), báo các cạnh đã phủ và hỗ trợ masking MC/DC. Đây là engine và giao diện cục bộ đang phát triển, không phải chứng nhận hỗ trợ toàn bộ Java 11.

## Chuẩn bị và chạy

Cần JDK 11, Maven, Python 3, cache Maven offline và thư viện Z3 4.16.0 JNI phù hợp hệ điều hành/kiến trúc. Mặc định cache nằm tại `finaltool/.local/maven-repository/`, native tại `finaltool/.local/z3/`; chúng phải được chuẩn bị trước. Xem [runbook và xử lý lỗi](../../README.md#chạy-bằng-frontend-đơn-giản). Kiểm tra `java -version` và `mvn -version` dùng Java 11.

Từ thư mục gốc repository:

```sh
python3 -B finaltool/tools/serve_frontend.py
```

Đợi dòng `FRONTEND=http://127.0.0.1:8787`, mở địa chỉ đó và giữ Terminal chạy.

1. Chọn file `.java` UTF-8 tự biên dịch được với Java 11, không phụ thuộc file khác; hoặc bấm nút nạp ví dụ.
2. Chọn method, thuật toán exploration và loại test **BRANCH** hoặc **MCDC**, rồi bấm **Run**. Method ngoài profile sẽ hiện lý do và không cho chạy. Coverage chỉ tính cho method được chọn.
3. Xem source, CFG, các test sinh được, kết quả replay và bảng coverage. Có thể tải báo cáo Markdown, JSON và artifacts từ giao diện.

![Chọn file, method, thuật toán và loại test](images/setup.png)

CFG hiển thị cấu trúc điều khiển của method; ví dụ dưới đây dùng enhanced `for`, `continue` và `break`:

![Source và đồ thị luồng điều khiển](images/cfg.png)

Báo cáo cho biết từng input, kết quả trả về hoặc exception, replay/trace, và các nhánh có hoặc chưa có test chứng kiến:

![Kết quả test và coverage các nhánh](images/results.png)

## Các trường hợp đã xử lý

| Nhóm | Phạm vi |
|---|---|
| Điều khiển luồng | `if`, toán tử ba ngôi, `switch` integral; `for`, `while`, `do-while`, enhanced `for` trên mảng; `break`, `continue`, `return`, kể cả một số trường hợp có nhãn. Enhanced `for` trên `Iterable` chưa hỗ trợ. |
| Primitive | `boolean`, `byte`, `short`, `char`, `int`, `long`; các phép số học, so sánh, chuyển kiểu, gán và điều kiện short-circuit trong profile. Float/double solving nằm ngoài phạm vi. |
| Mảng | Mảng một chiều integral và một số mảng nhiều chiều `int`, `long`, `boolean`; truy cập, cập nhật, độ dài, null và alias trong phạm vi đã triển khai. Enhanced `for` hỗ trợ mảng `byte`, `short`, `char`, `int`, `long`, `boolean` một chiều và `int`, `long`, `boolean` nhiều chiều. |
| Chuỗi và wrapper | `String` có các API được đăng ký như `length`, `charAt`, `substring`, `equals`, `contains`, `startsWith`, `endsWith`, `indexOf`, `lastIndexOf`; không phải mọi overload/API. `Integer`, `Boolean`, `Character` và một số `Math` methods có profile riêng. |
| Reference và calls | Một số object fields/alias, `List<Integer>` size/get và lời gọi theo model được giới hạn; không suy rộng thành hỗ trợ mọi object, collection hoặc API. Method instance cần constructor không tham số truy cập được. |
| Exception | Có thể ghi nhận exception đích như chia cho 0, null; `throw null` và `throw` tạo trực tiếp một số exception JDK được hỗ trợ. `try/catch/finally`, rethrow và exception tự định nghĩa trong `throw` chưa hỗ trợ theo [kết quả kiểm thử](../../acceptance/runs/explicit-throw-20261201-rjKNmL/RESULTS.md). |

Xem [Java semantics profile](../../JAVA_SEMANTICS_PROFILE.md) để biết chi tiết các overload, ràng buộc identity và giới hạn từng capability.

## Độ phủ

- **BRANCH — cạnh mục tiêu CFG:** `100 × số cạnh mục tiêu có witness / tổng số cạnh mục tiêu`.
- **MCDC — masking short-circuit MC/DC:** `100 × số điều kiện có cặp witness / tổng số điều kiện mục tiêu`.

## Thuật toán tìm kiếm đường đi

Cả hai thuật toán đều dùng cùng interpreter, CFG, solver, bounds và replay; có thể chọn trên giao diện hoặc qua `--exploration`:

| ID | Cách tìm |
|---|---|
| `prefix-negation` | Mặc định. Từ đường chạy đã quan sát, giữ các điều kiện phía trước và phủ định một quyết định để solver tìm input cho hướng khác; sau đó replay để kiểm tra. |
| `legacy-coverage-directed` | Ưu tiên cạnh CFG hoặc cặp MC/DC còn thiếu. Dùng DFS có trọng số và seed cố định để hướng tới mục tiêu, chọn điểm rẽ từ prefix đã được xác minh, giải ràng buộc rồi replay. Đường DFS chỉ dẫn hướng, không tự tính coverage. |

