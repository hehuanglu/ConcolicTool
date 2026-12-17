# JCAT — kiến trúc đề xuất từ đầu

Revision: **2026-09-03 / final-review-v1 — Mức A đã duyệt; M1 frontend/skeleton đã triển khai trong finaltool**. [FINAL_APPROVAL.md](FINAL_APPROVAL.md) quy định phạm vi; [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) quy định thứ tự/gate; [ACCEPTANCE_CRITERIA.md](ACCEPTANCE_CRITERIA.md) quy định nghiệm thu. Phần kiến trúc chưa được nêu trong [M1_REPORT.md](acceptance/M1_REPORT.md) vẫn là thiết kế đích, không phải đã hiện thực. Ràng buộc: giữ workflow người dùng của tool gốc; xem [acceptance/WORKFLOW.md](acceptance/WORKFLOW.md).

## Quyết định kiến trúc

Cập nhật implementation, không thay kiến trúc đích: [M2_CONDITIONS_CHANGE.md](acceptance/M2_CONDITIONS_CHANGE.md)
ghi recursive lowering tại if/loop conditions, selector và logical leaves,
source provenance về Java gốc, control trace v2 và MC/DC evaluation độc lập.
Các giới hạn root-only/nested-control bên dưới là lịch sử các lượt trước;
gate M2 vẫn chưa đóng và control-free expressions vẫn dùng typed value trees.

Cập nhật triển khai M2 và điểm tiếp tục hiện tại nằm tại [M2_CONTEXT_HANDOFF.md](M2_CONTEXT_HANDOFF.md). `finaltool/` đã có CFG node/edge thực thi cho primitive controls, switch, loop cơ bản, labeled control và THROW trong phạm vi được báo cáo; nested control expression vẫn chưa được hạ đệ quy đầy đủ. Những thành phần ngoài handoff và các change report M2 vẫn là kiến trúc đích.

Explicit narrowing expressions giữ toán tử `cast:byte/short/char/int`. Cập nhật storage M2: `JavaPrimitive` lưu kiểu khai báo độc lập với int32 carrier; lệnh ghi biến giữ `storageType`, parameter/return giữ Java type. Byte/short mở rộng có dấu, char không dấu; compound assignment và tăng/giảm thu hẹp trước khi ghi lại. Explorer thêm miền hợp lệ của tham số vào truy vấn solver; driver kiểm tra miền và phát literal đúng kiểu. Long chưa triển khai. Xem [M2_STORAGE_CHANGE.md](acceptance/M2_STORAGE_CHANGE.md).

Cập nhật sau storage: [M2_LONG_CHANGE.md](acceptance/M2_LONG_CHANGE.md) mở rộng carrier INT64; Expr literal/Value.bits giữ đủ long, Z3 dùng bitvector 32/64 và giải mã model theo width. Promotion theo từng cặp toán hạng, không ép toàn extended infix sang kiểu cuối; ternary chuyển nhánh đã chọn sang kiểu kết quả. Cast giữa INT32/INT64 có toán tử rõ; driver phát literal long. Giới hạn “long chưa triển khai” trên thuộc lượt storage trước, không phải trạng thái mới nhất.

Kiến trúc mới dùng pipeline `ProjectSnapshot → Semantic AST → CFG IR → Symbolic IR/State → Constraints → Model → Driver/Trace`. Mọi artifact có ID ổn định, immutable sau khi tạo, và mang provenance về source. Không mutate/copy JDT node để biểu diễn semantics.

## CFG node là gì?

```text
CfgNode {
  NodeId id                         // deterministic: method-id + preorder ordinal + role
  CfgOp op                          // Branch, Assign, Invoke, Return, Phi, ...
  SourceRef source                  // snapshotId, fileId, source span, originNodeId
  SemanticRefs refs                 // binding keys/types captured at parse time
  LoweringPath path                 // e.g. ternary.false, enhancedFor.elementBind
  successors: ordered edges
}
```

Source-derived node giữ **tham chiếu bằng ID tới source gốc**. Frontend sở hữu `SourceRegistry` ánh xạ ID tới AST gốc đã resolve binding trong vòng đời snapshot; domain IR chỉ giữ ID, span và immutable semantic records, không giữ JDT ASTNode/IBinding. Node hạ chuẩn dùng `SourceRef` + `SemanticRefs` và role ordinal riêng; không dựng/copy JDT AST. Như vậy không mâu thuẫn với quy tắc domain không import JDT, đồng thời xử lý RC-1 và RC-6.

Nếu một consumer bắt buộc cần AST mới (formatter/instrumentation), copy chỉ xảy ra ở adapter cuối pipeline. Trước copy, `SemanticSnapshot` lưu binding key, declared/expected type, owner, method signature và source span theo stable `NodeId`; consumer không bao giờ gọi `resolveBinding()` trên bản copy. Một lựa chọn khác cho source rewrite là parse lại toàn compilation unit với cùng `ProjectEnvironment`, rồi map bằng span/structural ID — không gắn node rời vào cây cũ.

## Semantic frontend

`ProjectEnvironment` là nguồn duy nhất cho:

- language level/preview flags lấy từ build descriptor;
- source roots, generated roots, module path và classpath;
- encoding, unit name và dependency coordinates;
- parser configuration và diagnostics.

`JdtFrontend` parse toàn project bằng JDT batch API, capture immutable `SemanticIndex` keyed bằng binding key. Node không resolve được tạo diagnostic có severity; không âm thầm chuyển sang string matching. Recovery rules chỉ chạy có nhãn và provenance. Giải quyết RC-2/3.

## CFG và lowering

Cập nhật M2 27/09: explorer có sink riêng cho bounded execution attempts;
notification xảy ra khi attempt chạm loop bound, trước replay/solver/candidate
tiếp theo. CLI emit values, CFG prefix và frontier ngay trong sink, không đợi
exploration result. Bounded attempt không có outcome hoàn tất hoặc witness
credit; lỗi sau đó giữ job FAIL/NOT_COMPLETED. Đây là evidence lifecycle trong
primitive slice, không chứng nhận native cancellation/resource closure hoặc
full producer bundle. Xem [M2_EMISSION_CHANGE.md](acceptance/M2_EMISSION_CHANGE.md).

Cập nhật M2 CFG (lượt tiếp tục theo user ngày 03/09): `ControlFlowGraph` là đồ thị
immutable thực thi được cho các lệnh primitive hiện có, if, integral switch và
break trong switch. BRANCH giữ biểu thức if thành một quyết định; MCDC tách
`&&`/`||`/`!` của if thành các điều kiện riêng, giữ short-circuit. Mỗi `if` có
hai nút kết quả đúng/sai riêng trước khi nhập luồng, vì vậy kết quả quyết định
không bị mất khi hai nhánh cùng đến một lệnh. `McDcReport` chỉ công nhận cặp
masking MC/DC đã quan sát: điều kiện mục tiêu và kết quả toàn quyết định cùng đổi,
các điều kiện khác được đánh giá ở cả hai lần không mâu thuẫn. Các biểu thức
khác còn là cây typed IR; chưa phải CFG đầy đủ, unique-cause MC/DC hoặc chứng
minh điều kiện thiếu witness là infeasible. `PrimitiveExecution` đi qua cạnh CFG, không còn duyệt
cây lệnh để quyết định luồng. Xem [M2_CFG_CHANGE.md](acceptance/M2_CFG_CHANGE.md)
và [M2_MCDC_CHANGE.md](acceptance/M2_MCDC_CHANGE.md) cho kiểm thử và giới hạn;
các thành phần bên dưới vẫn là thiết kế đích.

Switch có các cạnh CASE/DEFAULT nối trực tiếp tới nhãn tương ứng. Cạnh NORMAL
qua nhãn kế tiếp chỉ là chạy tiếp, không phủ cạnh chọn case đó. DEFAULT được
chọn khi mọi case không khớp, bất kể vị trí trong source. Không có default thì
có cạnh NO_MATCH ra khỏi switch, thuộc thực thi nhưng không tính là case goal.
Selector tính đúng một lần; break dùng đích lexical của switch gần nhất.
Các predicates gửi solver cho từng case không phải các nhánh true/false để tính
coverage. `cfg-goals.txt` chỉ ghi cạnh có/chưa có witness, không tự suy infeasible.

Cập nhật M2 exceptional flow: các expression primitive có thể chia/remainder
zero nay có cạnh `THROW` tới exceptional exit riêng; switch không tính cạnh này
như một lựa chọn case/default. Đây vẫn là edge ở biên statement/decision, chưa
phải lowering mọi sub-expression hoặc hỗ trợ catch/finally. Xem
[M2_CFG_THROW_CHANGE.md](acceptance/M2_CFG_THROW_CHANGE.md).

Cập nhật M2 expression flow: ternary ở return và ternary/logical RHS trực tiếp
của assignment/initializer nay được hạ thành decision/leaf CFG thực thi, không
đánh giá lại condition hoặc nhánh bị short-circuit. Các control expression lồng
dưới operator/cast/call vẫn là typed tree; xem
[M2_EXPRESSION_CFG_CHANGE.md](acceptance/M2_EXPRESSION_CFG_CHANGE.md).

Cập nhật M2 loop flow: `while`, `do-while` và basic `for` nay có node condition,
cạnh back/continue/break và được interpreter đi trực tiếp theo CFG. `continue`
của `for` đi qua update; `do-while` thực thi body trước condition. Bound 3 giữ
theo quyết định đã duyệt và trả PARTIAL khi vượt, không giả lập kết quả Java hoàn
tất. Enhanced-for và labeled controls chưa hỗ trợ; xem
[M2_LOOP_CFG_CHANGE.md](acceptance/M2_LOOP_CFG_CHANGE.md).

Cập nhật M2 labeled flow: statement IR giữ riêng label khai báo và target label;
CFG builder resolve break/continue bằng lexical named-target maps. Vì vậy outer
continue từ loop lồng đi tới condition/update của loop được gọi tên, còn labeled
block break đi tới successor ngoài block. Enhanced-for vẫn chưa hỗ trợ; xem
[M2_LABELED_CFG_CHANGE.md](acceptance/M2_LABELED_CFG_CHANGE.md).

Object/null tạm hoãn theo yêu cầu mới; frontend báo `UNSUPPORTED_OBJECT_NULL`
khi gặp reference ngoài phạm vi. Hiện từ chối trước execution, chưa hỗ trợ chạy
qua nhánh primitive của method có object rồi chỉ dừng lúc chạm nhánh object.

`CfgBuilder` dispatch theo statement kind qua handler registry. `ExpressionLowerer` tạo typed expression IR, bảo toàn Java evaluation order và short-circuit. `LoopLowerer` xử lý for/enhanced-for/while/do; `AbruptFlowResolver` nối break/continue/return/throw bằng lexical context object, không static stack.

Mỗi edge có loại `TRUE`, `FALSE`, `NORMAL`, `BACK`, `BREAK`, `CONTINUE`, `RETURN`, `THROW`; successors luôn là ordered immutable list. Unsupported syntax tạo `UnsupportedOp` + diagnostic, không exception mơ hồ. Giải quyết RC-5/6 và cho phép mở rộng Java mới cục bộ.

## Symbolic state

```text
ExecutionState {
  locals: PersistentMap<BindingId, SymValue>
  heap: PersistentMap<ObjectId, ObjectRecord>
  arrays: PersistentMap<ArrayId, ArrayRecord(type, componentType, length,
                                              concreteElements, symbolicContent,
                                              allocationSource, version)>
  statics: PersistentMap<FieldBindingId, SymValue>
  pathCondition: PersistentVector<Constraint>
  callMocks: PersistentVector<MockCall>
  provenance: StateId
}
```

State **immutable/persistent**. Mỗi CFG step nhận `S_n` và trả `StepResult(S_n+1, constraints, events)`. Fork nhánh chia sẻ cấu trúc cũ; assignment tạo version mới. Reference là `Null | ObjectId(kind)`; `ArrayId` và `CollectionId` là typed ObjectId, không sentinel số. Field location là `(ObjectId, FieldId)`, static location là `FieldId`, local là scoped `BindingId`. Array update tạo version mới; length độc lập với capacity. List state keyed theo `CollectionId`, không owner type string, để hai List cùng kiểu không dùng chung state. Những invariant này phải được tests xác nhận trước khi công nhận RC-4/5 đã xử lý.

Trong M3, áp dụng một hợp đồng reference chung: `RefValue` là Null hoặc typed `ObjectId`; `ArrayId`/`CollectionId` là các kind của identity này, không phải key tên text. Input pool, allocations, literals/derived values cần ID ổn định và provenance riêng; content terms không cấp identity. Graph/model/replay giữ alias qua cùng ID. Chi tiết và giới hạn hiện hành ở [M3_REFERENCE_PLAN_20260928.md](acceptance/M3_REFERENCE_PLAN_20260928.md). Đây là thiết kế đích, chưa chứng nhận implementation.

`ArrayId` là identity riêng của array object trong namespace reference chung, không là tên biến hay nội dung. `ArrayRecord` có một length cho **chính object đó**; phần tử là primitive typed hoặc `RefValue(ArrayId|Null)` nếu component là array. `a=b` rebind local, `a[i]=v` ghi version mới của record có cùng ArrayId; hai reference tới cùng ID nhìn thấy cùng update. Với outer array của `int[][]`, hai phần tử có thể cùng trỏ inner ArrayId hoặc null, và mỗi inner record có length khác. Cách lưu này là đích thiết kế trong [Array plan](acceptance/M3_ARRAY_PLAN_20260928.md); mảng nhiều chiều vẫn chờ scope/budget/oracle review theo D10.

## Ranh giới module

```text
jcat-project-contracts   Artifact IDs, schemas, service DTO/versioning
jcat-java-frontend       JDT adapter, ProjectEnvironment, SemanticIndex
jcat-cfg-domain          CFG/typed expression IR, lowering, validation
jcat-symbolic-domain     immutable state, Java semantic rules, path execution
jcat-solver-api          solver-neutral terms, model requests/results
jcat-solver-z3           Z3 encoding only
jcat-values              typed ModelValue, value graph, canonical encoding contract
jcat-mocking-domain      call-boundary policy, MockCall planning
jcat-driver-java         relocation, instrumentation, Mockito source generation
jcat-orchestrator        deterministic path scheduling and pipeline lifecycle
upload-project           storage/index API; no CFG/Z3 knowledge
unit-testing             job API/result retrieval; no JDT/Z3 internals
```

Domain modules không import JDT hoặc Z3. Frontend đổi JDT AST/bindings thành semantic IR; Z3 adapter đổi solver-neutral terms thành Z3. Điều này cho phép test Java semantics không cần native Z3 và giải quyết việc logic đang dàn khắp AST wrapper classes.

Đây là các ranh giới logic, không phải yêu cầu tạo ngay 12 Maven modules. Bắt đầu bằng packages với dependency tests; tách build artifact khi boundary ổn định. Solver API/domain chỉ dùng semantic IDs, terms và values. Z3 adapter phụ thuộc solver API; frontend phụ thuộc domain DTO; driver phụ thuộc values/mock plan; orchestrator lắp các adapter qua interface. Không domain nào phụ thuộc service, frontend hay native context. `RunContext` sở hữu solver context, seed, deadlines và resource handles; đóng trong `finally`/scoped lifecycle khi thành công, lỗi hoặc hủy job.

## Type/expression extension

- `JavaFeatureProfile` chọn Java release và feature handlers.
- `StatementLowerer`, `ExpressionSemantics`, `LibraryModel`, `AnnotationInterpreter` là registries có thứ tự rõ và conflict validation.
- Annotation chưa biết mặc định là metadata, không phá parse; Lombok/generated code được xử lý qua configured generated sources hoặc explicit plugin.
- Library model khai báo signature bằng binding key (owner + name + descriptor), không `toString()`.
- Dispatch phải kiểm tra owner hierarchy, descriptor, invocation kind và generic type metadata; receiver là `ValueRef`, không class-name string. Negative tests cho custom `size/get` bắt buộc.
- Mỗi feature mới thêm golden frontend test, CFG snapshot, symbolic equivalence test và driver compile test; không sửa switch ở nhiều lớp.

Giải quyết RC-2/3 và yêu cầu hỗ trợ Java/annotation mới.

### String symbolic — hướng thiết kế M3

Chi tiết và điều kiện chọn backend ở [String sequence plan](acceptance/M3_STRING_SEQUENCE_PLAN_20260928.md) và [báo cáo phân tích](STRING_SYMBOLIC_ARCHITECTURE_PROPOSAL_20260928.md). Frontend dùng resolved binding để hạ `TypedInvoke(owner,name,descriptor,kind)`; `StringOp` giữ receiver/arguments có thứ tự và source ID. CFG xử lý evaluation, null, bounds và target exception; domain giữ `StringTerm` immutable, solver-neutral. Local `BindingId → RefValue(ObjectId|Null)`, heap `ObjectId → StringRecord(concrete UTF-16 units, StringTerm, provenance)`; gán local rebind reference, phép tạo String trả content mới và identity theo policy Java 11 được review. `equals` so content, `==` so identity. Z3 adapter **đề xuất** dùng generic `Seq<BV16>` với bridge signed BV32 index ↔ Z3 Int; chỉ chọn sau probe Java 11/Z3 pin. Model decode trả typed UTF-16 units qua ba encoder; UNKNOWN/ERROR không biến thành null. Những method ngoài bốn signatures M3 cần scope/oracle review riêng; handler legacy không là oracle.

### Array symbolic — hướng thiết kế M3 và candidate nhiều chiều

[Array plan](acceptance/M3_ARRAY_PLAN_20260928.md) và [báo cáo phân tích](ARRAY_SYMBOLIC_ARCHITECTURE_REPORT_20260928.md) xác định ranh giới: JDT binding/type và source ID → typed allocate/read/element-location/write/length IR → CFG Java evaluation order, null/bounds/negative-size edges → `ArrayRecord` cùng solver-neutral `Select/Store` → Z3 adapter → typed graph/ba encoder/replay. `Select` trả primitive hoặc reference tới inner ArrayId; Z3 array total không thay guard Java bounds. Source/runtime materializer nhiều chiều cần cấp phát mọi array object rồi nối cạnh reference để giữ jagged length và alias. M3 chỉ triển khai/đánh giá mảng integral một chiều theo D10; phần nhiều chiều và total object budget là candidate cần review trước khi ghi supported. Không dùng mutable AST memory, key tên text hay một Z3 array lồng nhau thay Java heap identity.

### Wrapper symbolic — Integer trong M3, các kiểu khác theo scope

[Wrapper plan](acceptance/M3_WRAPPER_PLAN_20260928.md) dùng cùng `RefValue(ObjectId|Null)` và `BoxedRecord(wrapperClass, typed primitive payload, provenance)`. `Integer` payload là signed BV32, Boolean là Bool candidate, Double cần FP64/raw bits và vẫn ngoài D01/v1. Boxing/unboxing là typed IR/CFG steps có Java conversion order và null NPE path; `==` so reference ID, value operations/`equals` dùng payload theo exact Java 11 API và runtime type. JDT `SimpleType` là syntax/type node, không phải Z3 sort; legacy helper chỉ tạo String sequence. M3 closure chỉ claim `List<Integer>` value/null/unboxing trong profile đã duyệt, không tự claim cache/boxed identity hay toàn bộ wrapper method set.

## Mock và package relocation

`MockPlanner` nhận typed `InvokeOp`; policy quyết định inline modeled call, execute pure method, hay mock boundary. Return sort đến từ resolved signature. Driver generator tiêu thụ immutable `MockPlan`; không sửa method AST hoặc thêm fake parameter. Static, constructor và instance mocking là strategy riêng. Giải quyết RC-7.

Policy D07 đã duyệt: library model allowlist → inline project-local method thuộc capability set → explicit mock rule → `UNSUPPORTED`. Không tự chạy arbitrary call để suy semantics; concrete execution chỉ trong worker được cô lập theo policy. Constructor mocking/side-effect inference nằm ngoài v1; hai mock corpus cases dùng mock rule và fixture có type rõ.

`RelocationPlanner` tạo `RelocationMap<OriginalQualifiedName, ClonedQualifiedName>` từ source roots và semantic index. `JavaSourceRewriter` áp dụng map theo AST binding cho package/import/qualified reference; driver và reflection dùng cùng map. Không regex package/trace. Instrumentation emit `NodeId`, nên trace join trực tiếp bằng ID. Giải quyết RC-8.

Phần đo nhánh M2 đã có adapter `BranchInstrumentation` chọn vị trí từ AST gốc trong registry, không từ danh sách quyết định của interpreter. Adapter chèn wrapper boolean bằng source spans vào bản sao riêng, giữ AST/source snapshot không đổi; không regex rewrite hay resolve binding trên node copy. `JavaBranchReplay` dùng JVM riêng với compile/replay receipts, so chuỗi sự kiện đo được với tập quyết định mô hình tương ứng. Phạm vi hiện tại là if/ternary/short-circuit, bỏ qua constant controls có công bố để tránh thay compile-time semantics. Chưa phải CFG đầy đủ, trace mọi quyết định, relocation hoặc M5 completion; xem [M2_TRACE_CHANGE.md](acceptance/M2_TRACE_CHANGE.md).

## Determinism contract

- canonical project-relative paths; UTF-8; normalized line endings;
- sort files, methods, CFG edges, paths, mocks và constraints bằng stable ID;
- không dùng iteration order của `HashMap/HashSet`; không static mutable run state;
- symbol names từ stable IDs, không process-global counters;
- fixed Z3 random seed/timeout/config; model normalization và deterministic tie-break cho unconstrained values;
- timestamp/duration nằm trong runtime telemetry, không nằm trong canonical artifact hash;
- mỗi result ghi tool/JDT/Z3 versions, config hash, project snapshot hash và seed.

Giải quyết trực tiếp RC-5 và yêu cầu nghiên cứu reproducible.

Canonical artifact không chứa JobId/runtime path hoặc native object identity. Cùng snapshot/config/toolchain và execution không bị timeout phải tái lập được. Canonicalization chỉ sort tập không có thứ tự; không đổi thứ tự argument, side effects, mock occurrences hoặc CFG edges mang semantics. Fixed seed là điều kiện cần, không đủ: model selection cần stable policy trong bounded domain; không chứng nhận deterministic pass cho `UNKNOWN`/timeout.

## Hợp đồng giữa hai service

Upload trả `ProjectSnapshotId` và `MethodId`; artifact store quản lý manifest versioned. Unit-testing gửi `{snapshotId, methodId, coverage, engineConfigHash}` và nhận `JobId`; không chia sẻ cwd/path hard-coded. Service chỉ trao opaque IDs + schemas, còn orchestrator resolve artifact. Giải quyết RC-9.

Job lifecycle: `QUEUED → RUNNING → COMPLETED | PARTIAL | FAILED | CANCELLED`. `COMPLETED` chỉ mô tả job, không tự gán semantic pass; result có stage statuses và diagnostics riêng. Mỗi artifact có schemaVersion, snapshot/config/tool hashes, run provenance và checksum. Unknown schema major bị từ chối. Từng worker dùng workspace riêng, không chia sẻ output filenames; retry không ghi đè run trước.

## Model materialization và result contract

Triển khai bước đầu A05 tại M2: `RunReport` thuộc lớp báo cáo, nhận stage callbacks từ `JavaReplay`; `ConcolicExplorer.TestInput` giữ producer query index (-1 cho seed), không đổi thứ tự tìm input. CLI emit `run-status.json` cho mỗi output mới, gồm 5 verdicts cùng compile/replay và query provenance. Process PASS chỉ là orchestration hoàn tất, không thay OS receipt; solver PASS là các query đã chạy đều SAT/UNSAT, không có nghĩa đã sinh test cho UNSAT. Oracle vẫn PARTIAL sau replay PASS cho tới khi có branch trace độc lập. Metadata/hashes/full bundle vẫn ngoài schema nội bộ này; xem [M2_STAGES_CHANGE.md](acceptance/M2_STAGES_CHANGE.md).

Solver adapter phải trả `ModelValue` typed (`IntValue`, `BoolValue`, `StringValue`, `ArrayValue`, `ListValue`, `ObjectRefValue`, `NullValue`) thay vì Java-source string. Runtime materializer, source emitter và canonical JSON encoder là ba consumer độc lập của cùng value. Mỗi conversion trả diagnostic có type/path/provenance; không thay lỗi parse bằng `null` im lặng. Empty, null và unresolved là ba trạng thái khác nhau. Boundary này giải quyết RC-11 và array identity reporting.

## Kết quả spike đối với thiết kế

- Snapshot semantic trước `copySubtree` đã phục hồi String/List dispatch ở ba case mục tiêu. Điều này xác nhận giá trị của `SemanticRefs`, nhưng JDT node property chỉ nên là adapter chuyển tiếp.
- Snapshot phục hồi owner cho String; nhánh tên `List.size` mục tiêu đã đi qua solver nhưng chưa guard signature/owner và còn lỗi materialization. Library dispatch, state identity và value codec phải có bộ test riêng.
- Constraint accumulator với identity `true` đã loại bỏ NPE enhanced-for. Kiến trúc mới nên biểu diễn path condition bằng collection/monoid có identity, không dùng nullable formula lifecycle.
- Chưa có bằng chứng spike cho heap/alias correctness, mock plan, relocation, service contract hay concurrency.

## Kế hoạch chuyển đổi

Danh sách dưới là các capability cần chuyển, không phải thứ tự chạy cứng. Dependency order và vertical slices có gate đã được chốt thành đề xuất tại [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md); contract/solver API/value codec được dựng sớm cùng primitive slice để tránh port core trước khi có boundary kiểm thử.

1. **Đóng băng hành vi và corpus.** Thu thập representative methods cho primitive/String/array/object/loops/ternary/mock/package. Record outputs nhưng phân loại expected-correct vs known-bug.
2. **ProjectEnvironment + SemanticIndex.** Batch parse cùng build config; thêm binding completeness report. Đây là prerequisite vì RC-2 khuếch đại RC-1.
3. **Typed expression IR + CFG mới.** Giữ SourceRef bằng ID/provenance, port lowering từ `KNOWLEDGE_EXTRACTED.md`; chạy CFG snapshots song song engine cũ.
4. **Immutable symbolic core.** Port primitive/branch trước, sau đó String, arrays/collections, object heap. Differential-test constraints và concrete outcomes.
5. **Solver boundary.** Chuyển encoding sang solver-neutral terms + Z3 adapter; chốt Java numeric semantics và deterministic model policy.
6. **Typed model-value codec.** Tách solver model khỏi Java literal và canonical JSON; bắt buộc round-trip tests cho primitive, array, List, null và object reference.
7. **MockPlanner + driver.** Port expected-type fallbacks chỉ như diagnostics recovery; dùng signature binding và `RelocationMap`; compile generated drivers trong test.
8. **Versioned service contracts.** Thay path/JSON coupling bằng snapshot/method/job IDs; adapter tạm thời đọc artifact cũ.
9. **Cutover theo capability.** Route chỉ các method đã vượt gate. Unsupported mặc định trả diagnostic; legacy comparison/fallback chỉ bật explicit và luôn ghi engine/version, không tính vào new-engine acceptance. Chỉ bỏ mutable AST engine sau gate project thật và phê duyệt cutover riêng.

### Giữ nguyên về tri thức, viết lại về implementation

- **Giữ:** coverage intent, lowering semantics, branch negation, array bounds/length, String/char rules (sau khi cấu hình hóa), mock call metadata, literal escaping, isolated clone intent.
- **Viết lại bắt buộc:** AST copy/mutation, parser setup, `MemoryModel`, global static run state, string-based type dispatch, regex relocation/trace, file-path service contract.
- **Có thể bọc tạm:** Z3 native loading, concrete process runner và JSON reader, miễn đặt sau interface và thêm deterministic metadata.

Mọi hạng mục trên ánh xạ đến ít nhất một root cause đã xác minh; không có module nào được đề xuất chỉ vì “sạch” về lý thuyết.
