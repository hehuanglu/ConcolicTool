# JCAT finaltool

Đích tool hoàn thiện theo yêu cầu người dùng. Đang triển khai M2 (primitive và CFG cấp lệnh), chưa phải bản thay thế engine chạy sản phẩm.

Workflow giữ nguyên: preprocess project → chọn method/coverage → concolic → sinh/chạy test → kết quả. M2 có CLI nội bộ tìm đầu vào và đối chiếu Java gốc; chưa chứng nhận coverage và không tự triển khai API M6.

Không ưu tiên UI: khi có API, có thể kiểm tra bằng curl/Postman/test client và đối chiếu response cùng artifacts. `frontend` trong source bên dưới là bộ phân tích Java, không phải giao diện người dùng. Ghi chú này không thay đổi gate/phạm vi phê duyệt M6–M7.

- `src/main/java/jcat/domain`: dữ liệu immutable, không phụ thuộc JDT/Z3.
- `src/main/java/jcat/frontend`: JDT 3.33.0, source registry và cấu hình project Java 11.
- `src/test/java`: regression/negative controls M1 và phần int/boolean M2.
- Evidence nằm ngoài bản tool, tại `../acceptance/runs/`.

Mocking ở M5 sẽ dùng Mockito 4.11.0 với explicit returns/fixtures đã duyệt; không dùng mock để làm giả kết quả kiểm định.

CLI hiện ghi `run-status.json` (schema nội bộ `jcat-m2-stage-report`, version 1). Nó tách trạng thái process/solver/materialization/driver/oracle, compile/replay theo input và nguồn `seed` hoặc query SAT đã tạo input. Không query thì solver NOT_RUN; replay đúng vẫn oracle PARTIAL vì chưa kiểm chứng phủ nhánh. Báo cáo được ghi cho lỗi kiểm soát được sau khi tạo output mới, nếu thư mục còn ghi được; không ghi đè output cũ. Đây chưa phải manifest evidence đầy đủ hay schema API M6.

Cập nhật đo nhánh M2: mỗi input chạy Java gốc trước, sau đó chạy riêng bản sao đã chèn phép ghi nhận cho if/ternary/short-circuit. `instrumented-source/branch-sites.txt` ánh xạ NodeId về source; `input-N/branch-replay/` giữ chương trình kiểm tra, log, `branch-trace.txt` thực tế và `expected-control-trace.txt` từ mô hình. So cả thứ tự lẫn giá trị, nên hai nhánh trả cùng kết quả vẫn phân biệt được. `branchTrace=PASS` chỉ xác nhận nhóm sự kiện này khớp; oracle vẫn PARTIAL. Điều kiện hằng được công bố là chưa đo để giữ compile-time semantics; boolean-value goals và divisor checks chưa nằm trong nhóm trace này. Xem [M2_TRACE_CHANGE.md](../acceptance/M2_TRACE_CHANGE.md).

M2 hỗ trợ int/boolean và byte/short/char cho biến cục bộ có giá trị khởi tạo, tham số và kết quả trong static methods của slice hiện tại. Ví dụ `(byte)130` ra `-126`, `(char)-1` ra `65535`; tăng byte từ 127 ghi lại -128. Cast và kiểu khai báo được giữ riêng trong IR. Đầu vào ngoài miền kiểu bị từ chối; driver sinh lời gọi đúng kiểu để tránh chọn nhầm overload. Xem [ghi chú kiểm định storage](../acceptance/M2_STORAGE_CHANGE.md).

Cập nhật long: đã thêm giá trị 64 bit, biến/tham số/kết quả, phép toán và casts trong slice này. Int vẫn tính 32 bit cho tới khi cần promote; dịch bit lấy độ rộng vế trái. Driver phát literal `L`, model không bị cắt xuống 32 bit. [M2_LONG_CHANGE.md](../acceptance/M2_LONG_CHANGE.md) ghi phạm vi/bằng chứng mới. Chưa đủ để đóng M2; float/double vẫn explicit unsupported.

## Kiểm tra phần hiện có

Yêu cầu Oracle/OpenJDK11, Maven, dependencies JDT3.33.0/JUnit4.12/Z3 4.16.0 và native Z3 tương ứng hệ điều hành. Tại root JCAT:

```sh
python3 -B acceptance/harness/run_m2.py acceptance/runs/m2-NEW
```

Harness build/test bản sao trong thư mục mới, lưu receipts/source hashes và kiểm tra legacy không đổi. Hoặc chạy `mvn -f finaltool/pom.xml test -Djcat.native=/đường/dẫn/native-z3`; khi chuyển finaltool khỏi root JCAT, truyền thêm `-Djcat.corpus=/đường/dẫn/corpus` cho regression fixtures. Native path harness hiện được cấu hình cho bundle macOS ARM64 trong repository.

CLI `jcat.cli.PrimitiveCheck` nhận lần lượt project root, source root, chữ ký hàm (ví dụ `PrimitiveBasic#classify(IZ)I`), thư mục đầu ra mới và thư mục native Z3. Harness lưu đầy đủ classpath và lệnh Java thực tế trong từng `cli-*/` của run để tái hiện; chưa có HTTP API.

Tham số thứ sáu tùy chọn là `BRANCH` (mặc định) hoặc `MCDC`. CFG được dựng và
thực thi theo lựa chọn, lưu tại `cfg-BRANCH.txt` hoặc `cfg-MCDC.txt`; mỗi input
lưu `cfg-edge-trace.txt`. `cfg-goals.txt` ghi WITNESSED/NOT_WITNESSED theo cạnh.
Với MCDC, `mcdc-witnesses.txt` ghi cặp input quan sát được cho từng điều kiện
hoặc NOT_WITNESSED. Policy hiện là masking MC/DC phù hợp Java short-circuit;
không phải unique-cause MC/DC và không chứng nhận điều kiện thiếu witness là
không thể tới. CFG giữ hai nút kết quả đúng/sai riêng trước khi nhập luồng, nên
vẫn phân biệt được quyết định khi thân hai nhánh cùng đi đến một lệnh.
`coverage-config.txt` công bố chính xác phạm vi này.

Switch hỗ trợ selector byte/short/char/int, default đúng Java 11, nhóm nhãn,
fall-through, break/return và switch lồng nhau. Chỉ cạnh switch chọn vào một case
được tính; đi tiếp qua thân case khác không phủ nhánh chọn case đó. Không có
default thì cạnh no-match chỉ phục vụ thực thi. Probe ghi giá trị chọn case từ
selector thực của Java, không chèn vào thân case để suy đoán nhánh được chọn.

Giới hạn: MCDC hiện tách &&/||/! của if và kiểm tra cặp witness quan sát được;
CFG hạ đệ quy `?:`, `&&`, `||` dưới arithmetic, cast, assignment, initializer
và return trong primitive slice. Calls, fields và arrays vẫn ngoài slice.
Chưa có proof infeasible/unique-cause. While/do/basic-for và labeled controls đã
có CFG với bound 3; enhanced-for vẫn hoãn. Object/null báo `UNSUPPORTED_OBJECT_NULL` trước execution;
chưa phải hỗ trợ một phần method chứa object. Xem [M2_CFG_CHANGE.md](../acceptance/M2_CFG_CHANGE.md)
và [M2_MCDC_CHANGE.md](../acceptance/M2_MCDC_CHANGE.md).

Xem [handoff M2](../M2_CONTEXT_HANDOFF.md) để biết trạng thái hiện tại và điểm tiếp tục. `partial=false` chỉ áp dụng mô hình đang khám phá, không phải chứng nhận phủ hết nhánh hoặc hoàn thành M2.
