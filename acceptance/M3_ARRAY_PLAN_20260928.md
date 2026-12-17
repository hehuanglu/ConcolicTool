# M3 — kế hoạch Array symbolic và đường mở rộng nhiều chiều

**Trạng thái:** kế hoạch thiết kế ngày 28/09/2026, dựa trên [báo cáo Array có code/JLS evidence](../ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md). Chưa là implementation, oracle pass hay quyền tăng scope. [FINAL_APPROVAL.md](../FINAL_APPROVAL.md) duyệt D10/v1 **mảng primitive một chiều**; [M3_WORKFLOW.md](M3_WORKFLOW.md) giữ 1D integral arrays và bound container 0–8. Mảng nhiều chiều dưới đây là thiết kế ứng viên; phải review scope/budget/oracle trước khi thêm vào supported set hoặc milestone acceptance. Quy trình evidence M3 và protected data giữ nguyên.

Identity, null, input/derived ObjectId và graph/encoder contract dùng chung theo [M3 reference plan](M3_REFERENCE_PLAN_20260928.md). `ArrayId` là typed ObjectId, còn `ArrayTerm` chỉ mô tả content/version; `a=b` giữ alias và write cập nhật record của cùng ID trong path. Nested reference edges chỉ được materialize khi mảng nhiều chiều được review scope.

## Hợp đồng dữ liệu đích

```text
LocalState: BindingId -> PrimitiveValue | RefValue(ArrayId | Null)
HeapState:  ArrayId -> ArrayRecord(
              runtimeArrayType, componentType, length,
              concreteElements, symbolicContent, allocationSource, version)
Element:    Primitive(bits, type) | RefValue(ArrayId | Null)
ArrayTerm:  InputArray(slotId) | DefaultArray(componentType)
            | Store(previous, index, typedElement) | Ite(condition, yes, no)
```

`ArrayId` là identity của một array object trong namespace reference chung (có thể triển khai dưới dạng `ObjectId` có kind `ARRAY`); tên biến, kiểu, nội dung và index path không tạo identity. `BindingId` trỏ tới reference; `a = b` rebind local, còn `a[i] = value` cập nhật **content của ArrayId hiện có** trong heap state của path. Fork chia sẻ immutable records và tạo version mới khi ghi. Length riêng cho từng object, không tự nới khi out-of-bounds. Một inner array là object riêng; outer `int[][]` chứa reference/null tới inner `int[]`. Hai hàng có thể cùng trỏ một inner ID, khác độ dài, hoặc null; không flatten thành rectangle và không clone hàng khi gán alias. [Báo cáo §4](../ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md#4-mô-hình-dữ-liệu-đề-xuất), [JLS §15.10.2](../references/cache/2026-09-03-v3/jls-15.html#jls-15.10.2).

`ValueGraph`/materialization phải duyệt mọi cạnh reachable và kiểm component/reference type, null, alias và dangling ID. Cấp phát toàn bộ array objects trước, rồi nối reference edges; canonical IDs không dựa vào JVM `toString()`/hash. Ba consumer runtime/source/JSON nhận cùng graph typed; source emitter chỉ sinh Java hợp lệ sau khi graph đã kiểm chứng. Cycle qua `Object[]` để dành scope riêng. D15 giữ **tối đa 8 phần tử trên mỗi array object** trong profile hiện hành; tổng object/element budget của nhiều chiều là quyết định mới phải review, không suy ra 8^depth là quyền đã cấp. [ValueGraph hiện tại](../finaltool/src/main/java/jcat/domain/ValueGraph.java#L28), [codec hiện tại](../finaltool/src/main/java/jcat/codec/ValueGraphCodec.java#L54), [D15](../FINAL_APPROVAL.md#L58).

## Từ AST tới symbolic expression

1. Frontend chụp resolved type/binding và `SourceRef` từ AST gốc cho `ArrayCreation`, `ArrayInitializer`, `ArrayAccess`, assignment, `.length`; unresolved/recovered binding là diagnostic explicit. Lower thành typed `AllocateArray`, `ReadElement`, `ElementLocation`, `WriteElement`, `ArrayLength`, `RefEqual`. `ElementLocation` giữ base reference và index đã đánh giá đúng một lần, kể cả compound assignment/`++`.
2. CFG đánh giá array expression trước index, rồi null/bounds; ở `a[i][j]`, kết quả `a[i]` là reference được dùng làm base cho access kế tiếp. Mỗi cấp có normal/NPE/AIOOBE path và source event riêng. Với `new int[n][m]`, đánh giá dimension expressions trái sang phải, kiểm negative size trước allocation, rồi tạo các array objects. `new int[n][]` giữ các row null. Short-circuit không đánh giá inner access khi Java không đánh giá nó. [JLS §15.10.2/§15.10.4](../references/cache/2026-09-03-v3/jls-15.html#jls-15.10.4).
3. Concrete/symbolic dùng cùng `ArrayId` và update: read trả primitive hoặc reference có type; write giữ `HeapState.put(ArrayId, Store(old,index,value))` cùng cập nhật concreteElements ở normal path. Symbolic index không được bỏ qua ghi concrete hoặc dùng tên text làm Z3 state key. Adapter Z3 hạ `Select/Store` từ solver-neutral `ArrayTerm`; primitive value giữ đúng BV width/Java promotion, reference value dùng ID/null tag và allowed-ID/type guards. Z3 array total ở index ngoài bounds nhưng Java access phải qua CFG guards, không lấy `select` ngoài bounds làm Java result.
4. Solver trả typed model; materializer dựng `ValueGraph`, ba encoder và Java replay kiểm result/exception/branch trace. Process, solver, materialization, driver, oracle là verdict riêng. UNKNOWN/timeout/bound giữ PARTIAL và goals thiếu; internal error không đổi thành null/target exception.

## Lát cắt M3 đã nằm trong phạm vi duyệt

1. Ghi source revision, dirty diff, config/toolchain và protected snapshots theo workflow; không chạm corpus/spike/saved evidence. Candidate oracle `array-index` và Java 11 JLS cần được review theo quy trình M3 trước claim; không lấy kết quả legacy làm expected truth.
2. Từng vertical slice cho `int[]` rồi các integral array types đã nằm trong M3: typed allocation/default values, `.length`, read, write, alias, null, signed index, negative/out-of-range, source evaluation order, symbolic index/write. Bắt đầu bằng 1D và chỉ mở type sau khi exact Java type/solver sort/codec đã có oracle. Boolean/float arrays và arbitrary object arrays không tự thêm.
3. Đối chiếu concrete/solver/typed model/source-runtime-JSON round-trip, replay Java gốc và instrumented trace; kiểm BRANCH và masking MC/DC cho điều kiện có array access, kể cả short-circuit. Full gate M2 primitive + M3 profile trên đúng build, repeat fresh processes, protected snapshots và stage statuses theo [workflow](M3_WORKFLOW.md); selected feedback không thay full gate.

## Lát cắt nhiều chiều — chờ review scope

Sau khi duyệt phạm vi/budget/oracle, tiến theo thứ tự: type + nested graph/codec hai lượt → allocation và initializer (`new int[2][]`, `new int[2][3]`, jagged) → nested read/length/write → null row, outer/inner bounds, negative dimensions → alias hàng/swap/compound update/short-circuit → solver/replay/coverage/full regression. Oracle Java 11 độc lập phải xét identity cùng nội dung, không chỉ giá trị cuối. `Object[]`, covariance/`ArrayStoreException`, cycles, clone, reflection và nested String arrays là các capability riêng. Nếu một phần chưa được chứng minh, báo `UNSUPPORTED` hoặc `PARTIAL` có lý do; không ghi mảng nhiều chiều là M3 pass.

## Dữ liệu, file và điều kiện ra quyết định

- Tài liệu gốc: [báo cáo Array](../ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md); phạm vi/bounds: [FINAL_APPROVAL.md](../FINAL_APPROVAL.md), [JAVA_SEMANTICS_PROFILE.md](../JAVA_SEMANTICS_PROFILE.md); workflow: [M3_WORKFLOW.md](M3_WORKFLOW.md). [CORPUS_MANIFEST.md](../CORPUS_MANIFEST.md) và `acceptance/bundles/m0-002-v2/legacy-array-index/` là evidence lịch sử, không ghi đè/chạy legacy runner để đọc.
- File dự kiến khi implement, chỉ là ownership: `finaltool/.../frontend` giữ binding/lowering; `domain` giữ typed array IR/state và solver-neutral terms; `solver` giữ Z3 adapter; `codec` giữ graph/runtime/source/JSON; `driver` giữ Java replay; `reporting` giữ trace/stage verdicts. Không chuyển AST/Z3 native objects vào domain.
- Probe quyết định encoding index BV32 hay Int bridge, symbolic reference ID guards, select/store update under alias, graph serialization và solver budget. Lưu source/SMT/model/replay/trace/receipts trong **run output mới**, kèm revision/hash và verdict. Hash pass không là semantic pass; không sửa oracle để làm test xanh. Nếu cần đổi D10/D15 hoặc expected behavior, tạo review riêng trước khi ghi supported.
