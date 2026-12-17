# JCAT M3-NL — correctness-first revision m3-nl-correctness-v1

Continuation of `m3-nl-contexts-v3`; session
`acceptance/runs/m3-nl-correctness-20261005-01`. Reviewable checker fixes and new
Java/source evidence are integrated. **Full profile gate and scoped-data campaign
remain BLOCKED; DGN-1 remains PARTIAL.** Product Java semantics, scope, bounds and
List tests did not change. This report supersedes the current continuation view
in `M3_NL_CONTEXTS_CHANGE_20261005.md`; historical verdicts are retained and
observed artifact changes are disclosed below.
The final protected snapshot reports a **preservation VIOLATION** in old compiled
artifacts; its cause remains unresolved and independently blocks freeze.

## Scope, authority and source identity

The existing M3 technical delegation is reused from `FINAL_APPROVAL.md`: user
`approve`, timestamp `2026-09-27T18:39:13.839Z`, original log
`/Users/hahoangloc/.codex/sessions/2026/09/28/rollout-2026-09-28T01-36-48-01a0e427-cca8-7761-9a2e-afa45ae59476.jsonl:76`,
message `msg_01a0e42a-03ae-7230-96c8-ca8f80d1881a`. No new approval, operational
acceptance or Mức B action is recorded. Both JCAT skills were used; Java11 is the
target oracle. No reference-cache code, legacy runner or old engine run was
executed just to read evidence.

All272 declarations reconcile by stable ID/declaration ID, source hashes,
UTF-16 spans and declared compile closures. Counts remain63 IN_SCOPE,
102 OUT_OF_SCOPE_OTHER,101 NON_ENTRY and6 OUT_OF_SCOPE_LIST. Required data
denominator remains63 entries /126 method-modes, independent of current runnability.
Fresh `javac --release 11 -proc:none -implicit:none` compilation verifies all63
entries across61 distinct source closures in46.339s. This proves compile closure,
not helper execution support, every binding semantic, receiver behavior or full
target coverage. Initializer/receiver prerequisites remain in the reconciliation;
methods with unproved runtime/goal prerequisites are BLOCKED, never zero-goal or
excluded. The goal manifest/source/goals must still be pinned before a campaign.

The88 product source/test files and POM match the pre-session snapshot and exact
saved build `m3-nl-contexts-20261004-01/final-full-v3-repeat`. Inventory SHA256:
`881ad7ffbcff2fae0e43df5e37f2d4cc7f9800d4569a1446f410e5906c3b06c8`.
All product tests, including List, are byte-identical. The saved full unfiltered
JUnit254/0/0/0 (2558.801s) remains historical current-source evidence. No fresh
JUnit/product engine build is claimed in this checker-only revision. Rechecking
saved artifacts does not replace the still-failing full profile gate or constitute
full scoped-data evaluation. A later product change requires a new full build,
all required profiles/validators/configured repeats and context attempts.

## Changes implemented and verified

`nl_smt_check.py` independently evaluates every emitted assertion under the raw
model: Boolean, integral widths/overflow/signed operations/casts, UTF-16 sequences,
arrays and supported finite Z3 `seq.nth_u` tables. It uses Python, not the solver.
Unspecified/unsupported operations stay explicit; decoder zero/empty completion
is typed and listed. SMT algebra references are [FixedSizeBitVectors](https://smt-lib.org/theories-FixedSizeBitVectors.shtml)
and [Ints](https://smt-lib.org/theories-Ints.shtml); they are not Java oracles.

`nl_prefix_link.py` and the strengthened `nl_model_link.py` replace scalar identity
equality as sufficient evidence with actual SMT assignment satisfaction and
typed reference/String/array linkage. Widths, null/root/reference identity,
UTF-16 units, lengths/elements and boxed payloads are checked. The historical
STRING_SEQ scalar placeholder is not treated as actual string content.

`nl_assignment_link.py` and `nl_trace_link.py` join accepted SAT query/model to
binding-keyed pre-input heap, interpreter expectations, original and instrumented
Java exact outcomes/exceptions/alias/mutation/post-state, complete invocation
receipts, source UTF-16 mappings, CFG edge chains and selected node/occurrence
traces. They keep per-input proof separate from final-run goal accounting: a
complete input remains verifiable when a later job fails, but run FAIL/PARTIAL
and missing final artifacts remain visible. This repaired114 otherwise blocked
complete-input joins; none of those jobs became PASS.

`nl_saved_java_link.py` plus optional `diagnostic_packet.py` sidecar attachment
verify historical same-run/query/source/typedGraph identity and49 sealed artifacts
before reusing the already-produced d110 Java diagnostic evidence. The packet
now joins raw reference/UTF-16 model to the exact candidate Java original and
instrumented outcomes. The internal first-divergence probe is still NOT_PRODUCED;
only its enclosing selected control was observed. Packet diagnosis remains
DIA-002/SUSPECTED, with no current-build execution or coverage credit. Other
accepted input traces are never substituted for a rejected candidate. d133's
missing historical rejected graph is not reconstructed as present.

Final affected regression:17 SMT/input/trace tests,8 heap/sidecar/parser neighbors,
21 diagnostic tests, plus11 existing scalar-link controls pass. Controls include
resealed wrong SAT assignment, wrong widths/UTF-16/array graph, missing model,
post-state and trace, exact-exception mismatch, false trace verdict, unfinished
invocation, same-source/input identity and sidecar hash failures. Captured reds
precede fixes for mixed-width equality, printer variadics, malformed auxiliary
typing and the complete-input/failed-job join. All failures and repairs are kept.

Two harness invocation mistakes are retained separately: broad unittest discovery
imported an argv-driven legacy control script, causing an import error (its empty
new `discover/` directory was removed); final tests use explicit modules/patterns.
Detector reuse initially compared a Java-file hash to a manifest hash; the
comparison was corrected to the pinned snapshot file after the captured failure.
Neither failure is silently attributed to the product.

## All saved attempts, without filtering

The final independent application reads all628 exact-build saved attempts:
584 configured profile attempts and44 context attempts, including failures/repeats.
Of7175 queries,2028 SAT assignments all satisfy every emitted assertion;5147
non-SAT queries receive no assignment or infeasibility proof. No invalid assignment
or unsupported SMT syntax remains in this observed SAT dataset.

Of1905 recorded inputs,1297 have SAT producers:1260 link through heap/Java/CFG
selected traces;37 lack required original or instrumented actual-post-state.
All37 exact run/input/query paths and missing artifacts remain in
`missing-input-observations.json`. The608 seeds have no raw SAT assignment;
they are explicitly outside that proof, not missing SAT evidence or failed seeds.
The complete SAT-generated observation rate is1260/1297,97.1473%; it is not a
scope coverage score. Saved process verdicts remain590 PASS and38 FAIL; oracle
verdicts remain PARTIAL/FAIL/NOT_RUN. The final read-only check took96.275s.

Earlier broad applications and checker drafts are retained, including unsupported
variadic/auxiliary syntax and151 then37 missing joins. The final results arise
from reviewed checker repairs, not selecting favorable engine attempts. No
engine candidate, model, failure or retry was dropped.

Read-only reuse verifies all saved detector-positive receipts, the8 specific
positive/healthy adjacent control sets and existing missing-artifact rejection
controls without recreating them. There are44 detectors,15 saved positive
candidates,29 missing positives; the8 scoped triples do not close the remaining
matrix. New Python fault controls verify the checker; they do not substitute for
actual emitter detector positives or an independent DGN-1 review.

## Bounds contradiction and Java source witnesses

The six retained entries are `lengthOfLongestSubstring` (internal128), `isAnagram`,
`canConstruct`, `firstUniqChar`, `findTheDifference`, `characterReplacement`
(internal26). Current allocation/materialization/graph/codecs all use container8.
Even a tiny input cannot make their compulsory allocations fit. Independent,
byte-pinned Java originals pass30 witnesses using short/empty/null/surrogate
inputs, repeated characters, mismatch and exact target exceptions; a deliberately
wrong Java-result control is rejected. These have zero generated coverage credit.

The further witness `isAnagram("", "") == true` requires scanning26 cells; allocation
separation alone cannot supply that normal path under loop3. This is BOUND_LIMIT
with missing completion evidence, not infeasibility or an algorithm excuse.

`BOUND_DELTA.md` is a concrete **candidate requiring contract review**, not
implemented: generated containers0..8/String16 unchanged; internal per-object128,
aggregate256 live integral cells/16 allocations proposed only. It details negative
size and operational PARTIAL distinctions, solver cells, exact narrowing,
reference identity, larger returned/post-state graphs, source/JSON/runtime codecs,
reporting and required Java controls/cost measurements. Those limits are not
measured sufficient or accepted. D08 loop/query/job budgets remain unchanged;
any loop/goal-policy delta is separate. Methods and input data remain unchanged.

## Resource debt and proposed operational acceptance

Raw audit reads the17 historical unfinished compile modes and2 corpus UNKNOWN
cases. Their nested recorded compile total is812.639s, replay174.043s; these are
not added to parent wall. UNKNOWN d040-BRANCH/query136 and d116-BRANCH/query397
are recorded solver timeouts, not infeasible. Historical cold/warm classification,
CPU/RSS and separate frontend/encoding/query/IO costs are unavailable; exit137
and host load do not prove OOM or environment failure.

The current resource subset contains45 saved attempts (including4 isolated d110
probes):42 process FAIL,3 PASS;23 driver FAIL,22 PASS. Compile-timeout outputs
missing replay/outcome/trace are failed completion. An exploration cutoff with
every emitted completed output verified is a different PARTIAL verdict. Both
remain debt; neither is user-accepted. boolCondition BRANCH retains4 vs3 inputs
and12 vs7 queries/deadline PARTIAL. ZAlgorithm BRANCH retains real bounded/input/
model/Java trace repeat differences. No normalization or best-result selection.

`OPERATIONAL_ACCEPTANCE.md` proposes percase100% completed-output proof/no missing
observations, retained goals and dispositions, and5 cold+5 warm matched invocations
for the affected cases under existing60s job/5s query budgets. It specifies wall
median/p95/max, process-tree CPU/peak RSS, phase times and artifact cost. Missing
cost measurements prevent a resource SLA or acceptance claim. A complete-output
exploration cutoff remains PARTIAL and cannot certify all-data correctness.

Split compilation remains REJECTED; scheduling has not closed SYS-003.
Prepared-driver is still design-only: exact source/instrumentation/compiler/
classpath/runtime/driver/codec/contract cache keys, fresh state and independent
exception/VOID/alias/post-state/UTF-16/trace controls plus matched cold/warm costs
are required before integration. No outcomes/models/traces were cached. Compile
receipts justify investigating compilation exposure; missing subdivisions do not
justify choosing or integrating a speculative optimization.

## Stage verdicts, blockers and continuation

`defect-families.json` separates TECHNICAL_DEFECT (prior scoped repairs retained),
HARNESS/EVIDENCE_DEFECT (new checker repairs plus missing observations/detectors),
RESOURCE_LIMIT (receipt-established timeouts), BOUND_LIMIT (six allocation cases
and loop3 witness), and UNRESOLVED (encoding/missing-path equivalence, repeats,
cost proof). Classification does not grant closure.

Process: current-source historical full JUnit PASS; fresh checker PASS; full
profiles BLOCKED. Solver: all saved SAT assignment checks PASS, non-SAT and
false-UNSAT completeness unproved. Materialization/driver:1260 same-input joins,
37 missing observations. Oracle:30 fresh Java originals with negative control;
all63 scoped entries/goals remain unproved. Reporting: per-input versus full-run
stages separate; DGN-1 PARTIAL. Freeze/campaign false.

The SAT checker does not prove source-to-constraint semantic equivalence, missing
paths, false-UNSAT/overconstraint, every evaluation-order/single-evaluation case,
or all goal dispositions. No new product semantic defect was established by the
saved SAT assignment checks. Existing bound and incomplete evidence prerequisites
prevent a full data campaign. Do not label UNKNOWN infeasible, remove hard methods,
open APIs/helpers/fields/List, or upgrade milestone labels from these results.

Next work is contract review of input/internal heap and loop3 goal consequences;
then product implementation only within the resulting valid contract, independent
Java red/negative/neighbor controls, remaining detector/source-query proofs and
measured resource repair. Any source revision must run the full exact-build gate.
After all prerequisites pass, pin all scoped data/source/goals and evaluate every
required case, keeping all failures/retries/dispositions. No campaign was started.

## Evidence navigation and preservation

Session files: `PLAN.md`, `scope-reconciliation.json`,
`source-closure-compile/summary.json`, `bounds-source-witness/summary.json`,
`P4_CONTRACT.md`, `p4-application-integrated/summary.json` and `records.jsonl`,
`p4-saved-d110-linked-packet/packet.json`, `detector-reuse.json`,
`resource-review.json`, `BOUND_DELTA.md`, `OPERATIONAL_ACCEPTANCE.md`,
`defect-families.json`, `stage-verdicts.json`, `source-identity.json`,
`checker-identity.json`, `exact-commands.json`, `handoff-final.json`.
All are under the new session; exact commands, launch/exit receipts, captured
draft bytes/hashes, measured times and every failed attempt are retained.

Before/after protected inventories cover2,118,566 old files, excluding this new
output session. **Preservation is VIOLATION**, not PASS:31 compiled classes changed
(one `acceptance/runs/m2-casts-red/.../Z3Solver.class`,30 legacy classes), and two
legacy compiled classes disappeared. Their recorded mtimes are around15:46 on
05/10, after the initial snapshot. No actor/cause is established; no restore was
attempted. `preservation-audit.json` pins observed new bytes, before/after hashes
and metadata. Current exact-build artifacts, corpus/spike/manifest/reference cache
do not appear in these deltas, but the global preservation gate remains failed.
This adds an integrity blocker independently of correctness/resource blockers.
Source before/after and dirty patches/status are retained separately. A final
packaging check pins report/status/handoff and command hashes; hash integrity is
not semantic pass.
No merge/deploy/cutover, data edits, cache refresh or milestone/user acceptance.
