# Operational acceptance candidate — not accepted, not applied

All current D08/D15 budgets remain unchanged. This proposal separates complete
verified executions from lost replay evidence. It grants no data/coverage closure.

For each of the63 scoped entries and both required modes, retain every attempt,
query, rejected prefix, retry and missing goal. A completed-execution rate uses
all generated executions as denominator; no rejected candidate or failed replay
may disappear. Proposed correctness floor:100% of completed executions have exact
original/instrumented pre/post/outcome/exception/selected trace and SAT linkage;
0 missing required observations;0 unexplained model/trace/repeat differences.
The present SAT-generated observation rate is1260/1297 (97.1473%);37 missing
observations are unacceptable under this floor. Seed evidence requires its own
observation validation and has no raw SAT assignment. This is not a scope rate.

For source cases with genuine exploration cutoff only, candidate acceptance is
PARTIAL exploration with100% of emitted completed outputs verified and an explicit
source/bound witness and goal-specific disposition for every unwitnessed goal.
The case retains its full source goal denominator and its cutoff marker; it is
never technically clean full exploration. `isAnagram` true needs26 scan steps,
so loop3 cannot supply that witness. Internal26/128 allocations additionally need
the separate contract review. Neither is accepted residual debt at present.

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

Prepared-driver remains design-only. Before a prototype may integrate, exact
cache keys must include all source closure bytes, instrumentation bytes, driver
template/codecs, compiler release/options/classpath/runtime, method/binding and
report/config contracts. Every target call needs a fresh invocation/state; never
cache outcomes, models or traces. Independent exception/VOID/alias/mutation/
post-state/UTF-16/trace controls and cold/warm matched costs are mandatory.
Split compilation remains REJECTED (recorded cold combined17.639s vs split20.233s,
warm15.622s vs16.359s); scheduling has not closed SYS-003. No prototype was
integrated in this revision. Missing timing divisions require telemetry before
choosing its implementation, not speculative caching.

Retained repeat differences: boolCondition has4 vs3 inputs/12 vs7 queries; the
second run emits a deadline PARTIAL. ZAlgorithm BRANCH differs in real input,
bounded/model and Java trace artifacts. Do not normalize either difference.
Neither currently passes repeat acceptance; matched complete attempts and goal
dispositions are prerequisites. These cases are not user-accepted operational
limits. Full scoped-data evaluation remains blocked independently of speed.
