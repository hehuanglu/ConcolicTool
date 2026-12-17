# Reference / String / Array audit and completion plan

Audit date: 2026-10-03 (user context). Target: current dirty `finaltool/`, HEAD `a2f60aeb7a076585248bc4ed4331cd469724590f`. Status: **IMPLEMENTED IN FOCUSED SLICES; CHECKPOINT NOT CLOSED**.

This is a source/evidence review and planning deliverable. No Java/Maven/solver run, product patch, oracle change, milestone signoff, or protected-artifact modification was performed. Python was used only to inventory and compare existing files. No evidence validator was rerun; saved checker verdicts are historical evidence, not new certification. The inventory in `runs/reference-string-array-audit-20261003-01/` pins current source hashes and the saved build comparison; it does not reconstruct historical freshness or a before-baseline snapshot.

## Authority and scope

Follow `FINAL_APPROVAL.md`, `AGENTS.md`, the two JCAT skills, `M3_WORKFLOW.md`, the reference/String/array plans and checkpoint. Existing Level A/M3 implementation authority is recorded in the ledger; this audit does not grant a new approval. Complete the reference–String–1D integral-array checkpoint before returning to List.

Included: input/derived reference identity and null, typed heap/value graph, runtime/source/JSON codecs; four String signatures (`length()I`, `charAt(I)C`, `substring(II)Ljava/lang/String;`, `equals(Ljava/lang/Object;)Z`); `byte[]`, `short[]`, `char[]`, `int[]`, `long[]` within the reviewed operation profile. Keep loop 3, depth 3, paths 100, query 5000 ms, job 60000 ms, String 16 UTF-16 units, container 8, seed 0.

Deferred: List/boxed implementation, arbitrary object fields, enhanced-for, multidimensional/object/boolean arrays, additional String APIs, broad String constructor/intern policies, services/M4 handoff/M6–M7/real projects/merge/deploy/cutover. `isEmpty` is an additional signature candidate, not an already-approved fifth String model. Array compound assignment and element increment need explicit profile decisions; do not claim complete array syntax coverage from simple-write evidence.

## What exists today

| Area | Source implementation | Evidence and limits |
|---|---|---|
| Reference | `RefValue`, `ObjectId`, typed allowed-ID pool, path-local `TypedHeap`, BindingId locals; input aliases can select one pool object | Codec tests cover alias/distinct/null, wrong type/dangling references. Identity for literals/derived Strings is guarded unsupported; broad Object parameters/casts are not supported. |
| String | Immutable solver-neutral `StringTerm`; Z3 `Seq<BV16>` length/nth/extract/equality; BV32 signed index bridge; typed unit-by-unit model decoding; exact registry; NPE/bounds outcomes | Selected String CLI: 6 methods, 28 inputs per run; two saved runs. UTF-16/NUL/escaping/surrogate tests exist. This is product sequence implementation, not merely the older vector probe. |
| Array | Typed `ArrayTerm` Select/Store/Ite; separate identity/length/content; five integral components, allocation/defaults/initializers/simple writes, null/bounds/negative-size paths | Selected integral CLI: 10 methods, 40 inputs/run. Selected int neighbors: 12 methods, 51 inputs/run. Alias/write and codec tests exist; bounded allocation goals remain PARTIAL. |
| Evidence | Original-source and instrumented replay, solver/model/graph artifacts, stage reports and saved repeat inventories | Saved CLI stages: process/solver/materialization/driver PASS, oracle PARTIAL. Observed coverage is PASS for most cases and PARTIAL for bounded allocations. These are not full checkpoint or M3 closure. |

Raw sources inspected include `PrimitiveExecution`, `PrimitiveLowerer`, `ReferenceInputs`, `ReferenceIdentityPool`, `SymbolicReference`, `TypedHeap`, `StringTerm`, `ArrayTerm`, `ValueGraph`, both graph codecs, registry, Z3 adapter, both Java replay adapters, and the scoped tests/fixtures/runners. Selected raw status files, saved JUnit failure report, String JUnit report, command summaries and generated array drivers were read. Other run trees were inventoried rather than exhaustively read.

Evidence anchors:

- `M3_REFERENCE_STRING_ARRAY_CHANGE_20260930.md`: reported 22 focused tests, 46 neighbors, separate initializer check; current audit did not independently recertify those totals.
- `runs/m3-ref-string-array-20260930-01/green-build/target/surefire-reports/jcat.domain.StringSequenceSliceTest.txt`: 3 tests, 0 failures/errors/skips.
- `runs/m3-seq-selected-20260930-01/` and `-02/`.
- `runs/m3-integral-selected-20260930-01/` and `-02/`.
- `runs/m3-int-neighbor-20260930-01/` and `-02/`.
- `runs/m3-continue-full-build-20260928-01/surefire-reports/jcat.domain.ReferenceSliceTest.txt`: 7 tests, 1 failure and 1 error in that class; the associated historical full build had 166 tests according to its report.
- `M3_FULL_JUNIT_LIST_BLOCKER_20260930.md`: isolated List conditional promotion/unboxing diagnosis. The failure is not evidence of a separate String defect.

## Findings and priorities

### F1 — Replay conflates input heap and expected post-state (P1, source-confirmed; new runtime reproduction pending)

`finaltool/src/main/java/jcat/driver/JavaReplay.java:34-39` materializes one graph from original model inputs **plus outcome.heapNodes**, then obtains invocation arguments from that graph. `ReferenceInputs.java:152-163` replaces input nodes with final heap nodes. Consequently, a mutated array can enter the original-source invocation in its post-execution state. `JavaBranchReplay.java:37` delegates to the same generator, so it inherits the problem. A post-state graph is useful, but must not become the replay's input graph.

Smallest candidate reproducer, using already-supported operations:

```java
static int mutate(int[] a) {
    int old = a[0];
    a[0] = old + 1;
    return old;
}
```

For input `[1]`, Java must start at `[1]`, return `1`, and finish at `[2]`. Current replay generation would substitute `[2]` before invocation; this is a source-derived prediction, not a newly executed failing run. Add an alias version and a mutation-before-exception version. Existing overwrite-with-a-fixed-value fixtures can mask this defect.

### F2 — Replay lacks full post-state/identity assertions (P1, source-confirmed verification gap)

`JavaReplay.java:57-78` checks primitive return, String content, array content, or exception class. It does not independently compare mutated parameter state and reference alias relationships after invocation; void calls only execute. A method returning a copied array could pass a content-only check even when the expected result aliases an input. Standalone codec round-trips establish codec behavior, not target-method post-state correctness.

Separate pre-input graph from expected post-state graph. Replay unchanged source once; observe parameter objects plus result even after a declared exception. Compare typed values/content and the relevant alias equivalence classes, not JVM addresses or unrelated canonical ID spelling. Keep expected objects separate from actual argument objects. Negative controls must reject wrong mutation, missing mutation, wrong result alias and wrong exception-stage state. Apply the same contract to instrumented replay and emitted bundles.

### F3 — Current source differs from the selected tested build (P1, byte comparison)

Against `runs/m3-ref-string-array-20260930-01/green-build/src`:

- Main Java: 29 identical, 5 different, 5 absent from the saved copy. Different: CLI `PrimitiveCheck`, `ConcolicExplorer`, `JavaReplay`, `ProducerBundle`, `RunReport`. New: `DiagnosticConfidence`, `FailureCode`, `FailureEvent`, `FailureLedger`, `StageTransitionPolicy`.
- Test Java: 25 identical, 0 different, 3 absent: `DiagnosticFoundationTest`, `IntegralArrayInitializerTest`, `StringObjectArgumentTest`.

The domain/String/array implementation mostly matches that copy, but changes affect replay, exploration and stage evidence. Historical green results cannot certify the full current checkout. Later typed-build results exist; this comparison deliberately names the build used by the selected CLI runs, not every saved build.

### F4 — Integration profile is incomplete (P1, inspected runner scope)

The three selected `run_m3_*` runners use BRANCH and fixed subsets. They do not constitute a consolidated reference/String/array profile with all reviewed fixtures, negative controls, goal dispositions and required coverage modes. Explicitly include reference alias/distinct/null/rebinding, graph round-trips, non-String `equals` arguments, integral initializers, boundary/null/exception ordering, repeated writes/allocations, nested calls, and solver-derived witnesses. Define required BRANCH/MCDC cases from the acceptance contract; do not blindly demand MC/DC of straight-line code or credit unobserved goals.

### F5 — Full-suite dependency remains outside this checkpoint (P1 external gate)

Saved List failure: ternary promotion converts an Integer reference code to int rather than unboxing payload, plus mixed replay error. Current source still has the identified cast route; it has not been re-executed in this audit. Do not remove/disable/relabel these tests, change the oracle, or patch List silently. Run the real full suite at final integration, preserve any failures, and distinguish scoped technical results from the blocked full gate. Full checkpoint/M3 closure requires the dependency to be resolved in a separately authorized List slice if it still fails.

### F6 — Explicit support limits need a reviewed capability matrix (P2)

`LibraryRegistry` supports only the four String signatures. `PrimitiveLowerer` rejects array compound writes; element prefix/postfix increment goes through a SimpleName-only variable handler and is unsupported. Literal/substring reference equality remains guarded. These are support limits, not proof of incorrect results for a supported method. Record each as implemented-and-verified, implemented-but-unverified, defect, or explicit unsupported, with source evidence and a reviewed disposition. Do not expand methods/types or claim arbitrary Object support to make the matrix look complete.

## Completion sequence

1. Pin current dirty tracked/untracked source/config/skills, exact toolchain/JNI, reviewed profile and protected before snapshots. Read original approval evidence only if authority conflicts; retain the ledger and old evidence. Start one change session with fresh phase outputs.
2. Red/green F1 and F2 first. Preserve original model inputs. Separate expected post-state/outcome from actual replay inputs and assert mutation plus alias relationships. Add corruption controls and primitive/String/array/exception neighbors.
3. Review a versioned checkpoint matrix against the exact existing scope; close demonstrated defects and verification gaps in identity/null, UTF-16 operations/model decoding and all five integral array types. Add targeted non-idempotent writes, multi-write symbolic aliases, nested control/side-effect order, input rebinding, repeated allocation and return alias checks. Resolve compound/increment coverage with an explicit Java 11/profile decision rather than silently claiming support.
4. Keep `isEmpty` and other additional String signatures deferred. The user's palindrome example can be tested with `length()==0` under the four-method profile; assert first-mismatch false path witnesses have length >1 and unequal first/last UTF-16 units. `[U+C190]` (`손`) must be rejected for that path. No raw artifact of the user's exact run was provided, so do not diagnose its original producer retrospectively.
5. Run full JUnit/domain compile/boundary checks on final source. If the List blocker persists, retain the failed full result; continue independent scoped validation on a clearly identified build and label it scoped feedback, not the required full-tested gate. No test suppression or List patch within this scope.
6. On the eligible final tested build, run full M2 primitive regression (including applicable closure supplements), the complete reviewed checkpoint matrix and fresh repeats; validate CFG/stages/producer artifacts/repeats with relevant corruption controls. Two checkpoint repeats do not claim the five-run M6 gate. Preserve SAT/UNSAT/UNKNOWN/ERROR and bound dispositions.
7. Verify protected before/after snapshots. Produce one authoritative capability/evidence report, update the index/handoff, and state completed capabilities, unresolved gates, and the smallest next List dependency task. Keep A05/A06/M3 signoff open until their full required scope passes.

Java rules: [Java 11 String API](https://docs.oracle.com/en/java/javase/11/docs/api/java.base/java/lang/String.html), [JLS 15.10.4 array access](https://docs.oracle.com/javase/specs/jls/se11/html/jls-15.html#jls-15.10.4), [15.21.3 reference equality](https://docs.oracle.com/javase/specs/jls/se11/html/jls-15.html#jls-15.21.3), [15.26 assignment](https://docs.oracle.com/javase/specs/jls/se11/html/jls-15.html#jls-15.26). Repository scope decisions limit capabilities; Java defines their semantics.

Continuation prompt: `PROMPT_REFERENCE_STRING_ARRAY_COMPLETION_EN.md`.
