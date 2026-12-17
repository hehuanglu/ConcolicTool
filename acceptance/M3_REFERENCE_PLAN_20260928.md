# M3 — hợp đồng reference chung cho String và Array

**Trạng thái:** điều chỉnh thiết kế M3 ngày 28/09/2026. Đối tượng được phép trong M3: bốn String methods, mảng integral 1D và List<Integer> size/get theo [workflow](M3_WORKFLOW.md). [String sequence](M3_STRING_SEQUENCE_PLAN_20260928.md) và [Array](M3_ARRAY_PLAN_20260928.md) dùng cùng identity/reference contract này. Mảng nhiều chiều là candidate ngoài D10/v1; tài liệu này không cấp quyền mở scope. Chưa có kết quả implementation/verification mới.

Thứ tự hiện hành: [checkpoint reference–String–array trước List](M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md). Trong checkpoint chỉ chứng minh contract qua String và array 1D; `ListRecord`/`BoxedRecord` trong invariant dưới đây là đích M3 sau checkpoint, không là yêu cầu implement ngay hoặc capability đã pass.

## Invariant

```text
RefValue       = Null(declaredType) | Ref(ObjectId, declaredType)
ObjectId       = stable identity within one execution path/run
LocalState     = BindingId -> PrimitiveValue | RefValue
HeapState      = ObjectId -> StringRecord | ArrayRecord | ListRecord | BoxedRecord
StringRecord   = immutable UTF-16 content + StringTerm + provenance
ArrayRecord    = length + typed content + ArrayTerm + provenance + version
BoxedRecord    = wrapperClass + typed primitive payload + provenance
```

`ArrayId` trong [Array plan](M3_ARRAY_PLAN_20260928.md) là `ObjectId` có kind `ARRAY`, không phải namespace tách rời; `StringRecord` dùng kind `STRING`. ID xác định object, **không** xác định nội dung, tên biến, Java type text hay vị trí index. Null là variant riêng, không dùng chuỗi rỗng, số sentinel trong domain hay missing node. Solver adapter có thể mã hóa ID bằng số/tag nội bộ nhưng phải giữ `RefValue` typed và ràng buộc allowed IDs; số 0 hiện hành chỉ là encoding ở boundary, không thay domain null contract. [M3 decision hiện tại](M3_DECISIONS_20260928.md#L7), [ValueGraph hiện tại](../finaltool/src/main/java/jcat/domain/ValueGraph.java#L5).

Wrapper dùng cùng reference identity nhưng payload có primitive sort riêng; `Integer` trong `List<Integer>`/unboxing là yêu cầu M3, còn `Boolean`, `Double` và các wrapper khác theo [wrapper plan](M3_WRAPPER_PLAN_20260928.md). M3 không tự claim boxed `==`/cache khi policy identity chưa được chứng minh.

## Nguồn và vòng đời object ID

- **Input pool:** mỗi parameter reference góp tối đa một slot như M3 decision hiện hành; nhiều parameter cùng type có thể chọn cùng ID hoặc `Null`. Chỉ tạo record reachable; kiểm runtime type/declared type trước decode. Input String slot chứa một `StringTerm` bounded 16 UTF-16 units khi backend đó được chứng minh; array slot chứa length ≤8 và typed content. Không dùng `StringTerm`/array content làm identity.
- **Allocation/derived values:** mỗi `new` array, String literal hoặc String result đã được model tạo ObjectId từ allocation/source identity cộng path occurrence/iteration ordinal ổn định. Cùng ID được giữ khi local rebind hoặc trả về; object mới chỉ khi Java semantics thật sự tạo object mới. Literal/intern, `substring` và String operations có thể tái dùng reference theo Java policy; nếu identity quan sát được mà policy chưa được chứng minh, báo unsupported thay vì tự cấp ID mới theo content. Không dùng process-global counter hay JVM `toString()`.
- **Fork/update:** path fork giữ ObjectId và chia sẻ immutable records; array write thay record/version ở cùng ID trong heap của path. StringRecord bất biến; String assignment chỉ rebind local, operation trả reference theo policy. Derived object phải đi vào graph/model/replay cùng provenance, không chỉ sống trong interpreter.
- **Equality:** `==`/`!=` trên reference so ID hoặc Null; String `equals(Object)` so UTF-16 content sau null/type checks. Hai array khác ID luôn khác reference dù content giống nhau; hai roots cùng ID là alias. Type compatibility, narrowing/casts và unsupported object kinds phải được kiểm riêng theo Java 11.

## Các thay đổi cần thực hiện trong M3

1. Tách `ReferenceInputs` thành **identity pool/constraints** và **typed record content**. API không giả mọi object có `length + scalar elements`: String dùng `StringTerm`, array 1D dùng `ArrayTerm`/typed elements, List dùng model đã duyệt và `Integer` boxed payload/null theo wrapper plan. Pool vẫn là một nguồn ID chung, không một map riêng theo tên biến cho mỗi kind. `SymbolicReference` giữ typed ref/record handle; `at()`/`nilAt()` scalar ITE hiện hành là adapter tạm cho List/1D, không là hợp đồng chung.
2. State/IR giữ `BindingId` cho local và `ObjectId` cho object. Frontend capture bindings/source ID; domain không import JDT/Z3. Array read/write dùng cùng ID ở concrete/symbolic và source evaluation order; String method dùng exact binding và content term. Derived IDs từ allocation/call occurrence phải ổn định cả loop/replay và không trùng input IDs.
3. `ValueGraph` duyệt từ mọi root và outcome, kiểm reachable/dangling/type/alias; các derived objects cần được lưu ở `nodes`. Runtime/source/JSON encoders dùng một graph và không suy object identity từ content. Với 1D M3, giữ round-trip null, empty, distinct same-content và alias; materialization lỗi trả diagnostic, không thay bằng null. Nested edges/two-pass allocation cần khi scope nhiều chiều được duyệt, không là điều kiện 1D pass.
4. Solver/model status và replay phải tách process, solver, materialization, driver, oracle. SAT với ID không thuộc pool hoặc sai runtime type là model error/unsupported theo nguyên nhân, không tự tạo node. Bound hit giữ PARTIAL và goals thiếu; không đổi D15.

## Evidence/gate theo workflow hiện hành

Oracle Java 11 độc lập và focused fixtures: hai reference parameters alias/distinct/null; hai String cùng content khác identity trong trường hợp policy được chứng minh; 1D array assignment alias/write/read; derived object return; shadowed locals; wrong-type/dangling model; empty/null khác nhau. Lưu source/config/revision, solver query/model, graph JSON, runtime/source output, Java original/instrumented replay và trace trong **run output mới**. Selected feedback chỉ hỗ trợ sửa; full M2 primitive + M3 profile và protected snapshots là gate cuối theo [M3 workflow](M3_WORKFLOW.md). Không đổi oracle hay approval ledger để làm kết quả xanh.

## Ranh giới hiện tại được phát hiện từ source

`ReferenceInputs` hiện cấp slot theo parameter, ràng buộc `0|ID` và dựng length/element vector; `SymbolicReference` giữ một `length/elements/nullElements` cho mọi kind. `ValueGraph.Node.array` chỉ nhận primitive 1D, constructor chỉ kiểm node ở roots; `ValueGraphCodec` materialize nodes trong một lượt. Đây là lý do cần tách identity khỏi content trước khi áp dụng StringTerm và trước khi thêm nested array refs. [ReferenceInputs](../finaltool/src/main/java/jcat/domain/ReferenceInputs.java#L8), [SymbolicReference](../finaltool/src/main/java/jcat/domain/SymbolicReference.java#L6), [ValueGraph](../finaltool/src/main/java/jcat/domain/ValueGraph.java#L28), [ValueGraphCodec](../finaltool/src/main/java/jcat/codec/ValueGraphCodec.java#L54).
