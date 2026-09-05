# JCAT — báo cáo nguyên nhân gốc đã xác minh

Quy ước: RC-1–RC-10 và số dòng trong phần điều tra mô tả baseline trước spike, không phải toàn bộ trạng thái code hiện tại. RC-11 và phần trạng thái cuối phản ánh spike. Quyết định triển khai chờ duyệt nằm ở [FINAL_APPROVAL.md](FINAL_APPROVAL.md).

## Kết luận giả thuyết AST binding

**Kết luận: đúng một phần.** CFG không copy mọi AST node: node thông thường được gắn trực tiếp bằng `setAst(node)` (`ASTHelper.java:130-160`). Tuy nhiên quá trình lowering có 15 lời gọi `ASTNode.copySubtree` trong `ASTHelper.java` (`:281`, `:339`, `:362`, `:406-407`, `:420`, `:434`, `:464`, `:1135`, `:1140`, `:1212`, `:1217`, `:1229`, `:1233`, `:1240`) và nhiều node mới tạo bằng `ast.new*`. Không nơi nào resolve binding lại hoặc gắn binding snapshot cho các node này.

JDT binding không được tái tạo chỉ vì node copy nằm trong cùng `AST`; binding được tạo trong lần `ASTParser.createAST` trên cây parse. Các node synthetic/copy vì vậy không có semantic identity đáng tin cậy. Bằng chứng downstream: `MethodInvocationNode` thử `resolveMethodBinding()` rồi rơi về textual receiver nếu null (`MethodInvocationNode.java:68-89`); `ReflectionStubHelper` tồn tại năm nhánh suy luận expected type và fallback `Type.toString()` khi binding null (`ReflectionStubHelper.java:170-252`). Đây là các case vá trực tiếp cho binding thiếu.

Không thể quy mọi case đặc biệt về copy: parser/classpath không đầy đủ, type dispatch bằng chuỗi, mutable global state và memory-by-name đều tồn tại cả trên node gốc.

## RC-1 — Lowering làm mất semantic identity

**Bằng chứng.** Ternary/logical lowering copy declaration, condition, operands và branch expressions (`ASTHelper.java:232-316`, `:336-464`). Enhanced-for copy iterable/type/modifier/dimension và tạo invocation `size/get` mới (`:1119-1249`). `syntheticToOriginalMap` có ghi cho một số node bao ngoài của ternary (`ASTHelper.java:417`, `:442-448`, `:471-476`) và được đọc khi khôi phục AST để instrument (`ConcolicTestingWithStub4Libs.java:342`), nhưng không snapshot binding, không map các descendant đã copy và không bao phủ các synthetic node enhanced-for.

**Ảnh hưởng.** `core-engine/cfg`, symbolic dispatch, mock inference, test generation; gián tiếp service `unit-testing`. Upload indexing không trực tiếp bị ảnh hưởng.

**Triệu chứng do nó gây ra.** Receiver class fallback bằng text; return type inference theo parent case; sai/mất overload, generic type, field-vs-local identity và owner type trên expression hạ chuẩn.

**Mức nguyên nhân gốc.** Có — đối với các fallback semantic quanh node lowered. Không phải nguyên nhân của mọi binding null.

## RC-2 — Parser không có project semantic environment thống nhất

**Bằng chứng.** `ASTHelper` và `CfgNode` parse JLS8 với `setEnvironment(null, null, null, true)` và unit name giả (`ASTHelper.java:25-37`; `CfgNode.java:133-145`). `ProjectParserRewrite` tự ghép runtime/system classpath, sourcepath rỗng và unit name `Test.java` cho mọi file (`ProjectParserRewrite.java:73-92`, `:188-211`). `ReflectionStubHelper` lại parse JLS14 mà không bật binding (`ReflectionStubHelper.java:42-65`). Clone formatter dùng Java 17 (`CloneProject.java:182-203`).

**Ảnh hưởng.** Upload parse/index và toàn bộ CFG/symbolic/mock flow có thể nhìn các language level và dependency universe khác nhau.

**Triệu chứng.** Binding null ngay cả trên node gốc; annotation processor/generated sources, overload và project-local type không resolve; fallback reflection/textual matching được kích hoạt.

**Mức nguyên nhân gốc.** Có, độc lập với copy AST và có phạm vi rộng hơn.

## RC-3 — Semantic dispatch dựa trên chuỗi cú pháp

**Bằng chứng.** Invocation lấy receiver bằng `getExpression().toString()` và so với literal class names (`MethodInvocationNode.java:68-89`). Import được tìm bằng `contains` rồi reflection chọn exact runtime classes (`:107-132`). `ASTHelper.getFullyQualifiedTypeName` tự dò imports/java.lang/package bằng chuỗi (`ASTHelper.java:53-127`).

**Ảnh hưởng.** CFG symbolic expression, library modeling và mock selection.

**Triệu chứng.** Biến tên `String`, alias/import wildcard, inherited/static methods, overload, generic erasure và nested class có thể bị phân loại sai.

**Mức nguyên nhân gốc.** Có; vừa là fallback của RC-1/2 vừa tự tạo lỗi semantic.

**Bổ sung từ crash deep dive.** Probe với đúng `ProjectParserRewrite` xác nhận AST gốc của corpus resolve được `String.length/charAt/substring/equals` và `List.size/get`. Ba crash `string-basic`, `string-substring`, `list-get-size` xảy ra sau khi logical-return/ternary lowering copy condition (`ASTHelper.java:339`, `:420`): binding trên invocation copy null, receiver rơi về tên biến `s`/`values`, rồi dispatcher không khớp các class literal (`MethodInvocationNode.java:68-104`). Ngoài ra mock visitor nhận diện `size` là List method để bỏ qua mocking (`SymbolicExecutionRewrite.java:329-339`), nhưng semantic dispatcher chỉ implement special case `get` (`MethodInvocationNode.java:92-99`). Thông báo `namelength`/`namesize` là do dòng throw ghép chuỗi thiếu dấu cách (`:104`), chỉ che readability của lỗi chứ không gây dispatch failure.

## RC-4 — Symbolic state không biểu diễn scope, heap hay version

**Bằng chứng.** `MemoryModel` là `HashMap<Variable,AstNode>` nhưng mọi lookup/update duyệt map và so tên (`MemoryModel.java:20-87`). Comment còn ghi “ONLY FOR PRIMITIVE TYPES”, dù class đã nhận array/parameterized/simple types (`:20`, `:35-49`). Array/List state nằm ở static `ThreadLocal` map tách khỏi memory (`SymbolicExecutionRewrite.java:68-75`).

**Ảnh hưởng.** Mọi symbolic execution có shadowing, field/local trùng tên, alias, object mutation, arrays/collections.

**Triệu chứng.** Update nhầm location; không mô hình hóa alias; state chia cắt; khó fork path hoặc rollback; kết quả phụ thuộc mutation order.

**Mức nguyên nhân gốc.** Có, độc lập với binding copy.

## RC-5 — Trạng thái run-global làm mất isolation và determinism

**Bằng chứng.** CFG dùng static mutable stacks/counters/map (`ASTHelper.java:45-51`). Symbolic engine có static `currentCfgNode`, type maps, mock list, constraints, final formula, context và counter (`SymbolicExecutionRewrite.java:55-78`); chỉ một phần được clear tại đầu `execute()` (`:134-170`). Method stub ordinal là static counter (`MethodInvocationNode.java:23-25`, `:258-260`). Upload test ID là static increment và timestamp được ghi vào artifact (`UploadServiceImpl.java:88`, `:208-219`).

**Ảnh hưởng.** Hai service khi xử lý request đồng thời; toàn bộ concolic runs.

**Triệu chứng.** Rò state giữa request/path, race, symbol/mock numbering khác nhau, output không reproducible.

**Mức nguyên nhân gốc.** Có; trực tiếp vi phạm deterministic requirement.

## RC-6 — CFG trộn source AST với normalized executable AST

**Bằng chứng.** `CfgNode` chỉ có một trường `ASTNode ast` và source offsets (`CfgNode.java:11-45`). Lowering thay statement gốc bằng block/if synthetic trước khi tạo CFG (`ASTHelper.java:182-192`), trong khi node synthetic thường có start position `-1`; enhanced-for bind/update cũng gán AST synthetic rồi tính line (`ASTHelper.java:1244-1267`).

**Ảnh hưởng.** CFG, coverage mapping, trace reconciliation và diagnostics.

**Triệu chứng.** Line/span sai hoặc mất; không thể đồng thời hỏi “code gốc là gì?” và “IR đã normalize là gì?”.

**Mức nguyên nhân gốc.** Có; dẫn tới map trace bằng chuỗi/regex.

## RC-7 — Mock model và driver dựa trên mutable AST/text rewrite

**Bằng chứng.** Method invocation bị thay tại parent AST bằng `SimpleName` và thêm synthetic parameter vào method (`MethodInvocationNode.java:161-183`, `:242-255`). Driver lấy global `currentMockInfos`, nhóm bằng class-name string, rồi regex-rewrite trace để giả lập call gốc (`TestDriverGenerator.java:126-175`, `:240-258`). Return type array bị ném “Haven't handled array type” trong implementation cũ (`MethodInvocationNode.java:173-181`).

**Ảnh hưởng.** Symbolic mocking, source generation và concrete trace.

**Triệu chứng.** AST target bị biến đổi giữa paths; overload/call-site không ổn định; regex có thể rewrite nhầm; object/array returns không đầy đủ.

**Mức nguyên nhân gốc.** Có, phần lớn độc lập với RC-1 nhưng bị RC-1/2 làm nặng hơn.

## RC-8 — Package relocation không phải một phép biến đổi semantic đầy đủ

**Bằng chứng.** File liên quan được rewrite package bằng regex (`CloneProject.java:155-169`); file chính tự prefix package nhưng imports được giữ nguyên (`:266-280`). `buildPackage` suy package từ segment đầu tiên tên `clonedProject` (`:767-782`).

**Ảnh hưởng.** Clone/compile/test driver, nhất là project multi-module hoặc cross-package.

**Triệu chứng.** Import/qualified reference không đồng bộ, path có segment trùng tên, default package và nested source roots dễ lỗi compile.

**Mức nguyên nhân gốc.** Có, đối với lỗi concrete-driver compilation; không liên quan binding-copy.

## RC-9 — Hai service phụ thuộc hợp đồng file/path không được version hóa

**Bằng chứng.** Unit-testing hard-code `project/anonymous/tmp-prj/.../tmp-prjt.json` (`UTestServiceImpl.java:38-47`) trong khi upload ghi theo path nhận từ request và tên `tmp-prjt` (`UploadServiceImpl.java:150-153`). Regression còn dùng tên `tmp-prj.json` khác (`UTestServiceImpl.java:84-93`).

**Ảnh hưởng.** Cả `upload-project` và `unit-testing`.

**Triệu chứng.** Environment/user khác anonymous, đổi cwd hoặc naming drift làm service không tìm thấy artifact.

**Mức nguyên nhân gốc.** Có, ở ranh giới service; độc lập với engine.

## RC-10 — Constraint accumulator không có identity/lifecycle an toàn

**Bằng chứng.** Symbolic execution thu symbolic array indexes trong lúc duyệt CFG (`SymbolicExecutionRewrite.java:323-327`, `:1605-1624`). Sau vòng duyệt, code thêm bound bằng `ctx.mkAnd(finalZ3Expression, bound)` mà không kiểm tra accumulator null (`:675-691`), trong khi các block thêm constraint kế tiếp đều có null guard (`:697-724`). Corpus `loop-enhanced-for` dùng `int[]`; lowering tạo `values.length` và `values[index_value]`, không tạo method call (`ASTHelper.java:1127-1143`, `:1209-1221`). Log stack ném NPE trong Z3 `Context.checkContextMatch` tại chính dòng 684, sau đó array parser ném lỗi thứ cấp vì solve output rỗng.

**Ảnh hưởng.** Symbolic execution của array/enhanced-for và bất kỳ path nào có symbolic index nhưng chưa tạo path condition trước pha bound aggregation.

**Triệu chứng.** NPE phụ thuộc shape/order của path; solve bị bỏ qua nhưng pipeline vẫn parse dữ liệu rỗng, tạo thêm `Invalid array format` và partial result.

**Mức nguyên nhân gốc.** Có, độc lập với RC-2/RC-3. RC-1 tạo synthetic array access cho enhanced-for nhưng method-binding dispatch không nằm trên stack crash quan sát được.

## Phân loại “case chắp vá”

- **Trực tiếp do binding mất/thiếu:** năm context cases trong `ReflectionStubHelper.java:170-252`; textual receiver fallback trong `MethodInvocationNode.java:68-89`.
- **Một phần do binding, một phần do model thiếu:** import/reflection return-type lookup (`MethodInvocationNode.java:107-132`), mock owner/type inference.
- **Độc lập:** String/Math/array operator models, Java literal escaping, package relocation, mutable global state, name-based memory, trace regex và file contract.

## RC-11 — Không có codec typed thống nhất từ solver model sang giá trị Java

**Bằng chứng từ spike.** Sau khi binding snapshot và `List.size` dispatch loại bỏ lỗi `namesize`, case `list-get-size` đã tạo được constraint `java.util.List<java.lang.Integer>.size == 0`. Tuy nhiên model được format thành chuỗi array-like `new int{0}`, trong khi nhánh materialize `List` gọi `Integer.parseInt("new int{0}")`. `NumberFormatException` bị bắt và giá trị test được thay bằng `null` (`SymbolicExecutionRewrite.java:1275-1294`; chi tiết tại `SPIKE_REPORT.md`). Vì vậy process-level success không đồng nghĩa với test data hợp lệ.

**Ảnh hưởng.** Arrays, parameterized collections, object/null values, driver literal generation, result serialization và mọi consumer cần phân biệt solver value với Java source text.

**Triệu chứng.** Cùng một giá trị đi qua nhiều định dạng chuỗi không có schema; parser phụ thuộc loại tham số nhưng formatter phụ thuộc sort nội bộ; lỗi bị hạ thành `null`; raw primitive array còn rò identity `[I@...` trong báo cáo.

**Mức nguyên nhân gốc.** Có, độc lập với RC-1/RC-3. Cần một `ModelValue` typed và các encoder riêng cho Java runtime value, Java source literal và canonical report JSON; không parse ngược source text để tái tạo domain value.

## Trạng thái xác minh sau spike

- **Được xác nhận trực tiếp:** RC-1 + RC-3 là chuỗi nguyên nhân của ba crash String/List; snapshot trước copy loại bỏ cả ba lỗi `no method name...`. RC-10 là nguyên nhân trực tiếp của NPE enhanced-for; identity `true` loại bỏ NPE và lỗi parse-array thứ cấp của case đó.
- **Được phát hiện rõ hơn:** RC-11 chặn `list-get-size` đạt semantic success dù outer pipeline đã hoàn tất.
- **Vẫn còn bằng chứng lỗi, chưa được spike sửa:** RC-5 determinism; bốn crash còn lại là logical assignment (RC-6), hai mock cases (RC-7) và relocation (RC-8).
- **Chưa được chứng minh đúng/sai bằng corpus hiện tại:** heap/alias semantics của RC-4, Java 32-bit overflow, path completeness, request concurrency/isolation và hợp đồng chạy end-to-end giữa hai service.
- **Giới hạn kết luận:** snapshot gắn vào copied JDT node là migration bridge khả thi, không xác nhận mutable/copy-AST là kiến trúc đích. Chi tiết nằm trong `SPIKE_REPORT.md` và `spike-results/`.
- **Giới hạn dispatch sau rà soát code:** nhánh `get/size` vẫn chỉ kiểm tra tên method, chưa guard owner/signature; biến List còn được biểu diễn bằng class-name text trong đường này. Cần tests hai List độc lập và non-List `size/get`; không nâng spike thành bằng chứng typed dispatch hoàn chỉnh.
