# JCAT — Kế hoạch Diagnostic Foundation (DGN-1)

Ngày: 2026-09-30.  
Trạng thái: kế hoạch triển khai; chưa phải evidence, không thay đổi milestone
acceptance hoặc cấp quyền M6/M7.

## 1. Mục tiêu và vị trí ưu tiên

Xây một hệ thống chẩn đoán có bằng chứng để khi một run không hoàn tất, hệ thống
phân biệt được: lỗi hạ tầng, lỗi frontend/CFG, lỗi symbolic/solver, lỗi symbolic
heap/memory, lỗi materialization/driver/trace, thiếu coverage do bound, và giới
hạn của thuật toán khám phá. Hệ thống không được biến `PARTIAL`, `UNSUPPORTED`,
hoặc bằng chứng thiếu thành một lỗi Java/solver giả định.

**Ưu tiên: P1 trước mọi lần kiểm thử với project/data thực.** Công việc có thể
song song với các lát cắt M3 không đụng reporting, nhưng một run trên data thực
không được xem là sẵn sàng chẩn đoán nếu DGN-1 chưa đạt. DGN-1 không là M3/M4/M5
closure, không thay các gate A01–A12, và không đổi bounds/profile Java 11.

## 2. Gate hoàn thành DGN-1

Đạt `DGN-1_FOUNDATION_READY` khi và chỉ khi tất cả mục dưới đây đúng:

1. Mọi run mới emit `failure-events.jsonl` append-only và `run-status.json`
   summary theo schema versioned; run thành công có ledger rỗng hợp lệ.
2. Có verdict độc lập cho các stage: `SYSTEM`, `INPUT`, `FRONTEND`, `LOWERING`,
   `CFG`, `EXPLORATION`, `SOLVER`, `SYMBOLIC_HEAP`, `MATERIALIZATION`, `DRIVER`,
   `TRACE`, `COVERAGE`, `ORACLE`, `EVIDENCE`.
3. Triển khai và kiểm thử các mã P1 tại §4; exception thô không được là output
   chẩn đoán duy nhất tại các ranh giới đã chọn.
4. Validator độc lập từ chối ledger thiếu evidence, stage transition sai, causal
   chain vòng, summary mâu thuẫn, hay `PASS` không có artifact bắt buộc.
5. Negative controls xác nhận cả **mã đúng** và **không có nguyên nhân giả**;
   ít nhất có controls cho solver-prefix mismatch, loop bound, malformed/missing
   trace, driver compile failure, artifact write/hash failure, và detector
   contradiction.
6. Một run bounded-loop theo §6 giữ `PARTIAL`, không nhận coverage credit, và
   không tuyên bố infeasible; source Java witness được ghi tách với diagnosis.
7. Full regression phù hợp với vùng code đã đổi và checker controls chạy từ exact
   build đó; protected snapshots được verify trước/sau theo workflow hiện hành.

Khi DGN-1 đạt, có thể bắt đầu test data thực với khả năng triage tối thiểu. Các
mã P2/P3 chưa làm không chặn gate này; chúng phải luôn được ghi là backlog, không
được giả là coverage hoàn chỉnh của taxonomy.

## 3. Phân loại kết quả bắt buộc

Mỗi stage dùng đúng một verdict:

`PASS | FAIL | PARTIAL | UNSUPPORTED | NOT_RUN`.

- `FAIL`: vi phạm hợp đồng thuộc profile đã hỗ trợ.
- `PARTIAL`: có tiến trình nhưng chạm budget/bound hoặc chưa đủ bằng chứng; không
  chứng minh nhánh infeasible.
- `UNSUPPORTED`: ngoài profile công bố, kèm capability/source reference.
- `NOT_RUN`: bị ngăn bởi stage trước, liên kết event nguyên nhân.
- `PASS`: chỉ pass stage đó, không là semantic/milestone certification.

Event có `classification` độc lập với verdict: `SYSTEM_FAILURE`,
`PRODUCT_DEFECT`, `ALGORITHM_LIMITATION_SUSPECTED`, `ALGORITHM_LIMITATION_CONFIRMED`,
`USER_INPUT`, `UNSUPPORTED`, hoặc `DIAGNOSTIC_INSUFFICIENT_EVIDENCE`.

## 4. Taxonomy theo mức ưu tiên

### P1 — bắt buộc cho DGN-1

| Nhóm | Mã cần có | Verdict thông thường |
|---|---|---|
| System | `SYS-001 BOOTSTRAP_FAILED`, `SYS-002 UNEXPECTED_EXCEPTION`, `SYS-003 DEADLINE_EXCEEDED`, `SYS-004 CANCELLED` | FAIL/PARTIAL |
| Frontend/IR/CFG | `FRT-001 PARSE_DIAGNOSTIC`, `FRT-002 BINDING_UNRESOLVED`, `LOW-001 UNSUPPORTED_SYNTAX`, `LOW-003 LOWERING_INVARIANT_BROKEN`, `CFG-001 MALFORMED_GRAPH`, `CFG-004 EXECUTION_GRAPH_MISMATCH` | FAIL/UNSUPPORTED |
| Exploration | `EXP-001 PATH_LIMIT_REACHED`, `EXP-002 LOOP_BOUND_REACHED`, `EXP-003 CALL_DEPTH_BOUND_REACHED`, `EXP-005 ALGORITHM_LIMITATION_SUSPECTED` | PARTIAL |
| Symbolic/solver | `SYM-001 ILLEGAL_TERM`, `SYM-002 SORT_MISMATCH`, `SYM-003 CONSTRAINT_BUILD_FAILED`, `SYM-004 SYMBOLIC_CONCRETE_DIVERGENCE`, `SOL-001 NATIVE_LOAD_FAILED`, `SOL-002 SOLVER_ERROR`, `SOL-003 SOLVER_UNKNOWN`, `SOL-004 MODEL_DECODE_FAILED`, `SOL-005 SAT_PREFIX_REPLAY_MISMATCH` | FAIL/PARTIAL |
| Memory | `MEM-001 DANGLING_REFERENCE`, `MEM-002 TYPE_CONTRACT_VIOLATION`, `MEM-003 ALIAS_INVARIANT_BROKEN`, `MEM-004 STATE_LEAK_BETWEEN_PATHS` | FAIL |
| Materialize/replay/trace | `MAT-001 MODEL_VALUE_OUT_OF_DOMAIN`, `MAT-003 GENERATED_INPUT_INVALID`, `DRV-001 DRIVER_GENERATION_FAILED`, `DRV-002 DRIVER_COMPILE_FAILED`, `DRV-003 DRIVER_PROCESS_FAILED`, `TRC-001 INSTRUMENTATION_FAILED`, `TRC-002 TRACE_MISSING`, `TRC-004 CFG_TRACE_MISMATCH` | FAIL |
| Coverage/evidence | `COV-001 GOAL_NOT_WITNESSED`, `COV-002 BOUNDED_PATH_NOT_CREDITED`, `EVD-001 OUTPUT_CREATE_FAILED`, `EVD-002 ARTIFACT_WRITE_FAILED`, `EVD-003 ARTIFACT_HASH_MISMATCH`, `EVD-005 REQUIRED_ARTIFACT_MISSING` | PARTIAL/FAIL |
| Diagnosis | `DIA-001 CLASSIFICATION_CONFLICT`, `DIA-002 INSUFFICIENT_EVIDENCE`, `DIA-003 DETECTOR_FAILURE` | FAIL/PARTIAL |

### P2 — sau DGN-1, trước khi mở rộng profile lớn

`INP-*` cho request/snapshot/method selection chi tiết; `EXP-004`
duplicate-state exhaustion; `MEM-005` value-graph serialization; `MAT-002`
unsupported materialization; `DRV-004` timeout; `TRC-003` trace-order mismatch;
`COV-003` coverage-accounting invariant; `ORC-001..004` và `EVD-004` manifest
invalid.

### P3 — hoàn thiện tool, không là điều kiện DGN-1

Taxonomy chuyên biệt theo thư viện/capability (String, array, List, mock), error
aggregation/dedup xuyên nhiều workers, dashboard/trend analytics, repair hints,
và correlation với HTTP/service lifecycle M6.

Mã đã phát hành không đổi nghĩa. Mở rộng chỉ append; không tái sử dụng mã cũ.

## 5. Hợp đồng Failure Ledger v1

Mỗi output run mới có `failure-events.jsonl`; mỗi dòng là một JSON object, ghi
theo thứ tự thời gian và không sửa/xóa event cũ. `run-status.json` chỉ tóm tắt,
không thay source evidence.

```json
{
  "schemaVersion": 1,
  "eventId": "run-123/event-004",
  "runId": "run-123",
  "inputId": "input-2",
  "queryId": "query-8",
  "stage": "EXPLORATION",
  "code": "EXP-002",
  "verdict": "PARTIAL",
  "classification": "ALGORITHM_LIMITATION_SUSPECTED",
  "severity": "WARNING",
  "confidence": "CONFIRMED",
  "message": "Loop iteration bound reached.",
  "causeEventIds": [],
  "evidence": {
    "cfgNodeId": "...",
    "artifactPaths": ["bounded-0/model-trace.txt", "bounded-0/bound.txt"]
  },
  "detectorVersion": "failure-taxonomy-v1"
}
```

Bắt buộc: `runId`, `eventId`, `stage`, `code`, `verdict`, `classification`,
`confidence`, `detectorVersion`, và evidence path tương đối. Event `FAIL` phải
có raw exception/diagnostic receipt; event `PARTIAL` phải có bound/budget/unknown
receipt; event `NOT_RUN` phải trỏ event nguyên nhân.

`run-status.json` thêm `primaryFailure`, `failureCounts`, `diagnosticStatus` và
danh sách `notRunCauses`; giữ nguyên các stage verdict cũ để không phá consumer
hiện hành trong cùng revision.

## 6. Quy tắc loop và giới hạn thuật toán

`EXP-002` là event chuẩn khi vượt loop bound. Nó không là engine bug, không tạo
value/outcome/replay giả và không cho edge witness credit.

Chỉ emit `EXP-005` khi cùng run có bound receipt và một goal liên quan còn
`NOT_WITNESSED`. `classification` mặc định là `ALGORITHM_LIMITATION_SUSPECTED`.
Chỉ nâng `ALGORITHM_LIMITATION_CONFIRMED` khi có đủ bốn bằng chứng:

1. `EXP-002` tại loop node liên quan;
2. coverage report còn missing goal;
3. Java replay độc lập với một concrete input trong profile đi qua goal đó;
4. source/config/CFG hashes của witness khớp run cần chẩn đoán.

Không được gán `EXP-005` chỉ vì solver `UNSAT`, queue rỗng, hay một trace bị
thiếu. Khi evidence không đủ, emit `DIA-002` thay vì phỏng đoán.

Fixture bắt buộc: `counted(int x)` với `while (i < x) i++` và nhánh `i == 3` sau
loop. Giữ seed/bound hiện hành; control phải chứng minh Java `x=3` reach được
nhánh nhưng một candidate model lớn có thể chạm bound. Expected diagnosis là
`EXP-002`, `COV-001`, `COV-002`, cộng `EXP-005` chỉ sau khi witness contract đủ.

## 7. Chống chẩn đoán sai

1. **Evidence trước conclusion.** Không có model/trace/log bắt buộc thì emit
   `DIA-002`, không đoán solver/algorithm/root cause.
2. **Cause chain bất biến.** Không catch lỗi upstream rồi đổi thành generic
   downstream error; `NOT_RUN` trỏ tới event chặn nó.
3. **Detector độc lập.** `SOL-005` cần SAT result + concrete prefix mismatch;
   `TRC-004` cần cả expected và actual trace; `EXP-005` theo §6.
4. **Validator phát hiện mâu thuẫn.** `SOLVER=PASS` thiếu model, `COVERAGE=PASS`
   có `NOT_WITNESSED`, event PASS có evidence thiếu, causal cycle, hoặc summary
   khác ledger phải tạo `DIA-001` và run không được clean-pass.
5. **Raw-first.** Giữ stdout/stderr, exception class/stack trace, SMT/query,
   concrete input, trace và hashes; human-readable message không là evidence
   duy nhất.
6. **Negative controls.** Mỗi detector P1 cần control đúng, control gần kề, và
   control gây evidence thiếu; assert event code, verdict, stage, evidence và
   absence của mã sai.
7. **Versioned interpretation.** Ghi `schemaVersion` và `detectorVersion`; không
   diễn giải lại ledger cũ bằng detector mới mà không tạo run/validation mới.

## 8. Thứ tự implement

1. Snapshot protected roots và current dirty/source/config/toolchain identity;
   capture draft của schema, classes, tests và validators trước first red.
2. Tạo immutable `FailureCode`, `FailureEvent`, `DiagnosticConfidence`,
   `FailureLedger`, stage transition policy và JSON writer trong reporting/domain.
3. Implement `DiagnosticValidator` độc lập; test schema, causal chain, artifact
   path, stage transitions và contradiction trước khi instrument toàn pipeline.
4. Instrument boundaries: CLI lifecycle → frontend → lowerer → CFG validation →
   explorer → solver → symbolic heap/execution → materialization → Java replay →
   branch replay → artifact writer.
5. Migrate `RunReport` thành summary consumer của ledger. Không xóa raw
   diagnostics hoặc thay exception bằng null/generic PASS.
6. Thêm P1 negative controls và loop witness; mỗi red/green có output mới.
7. Chạy focused regression theo dependency, rồi full JUnit/build và selected CLI
   fixtures từ exact build; kiểm tra stage/CFG/producer validators liên quan.
8. Verify snapshots, publish một change report với limitations/backlog P2/P3,
   và chỉ ghi `DGN-1_FOUNDATION_READY` nếu §2 đủ. Không tự ghi M3/M4/M5 signoff.
