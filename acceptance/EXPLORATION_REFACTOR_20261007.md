# JCAT exploration facade refactor — 07/10/2026

Refactor-only request: interchangeable exploration implementations with the existing higher-level calling contract. `ConcolicExplorer` remains the facade, and `PrefixNegationExplorer` remains the default. Java semantics, oracle, source goals, bounds, UI/product configuration and List development are unchanged. No merge/deploy/cutover or real-project run. Current M3-NL v6-bounds labels and historical blockers remain authoritative.

## Code and ownership

[Structure and adding/selecting algorithms](../finaltool/docs/exploration.md) includes the dependency diagram and Java examples. New packages contain `ExplorationAlgorithm`, immutable caller-owned `ExplorationAlgorithms`, and `algorithms/PrefixNegationExplorer`. All old public facade overloads, DTO fields, callback types and result structure remain. Nested DTO/exception constructors stay package-private; a facade-supplied `Results` SPI creates them. Private `Candidate` moves into the algorithm. CLI and reporting require no edits. [Public API descriptor review](runs/exploration-refactor-20261007-01/api-review/summary.json) compares all six facade/nested public types: no removals or changes, only the new explicit-selection constructor.

The old loop/key helper is byte-identical after reversing the three result-construction substitutions. [Mechanical extraction review](runs/exploration-refactor-20261007-01/extraction-review.json) records the comparison. This is preservation evidence, not an independent Java oracle. All existing production/test source files except `ConcolicExplorer.java` remain byte-identical to the session's before copy; all existing tests, including List tests, are unchanged. The existing user dirty patch/status are captured separately; this work does not reset them. [Focused finaltool review patch](runs/exploration-refactor-20261007-01/refactor-finaltool.patch) compares against that before copy, keeping unrelated dirty edits out of the review.

Two harness compile commands (`run_m2.py`, `nl_gates.py`) now discover domain source recursively. Synthetic orchestration controls verify the facade, exploration SPI and nested implementation are included, that tests remain unfiltered, and snapshot failure stops execution. The control CLI requires a direct child output; its newly produced synthetic bundle was moved under this session after completion. [Relocation provenance](runs/exploration-refactor-20261007-01/harness-controls-relocation.json) retains original receipt paths and byte hashes; it is not presented as a second execution.

## Validation

Session: `acceptance/runs/exploration-refactor-20261007-01`. Every execution output is fresh. Protected before snapshot includes corpus/spike/manifest, original-tool, reference cache and prior acceptance runs/bundles/reviews, excluding this new session. Before source, dependency cache, dirty patch and document hashes are captured. No legacy runner or code from reference cache was executed.

- Before characterization: 8/0/0/0 on the pre-refactor domain source. Two prior fixture-authoring failures are retained: incomplete IR `if` fixture and invalid scripted SAT prefix. Only the new fixture was repaired; product semantics and old oracles were unchanged.
- After characterization: 8/0/0/0, exact ordered transcript matches before SHA256 `31f4248ce5298ab57c2ebc9934a8ab4913a2a3014bf3edfde9da69afe1214eaa`. Covers FIFO/dedup/query order/producer index/bounded notification, budgets, callback failures, prefix exception, UNKNOWN/ERROR and interruption.
- New delegation/default/ownership tests plus characterization: 13/0/0/0. Tests check all overloads, argument/return/callback identities, named default, fresh per-invocation state, registry isolation/rejection and original constructor visibility/copying.
- Recursive-domain harness controls: PASS (synthetic orchestration, no Java execution in those controls).
- Full **unfiltered JUnit280/0/0/0** from the fresh exact source build,51 test classes; full Maven receipt1218.637s, exit0. No `-Dtest`/skip on this command. [Build identity](runs/exploration-refactor-20261007-01/build-identity.json) pins source/classes/POM/dependencies/native hashes. Current source and gate inputs were rechecked unchanged on08/10/2026.
- Standalone Java11 domain compile recursively includes the new packages and passes; recursive forbidden-reference scan passes. It does not certify transitive dependency security or general Java semantics.
- Configured profile gate **SCOPED_PROFILE_GATES_PASS**:37 required checks meet their expected verdicts; all584 attempts are retained (M2176, supplement84, reference/String/array154, wrapper/Math138, additive32). Raw stages: process/materialization/driver PASS584; solver PASS522/NOT_RUN62; oracle PARTIAL584. Queries SAT1850/UNSAT3672, no UNKNOWN/ERROR.1816 completed inputs. Validators, corruption controls, source/codec witnesses and all292 configured repeat pairs ran on this exact build; each pair is CONSISTENT_SCOPED_BYTES (88 matrix,42 supplement,77 RSA,69 wrapper,16 additive). This is two-repeat scoped evidence, not five-run M6 determinism. Additive raw validation deliberately exits1; the independent disposition check passes. Expected nonzero is not itself a semantic pass.
- All11 independent context witnesses pass scoped concrete comparisons; all44 generated context attempts were captured. **Integrated context gate remains BLOCKED**:24 process exit0,20 exit1. Each failed attempt records compile/replay TIMEOUT or DEADLINE and missing required values/trace artifacts; no Java-outcome defect or host cause is established. One UNKNOWN timeout remains at `findTheDifference` MCDC repeat2/query118. Repeat verdicts:6 consistent pairs,4 DIFFERENT (merge and ZAlgorithm BRANCH/MCDC),12 INCONCLUSIVE. These differences remain raw, with no normalization or best-run replacement. [Residual assessment](runs/exploration-refactor-20261007-01/context-residual-assessment.json) records failures, the UNKNOWN and exact differences. Context runner exit0 means all attempts were inventoried, not that contexts passed. Historical same-category blockers remain; this does not prove every new failure has the same cause.
- Protected after snapshot: **UNCHANGED**,2,731,125 files; no additions/removals/modifications,825.303s. [Preservation receipt](runs/exploration-refactor-20261007-01/preservation.json) covers this session interval and does not cancel the historical integrity violation reported in M3-NL v6-bounds.

[Final validation](runs/exploration-refactor-20261007-01/final-validation.json) separates all stage verdicts and per-context rows. [Exact command inventory](runs/exploration-refactor-20261007-01/exact-command-inventory.json) retains available raw receipts/argv/stdout/stderr locations. Profile capture4146.466s and context capture2035.028s are separate serial parent measurements; child/subprocess times are not added to them. No performance improvement or milestone acceptance is claimed.

## Exact commands

Run from `/Users/hahoangloc/Working/ConcolicTool`. These commands already consume their named fresh outputs; reproducing requires a new initialized session/labels rather than rerunning into those directories.

```sh
python3 -B acceptance/runs/exploration-refactor-20261007-01/session.py init
python3 -B acceptance/harness/change_session.py docs --output acceptance/runs/exploration-refactor-20261007-01/docs-start
python3 -B acceptance/runs/exploration-refactor-20261007-01/characterize.py before-v3
python3 -B acceptance/runs/exploration-refactor-20261007-01/characterize.py after
python3 -B acceptance/harness/nl_session.py --session acceptance/runs/exploration-refactor-20261007-01 --label delegation-feedback --tests ExplorationPreservationTest,ExplorationDelegationTest --timeout 180
python3 -B acceptance/harness/nl_session.py --session acceptance/runs/exploration-refactor-20261007-01 --label final-full --tests FULL --timeout 7200
python3 -B acceptance/runs/exploration-refactor-20261007-01/gates.py
python3 -B acceptance/runs/exploration-refactor-20261007-01/collect.py
python3 -B acceptance/runs/exploration-refactor-20261007-01/context_assessment.py
python3 -B acceptance/runs/exploration-refactor-20261007-01/session.py verify
```

Each capture retains actual argv/cwd/time/exit/stdout/stderr. Full Maven command, standalone domain compilation and individual profile/checker commands are stored in child receipts, including pinned offline dependencies/JDK/native paths. Selected feedback is not the full gate. Product job/query/path/bounds are unchanged; outer harness timeout is separate.

## Limits and old findings

No new coverage algorithm is implemented. Registry selection does not certify custom algorithms' semantics or enforcement of budgets/callbacks. The default algorithm preserves its existing behaviors, including partial reporting, requested prefix matching and failure propagation. Moving the algorithm changes implementation stack frames and build/source hashes; exception types/messages/payloads and diagnostic routing remain unchanged. The comparison does not claim byte-identical before/after stack traces or build artifacts. Existing M3-NL context/resource/repeat/missing-observation/DGN/historical-integrity prerequisites remain open and are not silently repaired or upgraded by this refactor. Historical full-JUnit/profile evidence belongs to its own source revision; new source must use the fresh exact-build results. No milestone acceptance or closure label changes.

Final packaging completed08/10/2026. Review-only result: facade/algorithm extraction and scoped preservation gates are verified; integrated contexts remain blocked. List stays paused; no closure labels changed.
