# JCAT DGN-1 P1 — change and validation record (2026-09-30)

## Verdict

**PARTIAL. `DGN-1_FOUNDATION_READY` is not claimed.** The new diagnostic runs and
checkers pass their selected controls, but the full regression gate is red in the
existing List/boxed reference slice. Several P1 code paths still lack the
nearby and missing-evidence negative controls required by plan §7.6. This
document is not M3/M4/M5 closure or Mức B approval.

## Authorization, baseline, and scope

The implementation follows `acceptance/DIAGNOSTIC_FOUNDATION_PLAN_20260930.md`
for P1 only. Required repository documents, M3 workflow, and the
`jcat-evidence-validation` skill were read before edits. Existing dirty changes
were recorded in
`acceptance/runs/dgn-1-20260930-01/preflight/git-status-before.txt` and left
in place. `FINAL_APPROVAL.md` was checked for decision boundaries; this report
records no new approval. No merge, deployment,
cutover, Java semantics, bound, oracle, service API, or M6/M7 work was done.

The preflight directory holds eight protected-root snapshots. Each postflight
`postflight-0` through `postflight-7` ran the skill's `evidence.py verify` with
exit code 0 and `UNCHANGED`; the roots include `corpus/`, `spike-results/`,
`CORPUS_MANIFEST.md`, the legacy CFG source, three saved M2 run trees, and the
reference cache. `docs-start` and `docs-final` are identical (`change_session.py
docs`, exit 0). All DGN runs use new output paths.

`draft-capture/` holds the schema, draft validator/tests, fixture, and captured
source inputs before the first red run. The capture is a declared-input
receipt, not proof that every later edited Java file was individually frozen
before red.

## Implementation

- `finaltool/src/main/java/jcat/reporting/`: P1 `FailureCode`, immutable
  `FailureEvent`, `FailureLedger`, `DiagnosticConfidence`, and
  `StageTransitionPolicy`. The ledger opens a fresh `failure-events.jsonl` and
  appends one schema-v1 event per line. `RunReport` adds diagnostic stage
  verdicts, counts, primary failure, causal `NOT_RUN` references, and a stable
  canonical summary while retaining the existing stage report fields.
- `finaltool/src/main/java/jcat/cli/PrimitiveCheck.java`: P1 boundary events
  for CLI, frontend, lowering, CFG, exploration, solver, execution/heap,
  materialization, driver, trace, coverage, and artifact writing. Query
  constraints, SMT/model/status, raw exceptions, replay traces, bound receipts,
  and producer bundle artifacts are kept. Typed `SOL-005` needs SAT plus a
  concrete prefix mismatch from the same query ID; bare or unrelated SAT maps
  to `DIA-002`. `SOL-003` UNKNOWN and
  bounds stay PARTIAL. `EXP-005` remains SUSPECTED without a matching Java
  witness contract. An output-creation failure uses a fresh sibling diagnostic
  directory where possible.
- `acceptance/harness/validate_diagnostic.py`: independent schema-v1 checker
  for missing/unsafe evidence paths, stage and summary contradictions, causal
  cycles, false clean PASS, and required receipts. The existing stage, CFG,
  and producer checkers were extended for DGN artifacts and bounded call-depth
  receipts while retaining old-bundle compatibility.
- `acceptance/fixtures/dgn1/Counted.java` and `Complete.java`, plus Java and
  Python negative controls. No protected fixture or oracle was changed.

## Red / green and exact-build evidence

All command launch receipts and child exit codes are in the named `phase.json`
or `summary.json`; raw stdout/stderr are adjacent to those receipts.

| Command / case | Exit | Artifact and result |
|---|---:|---|
| `python3 -B acceptance/harness/test_diagnostic_validator.py` before implementation | 1 | `acceptance/runs/dgn-1-20260930-01/red-validator/`; red control |
| `mvn -o ... test -Dtest=DiagnosticFoundationTest#pathLimitHasItsOwnReceiptAndNoLoopDiagnosis` before instrumentation | 1 | `acceptance/runs/dgn-1-20260930-01/red-path-limit/`; missing `EXP-001` |
| `python3 -B acceptance/harness/test_diagnostic_validator.py` after implementation | 0 | `acceptance/runs/dgn-1-20260930-01/green-validator-15/`; 18 controls passed, including unrelated-SAT `SOL-005` and unproved `EXP-005 CONFIRMED` rejection |
| Focused Java `DiagnosticFoundationTest,StageReportingTest,BranchTraceTest,PrimitiveBundleTest` | 0 | `acceptance/runs/dgn-1-20260930-01/focused-green-11/`; fresh final source copy, 29 tests passed including the same-query `SOL-005` assertion. |
| Final product-source full JUnit via `python3 -B acceptance/harness/run_m2.py acceptance/runs/dgn-1-final-build-20260930-07 --maven-repository acceptance/runs/m3-20260928/dependency-cache --build-only` | 1 | `acceptance/runs/dgn-1-final-build-20260930-07/`; 190 tests, 1 failure and 1 error, both `ReferenceSliceTest` List/boxed. Diagnostic tests 13/13, domain compile, boundary scan, and four internal protected-root checks exited 0. All current main Java source files match the `-07` copy; one test assertion was added afterward and is exercised in `focused-green-11`. |
| Four selected CLI runs from the exact `-07` full build (`Complete#classify(I)I` and `Counted#counted(I)I`, each twice) | 0 each | `acceptance/runs/dgn-1-20260930-01/selected-final-v2/`; launch/source/class receipts in `final-v2-capture-*`; `final-classpath-capture-07/` exited 0 |
| `python3 -B acceptance/harness/validate_diagnostic.py RUN` | 0 each | `final-v2-validation-*`; four `VALID` schema-v1 verdicts |
| `python3 -B acceptance/harness/validate_stage_reports.py selected-final-v2 final-v2-stage-check.json` | 0 | 4 reports / 8 inputs, `CONSISTENT_NOT_CERTIFIED` |
| `python3 -B acceptance/harness/validate_cfg_run.py selected-final-v2 final-v2-cfg-check.json` | 0 | 4 runs, zero errors |
| `python3 -B acceptance/harness/validate_producer_bundle.py selected-final-v2 final-v2-producer-check.json` | 0 | 4 runs, integrity consistent; semantic certification not claimed |
| Selected code/verdict/absence assertions | 0 | `final-v2-assertions/`; exact code sets, PARTIAL status, no false `SOL-002`, `SOL-005`, or `TRC-004`, matching repeat hashes |
| `python3 -B acceptance/harness/test_m2_producer_bundle.py selected-final-v2/complete-1 producer-controls-final-v2` | 0 | Seven positive/corruption controls behaved as expected |
| `python3 -B acceptance/harness/test_cfg_evidence.py` on saved M2 CFG matrix | 0 | `acceptance/runs/dgn-1-cfg-controls-20260930-01/`; 11/11 controls passed |
| Output-create collision, then DiagnosticValidator on fresh fallback | 1 expected, 0 | `output-create-control-capture/` and `output-create-control/blocked.diagnostic-*/`; `EVD-001` with valid fallback; original marker preserved |

The first pair of `Counted` selected runs revealed differing byte hashes for
`run-status-canonical.json` because nested map key order was unstable. This is
preserved in `selected-final/` as red repeat evidence. The exact-build
`selected-final-v2/` repeats have matching `producer-semantic.json` SHA-256 values
within each fixture pair: `Complete`
`4bed3d675cf55143efb945ef2fbf0b8856680fe44082f7ed6200472a20272e83`;
`Counted` `0ac86c214b8e2903feae43c17d405a0d1fa5e701a4d68b84ccf5341fbe1e2a1f`.

The eight protected roots were verified again after the `-07` build and
selected replays in `postflight-v2-0` through `postflight-v2-7`; all checks
exited 0 with `UNCHANGED`.

## Selected run verdicts

`Complete` twice: diagnostic PARTIAL with `DIA-002` because the independent
oracle review artifact is not attached. The remaining twelve diagnostic stages
are PASS, with ORACLE and EVIDENCE PARTIAL. This is not a clean PASS.

`Counted` twice: diagnostic PARTIAL. FRONTEND, LOWERING, CFG, SOLVER,
SYMBOLIC_HEAP, MATERIALIZATION, DRIVER, TRACE, INPUT, and SYSTEM are PASS;
EXPLORATION, COVERAGE, ORACLE, and EVIDENCE are PARTIAL. Events are `DIA-002`,
`EXP-002`, `COV-001`, `COV-002`, and `EXP-005` (`SUSPECTED`). The missing
ternary true edge has no witness credit and `infeasibilityProof=NOT_PRODUCED`.
`javac --release 11 -proc:none` and independent `java Counted` both exited 0,
printing `JAVA_WITNESS_COUNTED_X3=1` for `x=3`. The separate witness contract
and final source/config/CFG hash link are in `java-witness-1/` and
`selected-final-v2-witness-link.json`. Source/config/CFG match, but no
producer-owned replay receipt proves that witness traversed the missing goal in
this run, so `EXP-005` is not CONFIRMED.

## Gate §2 and limitations

1. Versioned append-only ledger and compatible run summary: exercised on the
   selected and negative runs; clean-PASS empty-ledger contract tested with a
   synthetic complete artifact set. Real selected runs remain PARTIAL for
   explicit evidence reasons.
2. Fourteen independent stage verdicts: emitted and validator checked.
3. P1 taxonomy/instrumentation: codes and boundary mapping implemented;
   individual negative controls are incomplete for some rare SYS, SYM/MEM,
   CFG, call-depth, and materialization paths.
4. Validator contradictions: 18 controls passed, including missing evidence,
   invalid path, causal cycle, false PASS, stage/summary mismatch.
5. Named negative controls: prefix mismatch, loop bound, missing/malformed
   trace, driver compile failure, artifact write/hash failure, and detector
   contradictions were exercised. Comprehensive adjacent/missing-evidence
   coverage for **every** P1 detector remains incomplete.
6. Counted bounded loop: PARTIAL and no infeasibility or coverage claim;
   independent Java witness kept separately.
7. Exact-build full regression: **not green**. The full JUnit run continues to
   hit the pre-existing `ReferenceSliceTest` List/boxed failures; semantics
   repairs are outside this DGN-1 request. Selected checkers and protected-root
   verification passed, but they cannot replace this gate.

P2 backlog: detailed INP/ORC codes, duplicate-state exhaustion, value-graph
serialization, unsupported materialization, driver timeout, trace-order and
coverage-accounting invariants, manifest-invalid classification. P3 backlog:
library-specific taxonomy, cross-worker aggregation, analytics, repair hints,
and HTTP/service lifecycle correlation. Neither backlog is claimed as P1
coverage.
