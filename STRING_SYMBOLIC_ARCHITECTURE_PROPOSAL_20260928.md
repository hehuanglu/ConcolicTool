# Đề xuất kiến trúc String symbolic cho JCAT

**Trạng thái:** cơ sở cho [kế hoạch String M3](acceptance/M3_STRING_SEQUENCE_PLAN_20260928.md) theo yêu cầu điều chỉnh kế hoạch của user; `Seq<BV16>` vẫn là candidate cần probe, method ngoài bốn chữ ký M3 vẫn cần review scope/oracle, và chưa có thay đổi implementation. **Ngày khảo sát:** 28/09/2026. Đối tượng: `finaltool/` hiện hành, cơ chế String của `original-tool/`, API Z3 Java 4.16.0 đã pin trong `references/cache/2026-09-03-v3/`. Không chạy lại engine trong lượt khảo sát này. [Phạm vi hiện tại](acceptance/M3_WORKFLOW.md), [quyết định M3](acceptance/M3_DECISIONS_20260928.md), [API Z3 đã pin](references/cache/2026-09-03-v3/z3-Context.java).

## 1. Kết luận thiết kế

Tool cũ có một ý tưởng đáng giữ: String là **một biểu thức sequence**, nên các phép nối, tìm kiếm, prefix/suffix, cắt và thay thế có thể xây từ những phép gốc của Z3, thay vì mở thành tối đa 16 biến ký tự ở mọi nơi. `StringMethodNode` có nhánh concrete và một nhánh Z3 `SeqExpr<CharSort>` cho nhiều method. [Dispatcher/handlers](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L280). Tuy vậy, binding mất sau AST copy làm dispatch hỏng ở các case đã lưu; đồng thời vài handler có giới hạn semantics riêng. [Root cause RC-1/3](ROOT_CAUSE_REPORT.md#L13), [spike String](SPIKE_REPORT.md#L51).

**Đề xuất:** giữ frontend binding/provenance, value graph, replay và stage reporting của `finaltool`, nhưng thay biểu diễn symbolic String ở domain bằng **`Seq<BitVec16>` của Z3** qua solver-neutral `StringTerm`. Mỗi phần tử tương ứng đúng một `char`/UTF-16 code unit Java, kể cả surrogate chưa ghép cặp. Reference ID và null là lớp riêng, không mã hóa thành ký tự sentinel hoặc chuỗi rỗng. Phần Z3 chỉ là adapter; domain không import Z3. Generic sequence API của Z3 4.16.0 có `mkSeqSort`, `mkUnit`, `mkConcat`, `mkLength`, `mkNth`, `mkExtract`, `mkContains`, `mkPrefixOf`, `mkSuffixOf`, `mkIndexOf`, `mkLastIndexOf`, `mkReplace(All)` và regex sequence. [API local](references/cache/2026-09-03-v3/z3-Context.java#L2138), [Z3 guide](https://microsoft.github.io/z3guide/docs/theories/Strings/).

Lý do chọn `Seq<BitVec16>` thay cho `StringSort` trực tiếp: SMT/Z3 String mặc định là chuỗi Unicode characters; `str.len` đếm phần tử của chuỗi đó. Java `String.length()` và `charAt()` dùng UTF-16 code units. Với ký tự bổ trợ, hai phép đếm có thể khác; surrogate đơn cũng phải bảo toàn. Đây là **suy luận thiết kế** từ Java 11 profile và định nghĩa Z3, cần probe trên chính bundle Z3 4.16.0 trước khi hiện thực. [Java profile](JAVA_SEMANTICS_PROFILE.md#L12), [Z3 guide](https://microsoft.github.io/z3guide/docs/theories/Strings/), [SMT UnicodeStrings](https://smt-lib.org/theories-UnicodeStrings.shtml). Việc `mkString(String)` trong API pin duyệt theo `codePointAt` càng cho thấy không thể coi mỗi Java `char` là một Z3 String character. [Z3 `mkString`](references/cache/2026-09-03-v3/z3-Context.java#L2162).

## 2. Học gì từ tool cũ; sửa gì

| Ý tưởng/cơ chế cũ | Bằng chứng | Quyết định đề xuất |
|---|---|---|
| Dựng `StringMethodNode` từ receiver và arguments, concrete-fold nếu là literal, còn lại dựng sequence expression. | [StringMethodNode](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L55) | Giữ mô hình hàm thuần `StringOp(receiver, args)` và concrete/symbolic pair; dùng typed IR cùng binding key/signature thay mutable AST wrapper. |
| Z3 sequence operations đã có handler cho `length`, `concat`, `contains`, `startsWith`, `endsWith`, `equals`, `indexOf`, `lastIndexOf`, `substring`, `charAt`, `replace` và hơn nữa. | [Switch symbolic](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L283) | Port **algebra và công thức**, không port nguyên handler. Review từng overload và Java 11 oracle trước khi đưa vào supported set. |
| `String` variable trong tool cũ là Z3 `SeqExpr<CharSort>`, `MemoryModel` lưu `Variable → AstNode` và tìm bằng tên. | [SimpleTypeVariable](original-tool/core-engine/cfg/src/main/java/core/variable/SimpleTypeVariable.java#L23), [MemoryModel](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/MemoryModel.java#L20) | Local dùng `BindingId → RefValue`; immutable String content nằm ở `ObjectId → StringRecord`. Không dùng tên text làm identity và không giữ AST node trong memory. |
| `substring` cũ trả `""` ngoài bounds; `charAt` cũ thêm constraint normal nhưng path exception không được model tương xứng. | [substring](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L502), [charAt](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L540) | Tạo decision `valid/invalid` và target exception trước khi sinh term kết quả; replay cả hai outcome. |
| `trim` symbolic là uninterpreted function; `toLowerCase`/`toUpperCase` dùng ASCII map; `replaceAll` nhận đúng một regex literal. | [trim/ASCII](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L691), [replaceAll](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L569) | Gắn nhãn partial model/unsupported theo signature và miền; không tuyên bố Java 11 general semantics cho các handler này. |
| Model String cũ chuyển `SeqExpr.toString()` sang Java text, có null sentinel trong chuỗi. | [model decode](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java#L1014), [null sentinel](original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java#L2013) | Đọc model qua API `model.evaluate` và từng UTF-16 unit đã có bound; xuất typed `ValueGraph`. Null là ref 0/tag riêng, không thể trùng nội dung hợp lệ. |

Số lượng case trong switch cũ là **độ phủ mã hóa được viết**, không phải verdict semantic cho mọi method. Kinh nghiệm chạy thực nghiệm của user là thông tin quan trọng; cần đưa các input/output đã chạy vào oracle matrix cùng provenance để ưu tiên port, không xóa kết quả đó.

## 3. Data model đề xuất

```text
LocalState:
  BindingId -> PrimitiveValue | RefValue(ObjectId | Null)

HeapState:
  ObjectId -> StringRecord(
    concreteUnits: immutable UTF-16 units,
    symbolicContent: StringTerm,   // solver-neutral sequence of 16-bit units
    provenance: SourceRef,
    origin: Input | Literal | Concat | Substring | OtherModel
  )

StringTerm:
  InputString(slotId)
  LiteralUtf16(units)
  Concat(left, right)
  Slice(base, startIndex, unitCount)
  Replace... (chỉ khi model đã kiểm chứng)
  Ite(condition, thenContent, elseContent)
```

`StringRecord` immutable vì Java String immutable. `s = t` chỉ cập nhật binding của local `s` sang cùng ObjectId của `t`; `s = s.concat(x)` tạo StringRecord mới và rebind `s`. Fork path dùng state riêng/copy-on-write cho local/heap maps; không mutate record đã chia sẻ. Equality của `s == t` dùng ObjectId (với giới hạn về literal/intern/derived identity cần policy riêng); `s.equals(t)` dùng nội dung `StringTerm` sau null/type checks. **Không gán identity của hai String bằng việc chúng có cùng text.** [Kiến trúc đích về identity](PROPOSED_ARCHITECTURE.md#L114), [ValueGraph hiện có](finaltool/src/main/java/jcat/domain/ValueGraph.java#L5), [guard identity hiện tại](finaltool/src/main/java/jcat/domain/PrimitiveExecution.java#L237).

Input reference pool M3 hiện có 0/null hoặc ID và alias theo ID; giữ ranh giới đó. Thay `length + 16 element terms` bên trong String slot bằng một `StringTerm` sequence, kèm ràng buộc `0 ≤ length(seq) ≤ 16` trên **UTF-16 units**. `ValueGraph` vẫn lưu concrete UTF-16 units; runtime/source/JSON codecs vẫn là consumer riêng. Trường hợp solver `UNKNOWN` hoặc model không giải mã được phải giữ UNKNOWN/ERROR, không đổ thành null. [ReferenceInputs hiện tại](finaltool/src/main/java/jcat/domain/ReferenceInputs.java#L79), [ValueGraphJson](finaltool/src/main/java/jcat/codec/ValueGraphJson.java#L10), [M3 policy](acceptance/M3_DECISIONS_20260928.md#L7).

## 4. Từ AST đến symbolic expression

Pipeline nên là:

```text
JDT AST + resolved IMethodBinding
  -> TypedInvoke(owner, name, erased descriptor, invocation kind, receiver Ref)
  -> StringOp IR(receiver Expr, ordered argument Exprs, source ID)
  -> CFG evaluation: receiver, arguments, null/type/bounds/exception branches
  -> paired concrete + symbolic value
  -> solver-neutral StringTerm/BoolTerm/IntTerm
  -> Z3 Seq<BitVec16> + Bool + BV32 adapter
  -> typed model -> Java source/runtime/JSON -> replay
```

Frontend đã capture `TypedInvoke` và `MethodRef`; `LibraryRegistry` hiện chỉ allowlist bốn String signatures. Mở rộng registry là một thay đổi capability/scope cần review riêng; không được dispatch theo tên method đơn thuần. [JdtFrontend](finaltool/src/main/java/jcat/frontend/JdtFrontend.java#L125), [LibraryRegistry](finaltool/src/main/java/jcat/domain/LibraryRegistry.java#L9), [M3 scope](acceptance/M3_WORKFLOW.md#L12).

Ví dụ `return s.substring(a,b).contains("xy")`:

1. AST tree giữ receiver `s.substring(a,b)` là con của `contains`, và `s`, `a`, `b` là con của `substring`. Lowering giữ source order/SourceRef và exact bindings.
2. Evaluate `s`, `a`, `b` một lần, theo Java order. Nếu `s` null, nhánh NPE; nếu `a,b` ngoài `0 ≤ a ≤ b ≤ len(s)`, nhánh `StringIndexOutOfBoundsException`.
3. Normal `substring` trả concrete Java substring cùng `Slice(content(s), a, b-a)`; nếu String result có thể quan sát reference identity, gắn ObjectId mới theo policy được review.
4. Evaluate argument `"xy"`, kiểm receiver của `contains`, trả concrete boolean và `Contains(Slice(...), LiteralUtf16('x','y'))`.
5. Điều kiện `if` hoặc return boolean tạo path decision. Explorer phủ định từng decision; adapter encode `Contains` thành `mkContains`, `Slice` thành `mkExtract`, `length` thành `mkLength`. Replay trên Java gốc kiểm kết quả/exception và trace.

Đây là **ví dụ thiết kế**, chưa phải case đã chạy. Cây `StringTerm` có thể chia sẻ các subterm immutable; không cần nhân mỗi ký tự thành object AST riêng. Thứ tự đánh giá thuộc CFG/semantics, Z3 term chỉ mô tả giá trị thuần sau khi các side effect và exceptions đã được xử lý. [Lowering expression hiện tại](finaltool/src/main/java/jcat/frontend/PrimitiveLowerer.java#L155), [CFG nested evaluation](finaltool/src/main/java/jcat/domain/ControlFlowGraph.java#L320), [Java replay](finaltool/src/main/java/jcat/driver/JavaReplay.java#L26).

## 5. Adapter Z3 và cầu nối kiểu số

`StringTerm` không chứa `com.microsoft.z3.*`. `Z3Solver` tạo `SeqSort<BitVecSort(16)>`, literal bằng `mkUnit(mkBV(codeUnit,16))`/`mkConcat`, input bằng `mkConst(id, seqSort)`. Java char result là BV16 rồi zero-extend sang INT32 carrier khi biểu thức Java cần numeric promotion. Java `int` index là BV32; Z3 sequence methods dùng `IntSort` cho offset/length. Adapter phải dùng phép chuyển **signed BV32 → Z3 Int** có guard/công thức được kiểm chứng; không reinterpret negative Java index như unsigned. `mkLength`/`mkIndexOf` trả Z3 Int; khi kết quả đưa vào Java `int` phải chứng minh range theo bound hoặc explicit cast đúng Java. Việc mixed Int/BV nằm **trong adapter**, không để domain trộn native Z3. [Z3 generic sequence signatures](references/cache/2026-09-03-v3/z3-Context.java#L2200), [bitvector adapter hiện có](finaltool/src/main/java/jcat/solver/Z3Solver.java#L93).

Không assume mọi phép Z3 generic sequence có solver performance giống StringSort chuyên dụng. `seq` backend của Z3 hỗ trợ generic sequences; nhiều phối hợp sequence/length có thể UNKNOWN/timeout. Cần đo focused queries trên bundle pin 4.16.0 với timeout hiện hành, lưu SMT, status, model, replay. [Z3 guide](https://microsoft.github.io/z3guide/docs/theories/Strings/), [query policy](JAVA_SEMANTICS_PROFILE.md#L18).

**Phương án dự phòng có điều kiện:** nếu generic `Seq<BV16>` quá chậm cho method phổ biến, giữ cùng `StringTerm` domain và thử adapter `StringSort` chỉ trên một subdomain được xác nhận tương đương (ví dụ ASCII), với guard `all units in domain` và nhãn capability hẹp. Không dùng StringSort Unicode rồi tuyên bố đúng UTF-16 toàn miền; không đổi bound D15 vì lý do performance mà không review.

## 6. Ma trận port method theo độ tin cậy

| Nhóm | Hướng model | Điều kiện trước khi công nhận |
|---|---|---|
| M3 hiện hành: `length`, `charAt`, `substring(int,int)`, `equals(Object)` | Chuyển từ per-unit terms sang `StringTerm` sequence; giữ guards/null/exception và exact signature. | Trước tiên sửa M3 focused failures; red/green, corpus oracle, UTF-16/surrogate, exceptional replay, full M3 gate. [M3 workflow](acceptance/M3_WORKFLOW.md#L19), [focused failure](acceptance/runs/m3-20260928/reference-focused/tests/stdout.txt). |
| Nhóm dễ tái dùng sequence algebra: `isEmpty`, `concat`, `contains`, `startsWith`, `endsWith`, `indexOf`, `lastIndexOf` | `len==0`, concat/contains/prefix/suffix/index terms; riêng overload offset có Java edge rules. | Exact Java 11 descriptors, null/empty/offset examples, bound/replay, negative dispatch fixtures. Handler cũ là điểm bắt đầu, không là oracle. [Old handlers](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L283). |
| `replace(CharSequence,CharSequence)` hoặc `replace(char,char)` | Phân biệt overload; kiểm semantics thay tất cả occurrences và empty target. | Oracle Java gốc cho từng overload; không ánh xạ `replaceAll(regex, replacement)` vào cùng model. [Old replace mapping](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L556). |
| `compareTo`, `equalsIgnoreCase`, case conversion, `isBlank`, `trim`, `replaceAll` | Model riêng theo Java 11 Unicode/locale/regex rules; có thể hỗ trợ bounded special cases được công bố. | Không port thẳng sign-only compare, ASCII case map, UF trim hay one-regex replaceAll thành general Java semantics. [Old compare](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L764), [old case/trim](original-tool/core-engine/cfg/src/main/java/core/ast/Expression/Method/StringMethodNode.java#L691). |

Các nhóm ngoài bốn method M3 là **candidate mở rộng**, không phải capability đã duyệt/triển khai. Thứ tự nên dựa thêm vào case thực nghiệm user đã có, tần suất method trong corpus và chi phí query thực tế. Khi user cung cấp log/fixtures thực nghiệm, gắn mỗi result với source/revision/input/output/exception và Java oracle để so với port mới. [Approval scope](FINAL_APPROVAL.md), [A06](ACCEPTANCE_CRITERIA.md#L25).

## 7. Kế hoạch chứng minh trước khi chọn backend

1. **Semantic bridge probes:** cùng source Java 11 và bundle Z3 4.16.0 cho empty, ASCII, NUL, quote/backslash, BMP, surrogate đơn, surrogate pair, max length 16; kiểm `length`, `nth`, concat, extract và model decode. Dùng Java assertion làm oracle. Mục đích là quyết định chắc `Seq<BV16>` có giữ mọi code unit và API generics chạy được.
2. **Method-level differential fixtures:** từng exact signature, receiver null, argument null, boundary/exception, alias, nested calls, symbolic indices, branch negation. Port xong method nào thì báo verdict method đó; không dùng tổng số handlers làm correctness score.
3. **Solver/replay chain:** SAT/UNSAT/UNKNOWN/ERROR riêng; lưu query/model, decode typed graph, compile/run Java gốc và instrumented, so result/exception/trace. Nếu timeout, giữ PARTIAL và goals chưa đạt.
4. **Repeatability/resources:** fresh-process runs, context close/cancel, seed, canonical artifacts và protected snapshots theo gate hiện hành. Giữ baseline/legacy evidence bất biến. [A09](ACCEPTANCE_CRITERIA.md#L37), [M3 workflow](acceptance/M3_WORKFLOW.md#L19).

**Quyết định cần review trước khi implement:** (a) chọn `Seq<BV16>` làm String symbolic representation, (b) mở rộng supported String signatures ngoài bốn của M3, (c) policy reference identity cho literal/substring/concat và (d) các subdomain hẹp cho case conversion/regex. Đây là một kiến trúc đề xuất; chưa phải bằng chứng rằng generic sequence backend sẽ giải tốt mọi query hoặc mọi handler cũ đúng Java 11.
