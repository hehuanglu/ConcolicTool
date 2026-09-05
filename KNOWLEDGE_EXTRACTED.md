# JCAT — tri thức miền cần giữ lại

Tham chiếu code trong phần trích xuất thuộc baseline; đây không phải spec đã được phê duyệt. Các mặc định triển khai và giới hạn v1 được đề xuất trong [FINAL_APPROVAL.md](FINAL_APPROVAL.md).

## Phạm vi và mức tin cậy

Tài liệu này trích xuất hành vi đáng giữ từ luồng `upload-project` → `unit-testing` → `original-tool/core-engine/cfg`. Đây là đặc tả hành vi, không phải sự xác nhận rằng implementation hiện tại luôn đúng. Nhãn **ý định** dùng cho thuật toán có thể suy ra từ cấu trúc code; nhãn **đã hiện thực** dùng khi có nhánh xử lý cụ thể.

## Luồng nghiệp vụ hai service

1. Upload lưu project, lập chỉ mục class/method vào JSON và dùng `path`, `simpleName`, `uniqueName`, `entityClass` làm hợp đồng trao đổi (`UploadServiceImpl.java:150-163`, `:167-233`).
2. Unit-testing đọc `tmp-prjt.json`, chọn `JavaMethodNode`, lấy file + method, rồi gọi concolic engine (`UTestServiceImpl.java:38-63`).
3. Engine parse source, build CFG, liệt kê path theo coverage, symbolic-execute từng path, solve input/mock values, sinh driver, instrument clone, compile/run, rồi đối chiếu trace.
4. Clone dành cho concrete execution đổi package sang namespace cô lập `data.clonedProject...` và chép/instrument source (`CloneProject.java:145-169`, `:266-280`).

Hợp đồng đáng giữ: danh tính method phải ổn định theo project-relative path + owner type + full signature; không nên tiếp tục phụ thuộc ID tăng dần hoặc chuỗi path tuyệt đối.

## Đặc tả build CFG

**Ý định:** biến method body thành đồ thị có cạnh điều khiển minh bạch để enumeration và coverage không phải hiểu lại Java AST.

```text
build(method):
  create ENTRY and EXIT
  lower each statement in lexical order
  sequence: previous.normal -> next.entry
  if/conditional: condition.true -> then; condition.false -> else/join
  while/for/do/enhanced-for: condition.true -> body -> update/back-edge;
                              condition.false -> loop-exit
  break -> nearest break target
  continue -> nearest continue/update target
  return/throw -> terminal edge (return to EXIT; throw to exceptional exit)
  preserve SourceRef and semantic identity for every source-derived expression
```

Hiện tại stack `endNodeStack`, `conditionNodeStack` và `endCfgNode` thể hiện đúng ý định định tuyến `break`/`continue`/`return` (`ASTHelper.java:45-48`, `:165-225`). `CfgNode` giữ AST, predecessor/successor, line và def/use (`CfgNode.java:11-28`, `:39-100`).

Các lowering cần giữ về mặt semantics, nhưng không giữ cách copy AST:

- ternary trong return/gán/khai báo được hạ thành if/else (`ASTHelper.java:232-316`);
- `&&`/`||` trong vị trí trả về hoặc gán được hạ để biểu diễn short-circuit (`:336-380`);
- enhanced-for được hạ thành index, điều kiện `length`/`size`, element bind, update (`:1119-1249`);
- line/source span phải luôn trỏ về construct gốc, kể cả node tổng hợp.

## Symbolic state

### Giá trị và sort

Quy ước hiện có cần được chuẩn hóa thành bảng type semantics duy nhất:

- `boolean` → `BoolSort`.
- `byte/short/int/long` → hiện có cả `IntSort` và `BitVec`; kiến trúc mới phải chọn theo Java semantics. Khuyến nghị BitVec 8/16/32/64 cho overflow Java, với phép nâng kiểu tường minh.
- `char` → `CharSort`; input hiện bị chặn `[48,126]`, trong khi String cho phép tới `0xFFFF` (`SymbolicExecutionRewrite.java:178-201`). Giữ đây như configurable input heuristic, không coi là Java semantics.
- `float` → IEEE-754 `(8,24)`, `double` → `(11,53)` (`ReflectionStubHelper.java:151-157`).
- `String` → sequence of char; length, nth, extract và recursive predicate giới hạn ký tự (`SymbolicExecutionRewrite.java:94-131`).
- Java array → Z3 array `Int -> elementSort` cộng một length riêng; multi-dimensional array áp dụng đệ quy (`ReflectionStubHelper.java:125-130`).
- object chưa mô hình hóa → uninterpreted sort thay vì âm thầm ép thành số (`ReflectionStubHelper.java:164-167`).
- `null` → reference value riêng; sentinel số hiện tại chỉ là workaround và không nên trở thành đặc tả.

### Expression semantics đáng giữ

```text
literal        := Z3 literal đúng sort
name           := lookup(binding-id, state)
assignment     := eval(rhs, state), update location(lhs)
infix/prefix   := Java operator + promotion/overflow/short-circuit rules
array[i]       := Select(array-version, i), require 0 <= i < length
array[i] = v   := new array-version = Store(old, i, v)
list.get(i)    := Select(collection backing array, i)
list.size()    := collection length
branch taken   := add condition; false edge adds Not(condition)
```

Code hiện đã giữ một số quy tắc tốt: false branch bị phủ định (`SymbolicExecutionRewrite.java:547-594`), array index có lower/upper bound (`:678-691`), array length không âm (`:708-722`), List state dùng `Select` (`MethodInvocationNode.java:203-224`).

`MemoryModel` hiện là map mutable theo tên (`MemoryModel.java:20-87`). Tri thức cần giữ là “mỗi statement đọc state trước và tạo state sau”; lookup theo tên không phải tri thức miền và phải thay bằng binding identity + scope.

## Mock inference và test-driver generation

### Suy luận call boundary

Một invocation ngoài miền symbolic được thay bằng symbolic return `mock_<owner>_<method>_<ordinal>`. Metadata tối thiểu:

```text
MockCall {
  stableCallSiteId, ownerType, methodSignature, invocationKind,
  argumentTypes, returnType, symbolicReturn, occurrenceIndex
}
```

Return type nên lấy theo thứ tự: `IMethodBinding`; semantic index của project/dependency; expected type từ context; cuối cùng mới là unsupported diagnostic. Các context fallback hiện có và đáng giữ như recovery là declaration initializer, assignment LHS, enclosing return type, cast type, và outer-call parameter (`ReflectionStubHelper.java:170-252`).

### Sinh Mockito driver

- Một `MockedStatic` cho mỗi owner class, đóng bằng try-with-resources (`TestDriverGenerator.java:126-175`, `:228-232`).
- Matcher phải dựa trên declared parameter type, không dựa trên textual argument (`:161-172`).
- Phân biệt static/instance và void/non-void khi gọi target (`:113-124`, `:178-220`).
- Java literal serialization phải hỗ trợ null, primitive, String escaping, char escaping, primitive/object arrays và collections (`:264-279`, `:380-410`).
- Exception của target là một concrete outcome, không làm hỏng toàn pipeline (`:222-226`).

### Rewrite package

Clone phải tạo namespace cô lập có thể dự đoán từ source-root-relative package. Quy tắc hiện tại prefix `data.clonedProject` (`CloneProject.java:266-274`, `:767-782`) là hợp lý về ý định. Khi rewrite phải đồng thời cập nhật package declarations, imports, qualified names, reflection targets và mock owner names qua một `RelocationMap`; regex replace package (`:160-166`) không phải logic cần giữ.

## Heuristic/edge cases không nên mất

- phân biệt primitive, array, parameterized collection và simple object khi khai báo symbolic variable (`SymbolicExecutionRewrite.java:203-218`, `:595-649`);
- suy kích thước container từ symbolic index, nhưng phải ghi nguồn suy luận và giới hạn cấu hình;
- char/String literal escaping thành Java source hợp lệ (`TestDriverGenerator.java:380-410`);
- Java floating special values (`NaN`, `±Infinity`) khi sinh literal (`:372-377`);
- mock occurrence phải ổn định theo call-site order, không theo thứ tự duyệt hash map;
- cùng input/config/solver seed phải cho cùng path order, symbol names, constraints, model selection, driver source và report.

## Tri thức được spike xác nhận và giới hạn

- Binding trên AST gốc của các lời gọi String/List mục tiêu là hợp lệ; binding mất tại copied subtree. Capture semantic snapshot trước copy đủ để đi qua các method mục tiêu trong corpus.
- `List.size` phải là library semantics typed, không chỉ là tên method được mock visitor bỏ qua. Spike mới mở nhánh tên `get/size`; owner/signature guard và receiver identity chưa được xác nhận đúng.
- Path condition có identity logic `true`; nullable accumulator không an toàn khi symbolic-index bounds là constraint đầu tiên.
- Solver value, Java runtime value, Java source literal và report text là bốn representation khác nhau. `list-get-size` chứng minh không thể dùng một chuỗi trung gian rồi parse ngược.
- “Outer pipeline trả kết quả” chưa đủ là success. Cần tách process completed, path solved, value materialized, driver compiled/executed và semantic oracle passed.
- Snapshot spike là bằng chứng cho semantic provenance, không phải lý do giữ copy/mutate JDT AST dài hạn.

Các điểm chưa có oracle đủ mạnh: Java overflow, heap/alias/shadowing, completeness của loop/path, null/empty collection, concurrency isolation và deterministic model selection. Chúng cần được chốt trong `REVIEW_QUESTIONS.md`.
