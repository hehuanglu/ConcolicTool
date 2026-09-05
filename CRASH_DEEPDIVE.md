# JCAT — deep dive các crash dispatch/collection

Phần điều tra và số dòng dưới đây thuộc baseline trước spike. Xem phần follow-up cuối và [FINAL_APPROVAL.md](FINAL_APPROVAL.md) cho trạng thái/phạm vi chờ duyệt hiện tại.

## Kết luận ngắn

Bốn case không có chung một crash. Ba case `string-basic`, `string-substring`, `list-get-size` cùng đi qua `MethodInvocationNode.executeMethodInvocation()` và cùng mất binding vì expression đã bị `copySubtree` trong lowering; sau đó textual dispatch không nhận receiver theo tên biến. `loop-enhanced-for` trong corpus dùng `int[]`, không sinh `size()`/`get()` và không đi qua method dispatch: nó crash độc lập khi `ctx.mkAnd` nhận accumulator constraint null.

Probe dùng chính `ProjectParserRewrite.parseFileToCompilationUnit()` xác nhận binding trên AST gốc đều tồn tại:

- `s.length()` → `Ljava/lang/String;.length()I`, receiver `java.lang.String`;
- `s.charAt(0)` → `Ljava/lang/String;.charAt(I)C`;
- `s.substring(1,3)` và `.equals(...)` → binding `java.lang.String` hợp lệ;
- `values.size()` → `Ljava/util/List;.size()I`;
- `values.get(0)` → `Ljava/util/List;.get(I)TE;`;
- enhanced-for `values` → iterable `int[]`, element `int`.

Probe thứ hai áp dụng đúng `ASTNode.copySubtree` lên các condition tương ứng xác nhận tất cả invocation copy đều trả binding null: `s.length`, `s.charAt`, `s.substring`, `equals` và `values.size`. Như vậy bước “binding gốc hợp lệ → binding bản copy null” đã được kiểm chứng trực tiếp, không chỉ suy ra từ stack trace.

Parser báo lỗi tên compilation unit vì legacy hard-code unit name `Test.java`, nhưng vẫn resolve được toàn bộ binding chuẩn kể trên. Vì vậy RC-2 là rủi ro kiến trúc có thật, nhưng **không phải nguyên nhân trực tiếp** của ba thông báo `no method name...` trong corpus này.

## Nguồn chính xác của thông báo

`MethodInvocationNode.executeMethodInvocation()` lấy tên method ở dòng 66, lấy receiver ban đầu bằng `methodInvocation.getExpression().toString()` ở dòng 69, rồi thử `resolveMethodBinding()` ở dòng 71. Chỉ khi binding khác null, receiver mới được thay bằng declaring class qualified name ở dòng 72–77. Dispatcher sau đó chỉ nhận một số class-name literal ở dòng 80–89 và riêng method `get` ở dòng 92–99. Mọi trường hợp khác rơi tới:

```java
throw new RuntimeException("Method invocation has no method name" + methodInvocation.getName());
```

tại `MethodInvocationNode.java:104`. Chuỗi thiếu dấu cách nên `length` thành `namelength` và `size` thành `namesize`. Đây là lỗi chất lượng diagnostic, không phải lý do binding null.

## `string-basic`

### Chuỗi nhân quả

1. Input trả về logical expression `s.length() > 2 && s.charAt(0) == 'A'` (`corpus/string/string-basic/input.java:3-4`).
2. `convertTernaryToIf` nhận `ReturnStatement` chứa `CONDITIONAL_AND` và gọi `generateIfElseStatementForReturn` (`ASTHelper.java:235-247`).
3. Hàm này copy toàn bộ condition bằng `ASTNode.copySubtree` (`ASTHelper.java:336-340`). Method invocation trong condition CFG vì vậy không còn binding, dù probe chứng minh node gốc resolve được.
4. Symbolic execution dispatch expression qua `ExpressionNode.executeExpression` (`ExpressionNode.java:19-42`) và `InfixExpressionNode.executeInfixExpression` (`InfixExpressionNode.java:317-321`).
5. Với `s.length()`, `resolveMethodBinding()` tại `MethodInvocationNode.java:71` trả null. `className` giữ textual receiver `"s"` từ dòng 69, không khớp `String`/`java.lang.String` ở dòng 80.
6. Method `length` cũng không phải special case `get` ở dòng 92, nên dòng 104 throw. Stack trace xác nhận chính xác `MethodInvocationNode.java:104` (`run-log.txt:31-40`) và lặp lại trên các path sau (`:56-148`).

### Phân loại

Nguyên nhân trực tiếp là **RC-1 + RC-3**: lowering làm mất binding; dispatcher dùng qualified class string chỉ khi binding còn sống và không có typed fallback từ parameter/memory. RC-2 không gây null trên node gốc của case này.

## `string-substring`

### Chuỗi nhân quả

1. Input trả về `s.length() >= 3 && s.substring(1,3).equals("bc")` (`corpus/string/string-substring/input.java:3-4`).
2. Cùng đường lowering logical return tại `ASTHelper.java:235-247`, condition bị copy tại `:339`.
3. Probe xác nhận cả bốn method bindings trên AST gốc (`length`, `substring`, `equals`) đều resolve về `java.lang.String`.
4. Evaluation đi trái trước (`InfixExpressionNode.java:317-321`), nên invocation đầu tiên được dispatch là `s.length()`.
5. Binding trên bản copy null; receiver text là `s`; class dispatch `MethodInvocationNode.java:80-89` không nhận diện; dòng 104 throw trước khi `substring/equals` được xử lý.
6. Log xác nhận node condition và throw ở `MethodInvocationNode.java:104` ngay từ path đầu (`run-log.txt:31-40`) rồi lặp trên các path (`:56-148`).

### Phân loại

Cùng điểm phát sinh như `string-basic`: **RC-1 + RC-3**. Không có bằng chứng rằng `substring` hoặc `equals` tự gây crash trong case này vì evaluation chưa tới chúng.

## `list-get-size`

### Chuỗi nhân quả

1. Input là ternary `values.size() == 0 ? -1 : values.get(0)` (`corpus/array-collection/list-get-size/input.java:4-5`).
2. `convertTernaryToIf` nhận `ConditionalExpression` và gọi `transformTernaryRecursive` (`ASTHelper.java:235-243`).
3. Condition `values.size() == 0` bị copy tại `ASTHelper.java:420`; branch `values.get(0)` cũng bị copy tại `:434`/`:464`.
4. Probe xác nhận trên cây gốc `size()` và `get(0)` đều có `java.util.List` binding hợp lệ.
5. Trên copied condition, `resolveMethodBinding()` tại `MethodInvocationNode.java:71` trả null; receiver text còn `values`.
6. Visitor trước symbolic execution có danh sách method `get,size,set,add,equals` nhưng chỉ dùng nó để **bỏ qua mock** (`SymbolicExecutionRewrite.java:329-339`); nó không thực thi semantics cho `size`.
7. Actual dispatcher chỉ special-case `get` (`MethodInvocationNode.java:92-99`), không có `size`. Vì vậy `size` rơi tới dòng 104 và tạo `namesize`.
8. Log xác nhận stack `MethodInvocationNode.java:104` trên condition (`run-log.txt:29-44`). Engine bắt exception và vẫn trả hai partial concrete inputs ở dòng 47; đây không biến path symbolic thành thành công.

### Phân loại

Nguyên nhân là **RC-1 + RC-3**, nhưng có thêm asymmetry đã xác minh: mock visitor coi `size` là List method, còn semantic dispatcher không implement `size`. Kể cả binding được giữ, dispatcher hiện cũng chỉ có branch `get`; một model List `size` typed vẫn bắt buộc.

## `loop-enhanced-for`

### Chuỗi nhân quả thật

1. Input dùng `for (int value : values)` với `values` là `int[]` (`corpus/loop/loop-enhanced-for/input.java:4-6`).
2. Binding được resolve **trước lowering**: `iterable.resolveTypeBinding()` và parameter binding ở `ASTHelper.java:1121-1125`. Probe xác nhận `int[]`/`int`.
3. Vì kind là `ARRAY`, lowering tạo `index_value < values.length` bằng `FieldAccess`, không tạo `size()` (`ASTHelper.java:1127-1143`), và element bind dùng `values[index_value]`, không `get()` (`:1209-1221`).
4. Log xác nhận CFG thực tế: `index_value < values.length` và `values[index_value]` (`run-log.txt:31-34`); không có `Method invocation has no method name...`.
5. Symbolic-index collector ghi expression cho `index_value` (`SymbolicExecutionRewrite.java:1605-1624`). Sau khi duyệt path, code tạo bound rồi gọi vô điều kiện `ctx.mkAnd(finalZ3Expression, bound)` (`:675-684`).
6. Trong path này accumulator chưa có constraint hợp lệ; code chỉ có null guard ở các khối chạy **sau** đó (`:697-724`), không tại `:684`. Z3 `Context.checkContextMatch` nhận operand null và ném NPE; stack xác nhận `SymbolicExecutionRewrite.java:684` (`run-log.txt:35-44`) và lặp nhiều lần (`:64-173`).
7. Sau khi exception bị bắt, pipeline vẫn gọi `getEvaluatedTestData`; chuỗi input rỗng bị parse như array và ném `Invalid array format` tại `SymbolicExecutionRewrite.java:1248` (`run-log.txt:46-51`). Đây là lỗi thứ cấp sau crash constraint.

### Phân loại

Case này liên quan RC-1 ở chỗ CFG enhanced-for là synthetic, nhưng **crash quan sát được không phải mất method binding**. Nó là lỗi accumulator/lifecycle constraint độc lập, được bổ sung thành RC-10. Một enhanced-for trên `List` có thể gặp RC-1/RC-3 ở synthetic `size/get`, nhưng corpus case hiện tại không chứng minh điều đó.

## Bốn case có một điểm sửa duy nhất không?

Không.

- `string-basic`, `string-substring`, `list-get-size` chia sẻ một seam: copied invocation → binding null → textual class dispatch thất bại tại `MethodInvocationNode.java:104`.
- Tuy nhiên một thay đổi duy nhất chỉ làm dispatcher “không throw” chưa đủ đảm bảo đúng: cần bảo toàn semantic identity qua lowering (RC-1) **và** typed dispatch/library model đầy đủ (RC-3). `List.size` còn thiếu hẳn semantic branch.
- `loop-enhanced-for` cần xử lý lifecycle/accumulation constraint (RC-10) và array serialization follow-on; sửa method dispatcher không chạm tới stack này.

## RC-2 một mình có đủ không?

**Không.** Với đúng parser legacy, AST gốc đã resolve được JDK/List bindings. Thống nhất `ProjectEnvironment + SemanticIndex` vẫn cần thiết cho toàn hệ thống, nhưng nếu chỉ sửa classpath/parser rồi tiếp tục copy JDT subtree, bindings trên node CFG vẫn null. Và kể cả binding được phục hồi, List `size` vẫn cần semantics typed thay vì danh sách string rời rạc.

Thứ tự migration nên là:

1. `ProjectEnvironment + SemanticIndex` tạo semantic snapshot ổn định trên node gốc;
2. CFG IR mang snapshot qua lowering, không gọi binding trên copied AST;
3. typed library dispatch cho String/List signatures;
4. constraint accumulator có identity `true` hoặc null-safe append, tách khỏi dispatch.

## Đối chiếu `array-index`

`array-index` không có `MethodInvocation`; input chỉ dùng `ArrayAccess`. `ExpressionNode` dispatch array tại `ExpressionNode.java:28-29`, sau đó `ArrayAccessNode` lấy array bằng chuỗi và tạo `mkSelect` (`ArrayAccessNode.java:39-47`, `:49-117`). Do đó nó không nằm trên đường `MethodInvocationNode` của ba crash trên.

Chuỗi `[I@15f8701f` đến từ format kết quả:

1. `TestData` lưu raw `int[]` trong `ParameterData` (`TestData.java:18-26`).
2. `ParameterData.toString()` append trực tiếp `value` (`ParameterData.java:29-36`), gọi `int[].toString()` mặc định.
3. `TestData.toString()` và `TestResult.toString()` lồng danh sách đó (`TestData.java:110-122`; `TestResult.java:77-84`).

Đây là lỗi canonical serialization/reporting, không phải collection method dispatch. Nó làm output text không deterministic nhưng không chứng minh constraint/array semantics đúng hay sai.

## Ma trận nguyên nhân

| Case | Binding trên AST gốc | Binding tại invocation thực thi | Điểm throw đầu tiên | Root cause trực tiếp |
|---|---|---|---|---|
| `string-basic` | hợp lệ | null sau logical-return copy | `MethodInvocationNode.java:104` | RC-1 + RC-3 |
| `string-substring` | hợp lệ | null sau logical-return copy | `MethodInvocationNode.java:104` | RC-1 + RC-3 |
| `list-get-size` | hợp lệ | null sau ternary-condition copy | `MethodInvocationNode.java:104` | RC-1 + RC-3 + thiếu List `size` semantics |
| `loop-enhanced-for` | `int[]`/`int` hợp lệ | không có method invocation | `SymbolicExecutionRewrite.java:684` | RC-10; parse-array error thứ cấp |
| `array-index` | không cần method binding | không có method invocation | không crash | raw array `toString()` reporting |

## Follow-up sau spike

Spike xác nhận chuỗi nhân quả: snapshot trước copy loại bỏ ba lỗi dispatch, và identity `true` loại bỏ NPE enhanced-for. Nó đồng thời làm lộ boundary mới: `list-get-size` solve được rồi thất bại khi materialize chuỗi `new int{0}` thành `List<Integer>`; vấn đề này được ghi thành RC-11 trong `ROOT_CAUSE_REPORT.md`.

Trạng thái hiện tại: hai String cases clean success; enhanced-for không còn hai exception đã quan sát nhưng vẫn có reporting/diagnostic debt; List chỉ là outer-pipeline success, chưa phải semantic success. Ma trận và raw paths nằm trong `SPIKE_REPORT.md` và `spike-results/`.
