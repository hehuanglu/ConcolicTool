# Operational acceptance proposal — NOT_USER_ACCEPTED

Generated input8/String16, depth3/path100/query5s/job60s remain fixed.
The technical heap/loop delta in CONTRACT.md is implemented under explicit
2026-10-05 delegation; this is distinct from accepting residual limits.
This proposal separates complete
verified executions from lost replay evidence. It grants no data/coverage closure.

For each of the63 scoped entries and both required modes, retain every attempt,
query, rejected prefix, retry and missing goal. A completed-execution rate uses
all generated executions as denominator; no rejected candidate or failed replay
may disappear. Proposed correctness floor:100% of completed executions have exact
original/instrumented pre/post/outcome/exception/selected trace and SAT linkage;
0 missing required observations;0 unexplained model/trace/repeat differences.
The saved historical SAT-generated observation rate is1260/1297 (97.1473%);37 missing
observations are unacceptable under this floor. The new separate seed audit verifies607/608 original/instrumented
source/trace observations; one factoryC seed observation remains missing from
historical compile failure. Seeds have no raw SAT assignment. These are not
scope completion rates. The fresh exact-build profile/context linkage is reported separately
in p4-current-generated/summary.json and stage-verdicts-final.json; it cannot
replace the historical37 missing observations or certify all source goals.

For source cases with genuine exploration cutoff only, candidate acceptance is
PARTIAL exploration with100% of emitted completed outputs verified and an explicit
source/bound witness and goal-specific disposition for every unwitnessed goal.
The case retains its full source goal denominator and its cutoff marker; it is
never technically clean full exploration. `isAnagram` true needs26 scan steps,
so loop3 cannot supply that witness. Internal26/128 and source-specific16/17/26 loops are now reviewed in
CONTRACT.md and implemented. The new contract does not accept residual debt.

Historical17 unfinished compile modes and current SYS-003 compile timeouts are
failed completion, not exploration cutoffs. Their original/instrumented missing
outputs must be repaired. The two historical UNKNOWN cases d040-BRANCH/query136
and d116-BRANCH/query397 remain solver timeout, not infeasible. A resource retry
would preserve the original attempt and attach evidence to the same source goal;
it cannot select the best run or retroactively turn UNKNOWN into UNSAT.

For d110 BRANCH/MCDC, wrapper boolCondition BRANCH, ZAlgorithm BRANCH and each
current compile-timeout case, proposed measurement protocol is5 labelled cold
and5 warm invocations, identical source/config/build/manifest/goals. All10 count
in completion rate. Cold/warm are process/cache conditions recorded explicitly;
do not retrospectively assign them to historical javac receipts. Require100%
invocation completion before any clean gate. Under the current60s per-job and5s
query limits report each wall time, median/p95/max, frontend/lowering, query
encoding/solve, graph materialization, compile, replay, artifact IO and validation.
No deadline increase is proposed here. A deadline-only PARTIAL with all existing
outputs verified is a separate candidate exploration verdict, not repeat pass.

Record process-tree CPU time, peak RSS, artifact/query sizes and completed inputs
per job. Retain these percase values and their total cost; a resource-cost
threshold cannot be approved from the missing historical CPU/RSS data. Claim an
optimization only with matched paired cost reductions and unchanged exact
outputs, exceptions, alias/post-state, UTF-16 and traces. Current historical
subprocess receipts sum812.639s compile and174.043s replay over the19 historical
records; these nested totals overlap parent wall. They locate compile exposure
but do not prove host load, OOM, frontend/solver cost, or a speedup.

Prepared-driver is now an external measured prototype, not integrated. Before it may integrate, exact
cache keys must include all source closure bytes, instrumentation bytes, driver
template/codecs, compiler release/options/classpath/runtime, method/binding and
report/config contracts. Every target call needs a fresh invocation/state; never
cache outcomes, models or traces. Independent exception/VOID/alias/mutation/
post-state/UTF-16/trace controls and cold/warm matched costs are mandatory.
Split compilation remains REJECTED (recorded cold combined17.639s vs split20.233s,
warm15.622s vs16.359s); scheduling has not closed SYS-003. The final prototype passed20 fresh-invocation exception/VOID/alias/mutation/returned128/UTF-16/trace controls and210 matched D110 replay pairs across five empty-byte-cache groups. All10 missing saved-driver/contracts remain missing. Cache-hit median paired wall ratios are0.140..0.152; cold misses are mixed, including BRANCH original median ratio1.197 (slower). These are per-replay costs under concurrent profiles, not full-job speedups or OS-cold measurements. Exact keys, class-tamper rejection and cross-process/new-input/source-change controls are pinned in prepared-assessment.json and prepared-cache-probe. No prototype was integrated in this revision. Phase telemetry and sampled
process-tree/kernel costs are now emitted for fresh attempts. Composite/nested
timers are identified explicitly; labelled matched cold/warm controls and full
phase IO divisions remain prerequisites for a prepared-driver optimization.

Retained repeat differences: boolCondition has4 vs3 inputs/12 vs7 queries; the
second run emits a deadline PARTIAL. ZAlgorithm BRANCH differs in real input,
bounded/model and Java trace artifacts. Do not normalize either difference.
Neither currently passes repeat acceptance; matched complete attempts and goal
dispositions are prerequisites. These cases are not user-accepted operational
limits. Full scoped-data evaluation remains blocked independently of speed.

Fresh final-build raw audit:2976 assignments satisfy emitted SMT,1777/1802 SAT-generated Java joins validate,25 post-state observations are missing;628/628 seeds validate separately. This is not general encoding or goal-completion proof and does not replace historical37 SAT/one seed losses. See current-missing-observations.json. The proposal remains NOT_USER_ACCEPTED.
