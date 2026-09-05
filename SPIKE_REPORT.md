# JCAT spike validation report

## Scope and branch

Spike executed on branch `codex/spike-validate`. It contains only the three authorized changes:

1. binding snapshots around all 15 former `ASTNode.copySubtree` call sites;
2. snapshot-aware method dispatch plus `List.size` forwarding into the existing List Z3 semantics;
3. `true` identity for a null constraint accumulator before symbolic-index bounds are conjoined.

Baseline corpus under `corpus/` and `CORPUS_MANIFEST.md` was not modified. Rerun evidence is under `spike-results/`.

## Implementation exercised

`ASTHelper.BindingSnapshot` stores declaring qualified type, method name and binding key (`ASTHelper.java:18-43`). `copySubtreeWithBindingSnapshots` captures `MethodInvocation`, `SimpleName` and `QualifiedName` bindings before the single physical copy, then attaches snapshots to corresponding copied nodes using JDT node properties (`ASTHelper.java:77-137`). The 15 original call sites now invoke this helper (`:380`, `:438`, `:461`, `:505-506`, `:519`, `:533`, `:563`, `:1234`, `:1239`, `:1311`, `:1316`, `:1328`, `:1332`, `:1339`).

`MethodInvocationNode` reads the snapshot before textual receiver fallback (`MethodInvocationNode.java:70-75`). Existing binding lookup remains intact; `get` and `size` now both produce the existing `MethodInvocationNode` IR (`:97-104`), whose Z3 encoder already maps `size` to `<list>.size`.

`SymbolicExecutionRewrite` initializes `finalZ3Expression` with `ctx.mkTrue()` only when symbolic-index constraints exist and the accumulator is null (`SymbolicExecutionRewrite.java:675-680`). No later null guards were changed.

The CFG module rebuilt successfully with `mvn -DskipTests package`.

## Before/after matrix

`success*` means the outer pipeline completed and returned `CORPUS_RESULT`, but a caught secondary error remains and is called out explicitly.

| case-id | baseline | spike | regression/change |
|---|---|---|---|
| `primitive-basic` | success | success | none observed |
| `primitive-overflow` | success | success | none observed; overflow correctness still unproven |
| `string-basic` | crash at `no method namelength` | success | target dispatch crash removed |
| `string-substring` | crash at `no method namelength` | success | target dispatch crash removed; substring/equals path reached |
| `array-index` | success | success | none; raw `[I@...` reporting remains |
| `list-get-size` | crash at `no method namesize` | success* | dispatch crash removed; caught List materialization error remains |
| `object-field-basic` | success | success | none observed |
| `object-alias-shadow` | success | success | none; RC-4 behavior remains suspect |
| `loop-for-while` | success | success | none observed |
| `loop-enhanced-for` | NPE at constraint conjunction | success | target NPE and subsequent `Invalid array format` removed |
| `ternary-return` | success | success | none observed |
| `logical-assignment` | crash compiling generated code | crash at same stage | unchanged, outside spike scope |
| `mock-static` | crash compiling instrumented class | crash at same stage | unchanged, outside spike scope |
| `mock-object-return` | crash compiling generated clone | crash at same stage | unchanged, outside spike scope |
| `package-basic` | success | success | none observed |
| `nested-source-root` | relocation compile crash | crash at same stage | unchanged, outside spike scope |
| `repeated-primitive-basic` | success, confirmed nondeterministic pair | success in both reruns | returned boolean values differ; timing trace also differs |

Aggregate: baseline 9 successes / 8 crashes; spike 13 outer-pipeline successes / 4 crashes. All eight baseline-success semantic cases plus the determinism case remain process-level successes; no new crash regression was observed.

## Required target-case conclusions

### `string-basic`

The old throw is gone. The copied invocation reaches String semantics and emits a real constraint:

```text
Expr: (and (> (str.len s) 2) (= (seq.unit (seq.nth s 0)) "A"))
CORPUS_RESULT=[[dummy String], [Aі섨]]
```

No internal exception appears in the spike log. Binding snapshot + existing typed String dispatch is sufficient for this case.

### `string-substring`

The old `length` throw is gone; the log contains the encoded substring constraint and returns both seed and solved String. No internal exception appears. Snapshot propagation allows evaluation to pass `length` and reach `substring/equals`.

### `list-get-size`

The old `namesize` throw is gone. Both branch attempts encode:

```text
Expr: (= java.util.List<java.lang.Integer>.size 0)
```

The outer pipeline completes, but it is **not clean**: Z3 output is formatted as `new int{0}`, while the List reader expects bracket content and calls `Integer.parseInt("new int{0}")`. It catches `NumberFormatException` in `getEvaluatedTestData` (`SymbolicExecutionRewrite.java:1275-1294`) and substitutes null. Final result is `[[[8, ...]], [null]]`.

Therefore the spike proves dispatch/binding recovery, but not correct List model-to-Java materialization. Fixing that secondary serialization mismatch is additional work and was deliberately not included.

### `loop-enhanced-for`

The NPE at old line 684 is gone. The previous follow-on `Invalid array format` is also gone; solved data is now emitted as `new int[]{0}`. The outer pipeline completes with two array tests. Raw result still contains Java identities (`[I@...`), the known reporting defect, and logs still include generic `Lỗi viết sai biểu thức` markers without a thrown stack. The accumulator identity change is sufficient for the specific RC-10 NPE.

## Determinism rerun

The final two fresh JVM runs still differ:

```text
run 1: [[8, true], [0, false], [11, true]]
run 2: [[8, false], [0, true], [11, true]]
```

Drivers are byte-identical. Raw traces differ because execution duration is embedded (`0.70675` versus `1.117083`); the random initial boolean also differs in the returned result. This spike did not target RC-5, and the rerun directly reconfirms that determinism remains unfixed.

Evidence: `spike-results/determinism/repeated-primitive-basic/run-1.log:47` and `run-2.log:45`. These `.log` files exist locally but may be excluded by Git ignore rules; evidence packaging must explicitly include them.

## Design validation result

The design direction is validated, with a bounded qualification:

- **Binding snapshot before copy works** for all three copied String/List dispatch failures and introduces no observed regression in baseline-success cases.
- **Snapshot-aware owner recovery works** for String; extending the legacy name-based branch to `size` removes the target List dispatch throw. This is not full signature-typed dispatch: `MethodInvocationNode.java:97` accepts any method named `get` or `size`, without checking the List owner/signature. List materialization remains incomplete after solving.
- **Accumulator identity works** for the enhanced-for NPE and also prevents the previous empty array-format follow-on.

The three changes are therefore enough to remove the original three `no method name...` crashes and the enhanced-for NPE. They are not enough to make `list-get-size` semantically clean or to fix determinism, mock generation, logical-assignment source generation, relocation, heap/alias semantics, or canonical array reporting.

## Deferred observations—not fixed in this spike

- `List` solved values use array-like source text incompatible with the List parser.
- Four baseline crashes remain unchanged: logical assignment, two mock-boundary cases, nested package relocation.
- Clone's preliminary wildcard `javac` continues reporting exit code 2 even for cases that later complete.
- `TestResult.toString()` still leaks primitive-array identity strings.
- Timing and random seed behavior still violate the determinism contract.

These are recorded only; no out-of-scope refactor or fix was made.

## Reviewer sign-off gates

- Accept RC-1/RC-3 causal validation only for the three former dispatch stacks and inspect the emitted String/List constraints.
- Accept RC-10 causal validation only for removal of the enhanced-for NPE and empty-array parse follow-on.
- Do **not** classify `list-get-size` as semantically correct until typed materialization returns a non-null value matching an oracle.
- Do **not** infer determinism, heap/alias correctness, mock support, relocation correctness or full service E2E health from the 13/4 aggregate.
- Treat `CORPUS_MANIFEST.md` as the frozen baseline and `spike-results/` as experimental evidence.

Open decisions are collected in `REVIEW_QUESTIONS.md`; the inspection order is in `VALIDATION_INDEX.md`.

## Documentation recheck — 2026-09-03

The determinism matrix was corrected against both saved run logs. The 17 saved status files were read again (13 `success`, 4 `crash`); this is not a new engine run. The runner classifies selected crash markers, not every caught exception, so these statuses remain process-level observations. It also copies driver/trace files from shared locations when present without proving per-run freshness; artifacts from early failures must not be treated as verified outputs of that case. The next runner must use per-run directories and provenance hashes. No engine code or frozen evidence was changed during this recheck.
