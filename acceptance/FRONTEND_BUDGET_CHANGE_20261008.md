# Default exploration budget and frontend results — 08/10/2026

Implemented and fully exercised against the configured regression gates. Integrated context closure remains **BLOCKED**; no milestone or closure label is upgraded.

Authority is the original user request, timestamp 2026-10-07T21:12:31.293Z, [log line 707](/Users/hahoangloc/.codex/sessions/2026/10/07/rollout-2026-10-07T11-20-59-01a11497-ddcd-75e3-98f8-c5758f5ecf65.jsonl:707). Exact quote preserved in `acceptance/runs/frontend-budget-20261008-01/authority.json` and appended to FINAL_APPROVAL.md. Session is `acceptance/runs/frontend-budget-20261008-01`.

The CLI gives its default exploration 120s from exploration entry. Existing prefix-negation queue/prefix/dedup/solver/callback semantics and public facade APIs stay unchanged. A replay already admitted receives a separate 60s allowance with the existing 15s subprocess limits. Exhaustion retains verified tests and emits complete result/coverage artifacts as partial rather than a compile failure. Actual process/compiler/replay errors remain failures. 120s is an exploration budget, not a total response deadline: finishing active verification and sealing can take longer.

Concrete arguments follow declared parameter order via new `input-parameters.json` and the existing immutable typed pre-input graph. Strings display contents such as `("ABC", 0)`, primitives use actual typed values, char quotes, booleans, full 64-bit long literals, null, arrays and wrappers. Predicted outputs use typed expected-post graph. Missing or invalid content is explicit unavailable; no numeric reference IDs are presented as contents. Identity remains available in report parameter metadata. List graph display adds no List implementation work and changes no List tests.

CFG supports 10%–400% anchored zoom with ctrl-wheel pinch and Safari gesture events, ordinary scroll, +/− and Fit. Event controls are separate from browser button checks. Physical touchpad pinch has not been exercised.

The frontend watchdog and the current validation runners were extended to permit the explicitly requested budget. Producer config/report declare the precise revised policy. Checker keeps historical 60s bundles eligible for integrity checking while requiring 120s bundles to declare policy/replay allowance and matching report budget. Tests include resealed invalid-budget/missing-policy/wrong-replay-budget/report-mismatch controls. No oracle expectations or semantic scope were altered.

The session's `source-before-early` is the actual pre-edit product copy; initialization's later workspace copy was made after source edits while a 774s protected inventory completed, and is not presented as the product before revision. Old evidence and dirty changes stay preserved. The historical validation's first invocation used the checker with a single-case folder although it requires a matrix; its captured missing-bundle failure is retained. Corrected v2 is read-only over all 176 original M2 bundles. The final browser preview uses three actual replayed fixture inputs and the actual generated CFG. It validates rendering and zoom controls, not the HTTP upload workflow or a real-project run.

Technical guide: [execution-budget.md](/Users/hahoangloc/Working/ConcolicTool/finaltool/docs/execution-budget.md). Review diff and exact receipts live in the session; no merge/deploy/cutover was performed.


## Completed validation

Full unfiltered JUnit on the frozen final source: **281 tests, zero failures/errors/skips, 52 classes**, `final-full-v2`, duration 1037.771s. The first full execution was interrupted after discovery of cross-JVM ordering risk in parameter metadata; its receipt is retained as superseded. The final source emits each parameter metadata row with canonical sorted keys.

Focused backend feedback passed 26 tests; Python typed display/report controls passed 13 tests. Isolated JavaScript controls cover ctrl-wheel anchoring, Safari relative gestures, scale limits, Fit and ordinary wheel behavior. Browser buttons were exercised against actual CFG output. Physical trackpad pinch remains unverified.

A default-runner witness uses a shortened test clock with 500ms effective exploration allowance; actual compile/replay completes and preserves the admitted test when exploration expires, with finalized partial output. This verifies the deadline ownership without claiming a physical 120s wall-clock E2E. A real String fixture emitted `f(null, 0)`, `f("", 0)` and `f("ABC", 0)`; the browser displays the same concrete arguments. Producer/stage/diagnostic/CFG integrity checks pass for both fixture outputs; their semantic oracle status remains PARTIAL.

Historical bundle integrity validation passes all 176 saved original M2 bundles read-only. A separate physically resealed report/config budget mismatch is rejected specifically as `BUDGET_REPORT_OWNERSHIP`. Every domain source and every one of the 51 existing test source files remains byte-identical to the actual pre-edit product copy. Existing List tests remain intact.

## Reproduction commands

Run from `/Users/hahoangloc/Working/ConcolicTool`. These exact commands describe saved executions; a rerun must choose a new session/output rather than overwrite these artifacts.

```sh
python3 -B acceptance/harness/nl_session.py --session acceptance/runs/frontend-budget-20261008-01 --label final-full-v2 --tests FULL --timeout 7200
python3 -B acceptance/runs/frontend-budget-20261008-01/gates-v2.py
python3 -B acceptance/runs/frontend-budget-20261008-01/witness.py
python3 -B acceptance/runs/frontend-budget-20261008-01/display_probe.py
```

The gate orchestrator selects the full configured profile checks and all 11 context fixtures in both modes, twice. Its exact child commands, output paths, process verdicts and input hashes are preserved in capture receipts. No selected feedback replaces a full gate.


## Final gates and residuals

**37/37 configured checks pass** (`SCOPED_PROFILE_GATES_PASS`, 3940.873s). All 584 profile executions pass process/materialization/driver stages: M2 176, supplement 84, reference/String/array 154, wrapper/Math 138, additive 32. Solver stage is PASS for 522 and NOT_RUN for 62; oracle remains PARTIAL for all 584. This is scoped regression evidence, not Java semantic closure. Domain recursive compilation and dependency-boundary checks pass.

**All 44 context executions complete with exit 0**, no process failure, watchdog timeout or integrity validation issue (6286.505s); all 11 independent concrete witnesses pass. Process/materialization/driver are PASS for all 44, solver PASS for 41 and PARTIAL for 3, oracle PARTIAL for all 44. Twenty-four attempts stop at the exploration time limit and preserve verified partial tests. This is also physical evidence of the actual 120s policy beyond the shortened-clock witness.

Integrated context gate remains **CONTEXT_INTEGRATED_GATE_BLOCKED**. There are three solver UNKNOWN queries, all with diagnostic `timeout`: anagram MCDC repeat 1 and StringCompression BRANCH/MCDC repeat 1. These solver verdicts are distinct from process timeout and exploration exhaustion. Repeat comparisons: 4 CONSISTENT_SCOPED_BYTES, 15 DIFFERENT, 3 INCONCLUSIVE. Time-limited runs retain their actual differing input/query artifacts; nothing is normalized to claim reproducibility. Differences also include non-time-limited contexts, so time limits alone do not explain all discrepancies. Raw details remain in context residual assessment; no unrelated semantic or oracle repair was made.

Protected after-implementation snapshot is **UNCHANGED** over 3,038,054 pre-existing files: no additions, removals or hash changes in the protected roots, excluding this new session. Verification took 1712.754s and ran concurrently with the remaining context executions; all new execution writes were inside the excluded session. The source/build identity check after all gates verifies current source against the tested copy and records class/dependency hashes. The preservation snapshot does not erase historical integrity violations. Dirty user changes are preserved; no commit, merge, deploy, cutover or user-project execution occurred.

## Review artifacts

- [Product diff](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/product-diff.patch): 12 changed/added files relative to the actual early pre-edit product copy.
- [Harness diff](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/harness-diff-from-prior-saved-input.patch): 14 files relative to the prior saved refactor inputs, explicitly not a pristine harness snapshot from this session.
- [Full validation and raw stages](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/final-validation.json), [context residuals](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/context-residual-assessment.json).
- [Exact child command inventory](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/exact-command-inventory.json), [build identity](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/build-identity.json), [preservation](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/preservation.json).
- [Existing test source preservation](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/existing-tests-preservation.json), [domain/facade preservation](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/domain-and-list-guard.json).

Post-run collection commands:

```sh
python3 -B acceptance/runs/frontend-budget-20261008-01/session.py verify
python3 -B acceptance/runs/frontend-budget-20261008-01/collect.py
python3 -B acceptance/runs/frontend-budget-20261008-01/context_assessment.py
python3 -B acceptance/runs/frontend-budget-20261008-01/package_review.py
```

## UI observations

Actual fixture results display declared-order concrete inputs, including the String contents instead of a numeric reference. Browser zoom buttons move the actual CFG from Fit 48% to 58% and back to Fit 48%. Pinch event controls pass, but physical two-finger touchpad testing and the HTTP upload-to-result workflow remain unverified. The temporary fixture preview server has been stopped.

![Concrete fixture inputs](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/concrete-input-preview.png)

![CFG controls on actual fixture output](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/frontend-budget-20261008-01/cfg-real-preview.png)
