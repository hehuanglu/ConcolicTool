# JCAT behavior corpus manifest

## Capture protocol

Captured on 2026-09-02 with Java 11, JDT 3.33.0 and bundled Z3 4.16.0 (arm64 macOS), using branch coverage. All cases are intentionally small **synthetic cases** because the corpus targets one semantic feature/root cause at a time.

The CFG module and upload service both build successfully with `mvn -DskipTests package`. The upload HTTP service cannot bind a socket in this sandbox (`SocketException: Operation not permitted`; see `corpus/upload-service-run-log.txt`), so transport/storage upload could not be executed. For every case, the uploaded-file precondition was reproduced in an isolated Maven-style `src/main/java` tree and the real unit-testing entrypoint `ConcolicTestingWithStub4Libs.runFullConcolic` was run through clone/instrument/compile/execute. This limitation is material: statuses below describe the **legacy engine pipeline after upload**, not a successful HTTP round-trip.

The legacy engine does not expose CFG nodes/edges, enumerated paths, full solved constraints, or mock plan as serializable artifacts. Their JSON files therefore state `captureStatus: not-emitted-by-legacy-pipeline` and point to `run-log.txt`; no output was invented. `driver.java` and concrete trace are copied from the engine's own fixed output locations.

Result classification is strict: if the engine logs an internal `HỆ THỐNG CRASH`, driver/instrumented-class compilation failure, outer exception, or timeout, the case is `crash`/`timeout` even when the legacy method catches the error and exits 0 with `CORPUS_RESULT`.

## Cases

| case-id | category | related root cause | result | proposed label | abnormal notes |
|---|---|---|---|---|---|
| `primitive-basic` | primitive | RC-3, RC-5 | success | `expected-correct — needs-review-by-user` | Three inputs returned; initial random input varies between invocations. Clone's preliminary wildcard `javac` reports exit 2 but later driver execution succeeds. |
| `primitive-overflow` | primitive | RC-4 | success | `known-bug — needs-review-by-user` | Only input `8` returned and overflow branch was not demonstrated. Integer semantics mix Int/BitVec; review against Java 32-bit overflow. |
| `string-basic` | String | RC-2, RC-3 | crash | `known-bug — needs-review-by-user` | Repeated internal crash: `Method invocation has no method namelength`; method still returns partial data. |
| `string-substring` | String | RC-2, RC-3 | crash | `known-bug — needs-review-by-user` | Same binding/receiver dispatch failure at `length`; substring/equals behavior is not reliably reached. |
| `array-index` | array/collection | RC-4 | success | `known-bug — needs-review-by-user` | Result prints Java array identity (`[I@...`), an explicitly non-deterministic representation; bounds behavior requires review. |
| `list-get-size` | array/collection | RC-3, RC-4 | crash | `known-bug — needs-review-by-user` | Internal crash `Method invocation has no method namesize`; partial list results still returned. |
| `object-field-basic` | object/field | RC-4 | success | `known-bug — needs-review-by-user` | One input returned, but field is folded through name-based mutable memory; no proof field identity was modeled. |
| `object-alias-shadow` | object/field | RC-4 | success | `known-bug — needs-review-by-user` | Alias + parameter/field name collision returns one input; engine memory has no heap/alias identity. |
| `loop-for-while` | loop | RC-1, RC-5 | success | `expected-correct — needs-review-by-user` | One concrete input returned; loop/path completeness needs researcher review. |
| `loop-enhanced-for` | loop | RC-1, RC-4 | crash | `known-bug — needs-review-by-user` | Repeated NPE after enhanced-for lowering and `Invalid array format`; partial `[array, null]` result. |
| `ternary-return` | ternary/logical | RC-1 | success | `expected-correct — needs-review-by-user` | Both ternary arms observed via inputs `8` and `0`; copied/synthetic condition still lacks binding snapshot. |
| `logical-assignment` | ternary/logical | RC-1, RC-6 | crash | `known-bug — needs-review-by-user` | Generated/instrumented source repeatedly fails compilation (`cannot find symbol`), then serious class compile failure. |
| `mock-static` | mock/call boundary | RC-7 | crash | `known-bug — needs-review-by-user` | Clone loses/rewrites sibling `ExternalApi` incorrectly; instrumented class cannot compile and no tests are returned. |
| `mock-object-return` | mock/call boundary | RC-7 | crash | `known-bug — needs-review-by-user` | Generated clone has invalid constructor/missing symbols; object-return mock path is not supported. |
| `package-basic` | package relocation | RC-8 | success | `expected-correct — needs-review-by-user` | Single package case returns one input, though preliminary wildcard compile exits 2. |
| `nested-source-root` | package relocation | RC-8 | crash | `known-bug — needs-review-by-user` | Relocated main source retains `import app.shared.Helper`; cloned namespace is not reflected in import and compilation fails. |
| `repeated-primitive-basic` | determinism | RC-5 | success (2 runs), non-deterministic output | `known-bug — needs-review-by-user` | Run 1 begins `[8,false]`; run 2 begins `[8,true]`. Driver source is byte-identical, concrete traces differ. |

## Aggregate result

- 17 cases total: 9 process-level engine successes (including the two-run determinism case) and 8 strict crashes.
- 0 timeouts.
- HTTP upload stage: infrastructure-blocked before request handling; engine runs used the same source-file precondition directly.
- Every requested category has two cases; determinism has a separate seventeenth case.

## Non-deterministic cases

### `repeated-primitive-basic`

Two fresh JVM runs used identical source, method, coverage criterion and engine configuration:

- run 1: `CORPUS_RESULT=[[8, false], [0, true], [11, true]]`
- run 2: `CORPUS_RESULT=[[8, true], [0, false], [11, true]]`
- `driver-1.java` versus `driver-2.java`: byte-identical (`driver.diff` is empty)
- `trace-1.txt` versus `trace-2.txt`: different (`trace.diff`)

This is direct evidence for RC-5 at the initial random-input/concrete-trace layer. Complete path order and solver constraint comparison is unavailable because the engine does not emit those artifacts. Logs are retained separately rather than normalized, so timestamps and all raw diagnostic evidence remain inspectable.

### Other observed unstable representations

`array-index` and `loop-enhanced-for` print arrays through default Java identity strings such as `[I@15f8701f`; these values are process-dependent. They are evidence of non-canonical reporting, but were not independently rerun and therefore are not promoted to confirmed two-run non-deterministic cases.

## Researcher review checklist

No proposed label above is final. Please review especially:

1. whether Java integer overflow must be modeled exactly or bounded mathematically;
2. whether partial results after an internally caught exception count as usable research output;
3. expected path completeness for loops and arrays;
4. policy for external/project-local calls versus Mockito boundaries;
5. whether transport-level upload must be repeated in an environment that permits socket binding before this corpus is accepted as fully end-to-end.
