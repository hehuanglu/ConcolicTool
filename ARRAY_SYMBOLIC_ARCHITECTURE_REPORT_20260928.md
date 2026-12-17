# Báo cáo thiết kế Array symbolic cho JCAT

**Ngày khảo sát:** 28/09/2026. **Trạng thái:** cơ sở cho [kế hoạch Array M3](acceptance/M3_ARRAY_PLAN_20260928.md); chưa triển khai, chưa chạy probe/benchmark mới. Phần mảng nhiều chiều là **candidate mở rộng** so với M3 đã duyệt: D10/v1 chỉ gồm mảng primitive một chiều; không ghi nhận báo cáo này như approval đổi scope. [Approval/scope](FINAL_APPROVAL.md#L38), [workflow M3](acceptance/M3_WORKFLOW.md#L8), [kế hoạch hiện hành](IMPLEMENTATION_PLAN.md#L93).

## 1. Kết luận

Tool cũ có hai ý tưởng hữu ích: nội dung mảng được đọc/ghi bằng algebra `select`/`store` của Z3, và cấu trúc mảng có thể lồng nhau. Nhưng implementation trộn AST node, tên biến, trạng thái mảng mutable và Z3 native expression; phần symbolic và concrete có thể lệch. JCAT nên giữ **đại số `select`/`store` và cách dựng biểu thức theo cấu trúc**, nhưng chuyển identity sang binding/reference và heap typed, giữ Z3 ở adapter, materialize graph theo object ID. Với mảng nhiều chiều, **phần tử của mảng ngoài là `Null` hoặc tham chiếu tới một `ArrayObject` khác**, không phải một giá trị primitive hoặc bản sao mảng con. Cách đó diễn đạt được mảng răng cưa, alias giữa hai hàng, thay hàng, và độ dài riêng của từng hàng. [Legacy `mkSelect`](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayAccessNode.java#L49), [legacy `mkStore`](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/AssignmentNode.java#L125), [JLS §15.10.2](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.2), [JLS §15.10.4](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.4).

## 2. Tool cũ thực sự làm gì

### 2.1 Cấu trúc và cấp phát

- `ArrayNode` giữ `numberOfDimensions`, một `lengthOfDimensions`, `elements` và `rawArray`. Constructor/`set` cố đồng bộ hai vùng chứa. `get` ưu tiên `rawArray`; `assignElements` có thể tự nới `elements` bằng giá trị mặc định. Đây là **hai nguồn trạng thái** trong cùng object, nên khó bảo đảm `length`, đọc và ghi luôn nhất quán. [ArrayNode fields và constructors](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayNode.java#L18), [read/write](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayNode.java#L58), [auto-grow](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayNode.java#L142).
- `ArrayCreationWithNewKeyWord` đệ quy qua dimensions, tạo `ArrayNode` con rồi `copy()` vào mỗi phần tử của chiều ngoài. Điều này cho thấy tác giả đã nghĩ tới cây mảng. Nhưng `capacityOfDimension` khởi tạo bằng 0; dimension symbolic chỉ được lưu ở `lengthOfDimension`, nên vòng khởi tạo concrete không tạo phần tử cho kích thước symbolic. Ngoài ra, `new int[2][]` cần các hàng **null**, trong khi đường mặc định của `ArrayNode` cho kiểu array trả `new ArrayNode()`. Hai điểm này không thể lấy làm Java oracle. [Creation strategy](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayCreationWithNewKeyWord.java#L29), [array default](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayNode.java#L180), [JLS §15.10.2](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.2).
- `ArrayTypeVariable` giữ type/dimensions nhưng identity `equals` theo **tên biến** và capacity mặc định 10 cho mỗi chiều. Đó là metadata hữu ích để hiểu ý định bounded exploration, không phải chính sách bound hoặc identity phù hợp với JCAT. [ArrayTypeVariable](original-tool/core-engine/cfg/src/main/java/core/variable/ArrayTypeVariable.java#L8), [D15 bound 8](FINAL_APPROVAL.md#L58).

### 2.2 Đọc, ghi và solver

- Concrete access đệ quy `a[i][j]` bằng cách đọc `ArrayNode` con, nhưng chỉ nhận index đã thành literal và base là `Name`/`ArrayAccess`. Symbolic access khác: nó lấy `arrayAccess.getArray().toString()` làm key, tạo `ArraySort(Int, elementSort)` nếu chưa có, rồi `mkSelect`. Hai đường không cùng identity/state. [Concrete access](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/ArrayAccessNode.java#L16), [symbolic access](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayAccessNode.java#L39).
- Ghi concrete chỉ làm khi index literal; index symbolic in thông báo **bỏ qua gán RAM**. Ghi symbolic dùng `mkStore(oldArray,index,value)` rồi cập nhật map theo tên text. Exception trong đoạn này bị catch/in log, không thành verdict stage có kiểu. Đây là nguyên nhân có thể làm replay và symbolic path bất đồng; báo cáo **không khẳng định mọi case cũ đã xảy ra bất đồng** nếu chưa có run riêng. [Assignment](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/AssignmentNode.java#L100).
- `MemoryModel` lưu `Variable → AstNode`, tra bằng `getName()`. `z3ArrayStateMap` là `ThreadLocal<Map<String,Expr>>`; việc reset nằm tại đầu execution nhưng identity vẫn là string. Lấy ý tưởng versioned `store`, không copy cách lưu key/AST/native context. [MemoryModel](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/MemoryModel.java#L20), [state map/reset](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java#L71), [Z3 parameter array sort](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java#L803).

**Giới hạn evidence:** corpus `array-index` có saved outer success, nhưng manifest ghi output dạng `[I@...` và bounds cần review; artifact này không chứng nhận mọi array semantics hay mảng nhiều chiều. M0 oracle candidate cho `read(new int[]{7},0)`, index âm/vượt chiều dài và null có `reviewStatus=PENDING_USER_REVIEW` trong bundle được đọc; dùng nó làm điểm khảo sát, không ghi thành oracle đã duyệt. [Manifest](CORPUS_MANIFEST.md#L21), [candidate oracle](acceptance/bundles/m0-002-v2/legacy-array-index/oracle.json#L1), [receipt](acceptance/bundles/m0-002-v2/legacy-array-index/receipt.json#L12).

## 3. Nền tảng của JCAT hiện tại

`finaltool` đã có `ValueGraph` tách root reference, null và node theo ID; `ReferenceInputs` dùng pool theo object ID và alias giữa parameters. Đây là nền tốt cho mảng nhiều chiều. Tuy nhiên `ValueGraph.Node.array` hiện chỉ nhận primitive elements, `requireReferenceType` chỉ chấp nhận mảng primitive một chiều, constructor chỉ kiểm node ở root; `ValueGraphCodec` materialize một lượt các node và source emitter không nhận nested reference. `ReferenceInputs` hiện gán mỗi parameter một slot, mỗi slot có length và tối đa 8 scalar terms; `SymbolicReference.at` ghép `ite` trên từng phần tử. [ValueGraph](finaltool/src/main/java/jcat/domain/ValueGraph.java#L5), [ReferenceInputs](finaltool/src/main/java/jcat/domain/ReferenceInputs.java#L8), [SymbolicReference](finaltool/src/main/java/jcat/domain/SymbolicReference.java#L25), [codec](finaltool/src/main/java/jcat/codec/ValueGraphCodec.java#L13).

Frontend hiện hạ `ArrayAccess` thành `array-read` và `array.length` thành `array-length`, nhưng type gate chỉ cho primitive array **một chiều**. Execution của `array-read` lấy scalar bits từ node, nên chưa trả reference của hàng con. CFG có normal/throw edges tổng quát cho `array-read`, nhưng chưa đủ để chứng nhận từng exception edge và nested alias theo mảng nhiều chiều. [Lowerer](finaltool/src/main/java/jcat/frontend/PrimitiveLowerer.java#L168), [type gate](finaltool/src/main/java/jcat/frontend/PrimitiveLowerer.java#L238), [execution](finaltool/src/main/java/jcat/domain/PrimitiveExecution.java#L185), [CFG](finaltool/src/main/java/jcat/domain/ControlFlowGraph.java#L422).

## 4. Mô hình dữ liệu đề xuất

```text
LocalState:  BindingId -> PrimitiveValue | RefValue(ObjectId | Null)
HeapState:   ObjectId -> ArrayObject(
               runtimeArrayType, componentType, length: Int32Term,
               concreteElements: immutable vector<Value>,
               symbolicElements: ArrayContentTerm,
               allocationSite: SourceRef)

Value:       Primitive(bits, JavaType) | Ref(ObjectId, JavaType) | Null(JavaType)
ArrayContentTerm:
             InputArray(slotId) | DefaultArray(componentType)
             | Store(previous, indexTerm, valueTerm)
             | Ite(condition, thenArray, elseArray)
```

Đối với `int[]`, `valueTerm` là BV32/typed primitive. Đối với `int[][]`, `valueTerm` là `RefTerm(ObjectId | Null)` **trỏ đến `ArrayObject` kiểu `int[]`**. Không dùng Z3 `Array<Int,Array<Int,BV32>>` làm toàn bộ Java heap: cách đó thiếu object identity, null của từng hàng và độ dài riêng. Mỗi object có length và content riêng; cùng `ObjectId` nghĩa là alias, hai object có nội dung giống nhau vẫn khác reference. `a[0] = a[1]` thay reference ở outer array; `a[0][1] = 7` cập nhật content của inner object và mọi alias tới nó nhìn thấy thay đổi. Heap per-path immutable/copy-on-write: `HeapState.put(objectId, new ArrayObject(...Store(old,...)))`; local binding không đổi khi chỉ sửa phần tử. [D03/D10](FINAL_APPROVAL.md#L46), [JLS arrays of arrays](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.2).

`ValueGraph` cần cho phép nested `Value.ref`, kiểm graph theo **mọi cạnh reachable**, type compatibility, cycles/alias và canonical object IDs. Runtime/source/JSON materializer phải cấp phát mọi array object trước, rồi gán các reference edges ở lượt sau. Như vậy có thể tái tạo jagged rows, hai hàng trỏ cùng mảng con, null row và (nếu Java source hợp lệ tạo ra) cycle qua `Object[]`; cycle/object arrays cần scope riêng. Không flatten thành rectangle hoặc sao chép mỗi hàng khi materialize. [Codec hiện tại chỉ một lượt](finaltool/src/main/java/jcat/codec/ValueGraphCodec.java#L54), [source emitter từ chối nested ref](finaltool/src/main/java/jcat/codec/ValueGraphCodec.java#L93).

**Bound:** D15 đang giới hạn container length 0–8. Với nhiều chiều, áp dụng 0–8 **cho từng array object**, đồng thời đề xuất thêm tổng object/element budget để tránh tăng theo cấp số nhân; con số budget mới cần review scope, không tự lấy 8^d làm cam kết. Bound là giới hạn exploration/materialization, không phải mệnh đề Java rằng array lớn hơn là bất khả thi. [D15](FINAL_APPROVAL.md#L58), [M3 workflow](acceptance/M3_WORKFLOW.md#L40).

## 5. AST → CFG → symbolic expression

```text
JDT ArrayCreation / ArrayInitializer / ArrayAccess / Assignment / length
  -> resolved type + BindingId + SourceRef
  -> typed IR: AllocateArray, ReadElement, ElementLocation, WriteElement,
               ArrayLength, RefEqual
  -> CFG: evaluation order; null, bounds, negative-size, normal outcomes
  -> LocalState + HeapState + pure ArrayContentTerm
  -> solver-neutral Select/Store/ref constraints
  -> Z3 adapter + typed model
  -> ValueGraph -> runtime/source/JSON -> Java original/instrumented replay
```

`ReadElement` trả **typed value**, nên đọc `a[i]` có thể là primitive hoặc reference. `ElementLocation` giữ `(evaluated ObjectId, evaluated index)`; compound assignment, `++` và nested write phải đánh giá base/index/RHS đúng một lần theo Java order. Với `a[i][j]`, đọc `a[i]` trả reference tới inner array; sau đó dùng reference này làm base cho lần access `j`. Mỗi access có guard riêng: `a` null/outer bound, rồi row null/inner bound. `a[i].length` lấy length của đúng row object. JLS §15.10.4 yêu cầu đánh giá array expression trước index, rồi null check, rồi bounds; dimension expressions của `new int[n][m]` đánh giá trái sang phải và negative size check trước allocation. [JLS §15.10.2](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.2), [§15.10.4](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.4), [CFG temp source order hiện tại](finaltool/src/main/java/jcat/domain/ControlFlowGraph.java#L383).

Ví dụ cần phân biệt: `int[][] a = new int[2][]; a[0] = new int[]{3}; a[1] = a[0]; a[1][0] = 9;`. Heap có outer ID `A` dài 2, cả `A[0]` và `A[1]` cùng trỏ `B`, và `B[0] == 9`; trước phép gán hàng, `a[0]` là null. Đây là **kỳ vọng theo Java semantics cho fixture đề xuất**, không phải case JCAT đã chạy. [JLS array creation](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.2), [JLS array access](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.4).

## 6. Solver và branch coverage

Domain IR không import Z3. Adapter có thể dùng `ArraySort(indexSort, valueSort)` cho content, `mkSelect`/`mkStore` cho các phiên bản; với reference array, value sort là ID/tag đã pin và guard type/allowed IDs, **không phải nested primitive array**. Java `int` index/length là signed BV32 trong domain; Z3 array có giá trị cả ngoài bounds, nên CFG phải ép normal path `0 ≤ index < length` và tạo target-exception path riêng. `select` ngoài bounds không được coi là Java result. Initial primitive elements bằng zero/false đúng type, reference elements bằng null; `new int[n][]` cấp phát outer object và giữ mọi row null. Việc chọn BV32 index trực tiếp hay chuyển sang Int phải được probe/kiểm signedness cùng adapter; không để Z3 sort quyết định Java semantics. [Legacy select/store](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayAccessNode.java#L96), [solver boundary](PROPOSED_ARCHITECTURE.md#L147), [JLS bounds](references/cache/2026-09-03-v3/jls-15.html#jls-15.10.4).

Explorer phủ định các path decisions liên quan đến array normal/null/bounds/negative size; CFG BRANCH và masking MC/DC vẫn dùng NodeId/source trace của Java replay. Với `a[i] != null && a[i][j] > 0`, MC/DC phải tôn trọng short-circuit: lần đọc inner chỉ có event khi vế phải được đánh giá. SAT/UNSAT/UNKNOWN/ERROR, bounded prefix, target exception và internal error giữ verdict riêng. Một `mkStore` thành công hoặc solver SAT không tự chứng nhận Java replay/coverage. [CFG hiện tại](finaltool/src/main/java/jcat/domain/ControlFlowGraph.java#L422), [M3 workflow](acceptance/M3_WORKFLOW.md#L19), [D02/D16](FINAL_APPROVAL.md#L45).

## 7. Học và không học từ tool cũ

**Nên học:** (1) `select/store` tạo biểu thức theo phiên bản, không phải tự sửa công thức từng element; (2) array creation/access là các node biểu thức có thể dựng đệ quy; (3) concrete và symbolic cùng mô tả một update; (4) symbolic index cần đại số chung thay vì case riêng; (5) mỗi chiều là một array object có thể truy cập tiếp. Các ý tưởng này thấy trong [legacy access/store](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayAccessNode.java#L49) và [recursive creation](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayCreationWithNewKeyWord.java#L29).

**Không nên học:** key theo `toString()`/tên biến; `Variable → AstNode` trong memory; `ThreadLocal` Z3 state ở core; concrete bỏ qua symbolic write; auto-grow khi ghi ngoài bounds; hai bản sao `rawArray/elements`; mặc định row là mảng rỗng thay vì null; default `char` là `'X'`; số chiều có một length/capacity chung; recursive copy hàng làm mất alias; bắt exception rồi chỉ in log; dùng Z3 `IntSort`/`RealSort` cho Java integral/float và coi là tương đương. Bằng chứng tương ứng: [legacy access](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayAccessNode.java#L43), [memory](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/MemoryModel.java#L20), [assignment](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/AssignmentNode.java#L100), [ArrayNode](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayNode.java#L18), [recursive copy](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Array/ArrayCreationWithNewKeyWord.java#L67), [sort mapping](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java#L803).

## 8. Lộ trình phù hợp workflow hiện hành

1. **Trong M3 đã duyệt:** hoàn thiện mảng primitive 1D theo D10/A05/A06; dùng binding/reference ID, immutable path state, bounds/null exception, `select/store`, typed codecs và original/instrumented replay. Lấy `array-index` cùng fixtures alias, symbolic index/write, negative/out-of-range, default values và source-order side effects làm oracle matrix. Nếu workflow M3 current run đã có evidence, kiểm revision/build và chỉ tạo run output mới; không sửa evidence cũ. [M3 workflow](acceptance/M3_WORKFLOW.md#L8), [oracle candidate](acceptance/bundles/m0-002-v2/legacy-array-index/oracle.json#L11).
2. **Thiết kế mở rộng nhiều chiều:** chuẩn hóa `ArrayObject` có component type là primitive hoặc reference-to-array, graph traversal/materializer hai lượt, nested IR, exception edges và reference identity. Review phạm vi/budget/oracle trước claim support vì D10/v1 chỉ duyệt 1D integral. Không tự ghi mảng nhiều chiều vào M3 acceptance. [D10](FINAL_APPROVAL.md#L53), [M3 stop gate](acceptance/M3_WORKFLOW.md#L46).
3. **Sau review scope:** fixtures Java 11 độc lập cho `new int[2][]`, `new int[2][3]`, jagged `{ {1}, null, {2,3} }`, row alias/swap, nested read/write, null row, outer/inner bounds, negative dimensions, zero outer length, compound update và short-circuit. Thử query/typed model/three encoders/trace trên đúng pinned toolchain; fresh-process repeat, protected snapshots, stage reports và full regression theo workflow. `Object[]`, covariance/`ArrayStoreException`, clone, reflection, boolean/float arrays là các quyết định capability riêng, không suy từ khả năng biểu diễn reference graph. [Java profile](JAVA_SEMANTICS_PROFILE.md#L11), [workflow evidence](acceptance/M3_WORKFLOW.md#L29), [JLS §10](references/cache/2026-09-03-v3/jls-10.html).

**Chưa được chứng minh trong báo cáo này:** hiệu năng Z3 khi nhiều object/alias, chính sách tổng object budget, alias model normalization và khả năng sinh Java source cho graph có cycles. Các mục đó cần probe và quyết định trước khi ghi capability pass. Báo cáo chỉ đọc source/tài liệu đã lưu; không chạy legacy runner hoặc thay corpus/evidence.
