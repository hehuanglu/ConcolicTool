# Reference–String–1D integral-array change and closure report

Revision rsa-closure-v1-final, 2026-10-03. Authoritative report for `acceptance/runs/checkpoint-rsa-20261003-01`.

**Scoped repairs and independent evidence are complete. Checkpoint/M3 remain PARTIAL.**
The completed unfiltered full JUnit run has 210 tests, 1 failure, 1 error and 0 skipped;
both failures belong to the paused List dependency. The complete checkpoint and M2
profiles ran from that exact final copied build, but are explicitly **ineligible
diagnostic evidence**, not a passed mandatory final gate. No milestone acceptance,
M4 handoff, M6–M7 claim, real-project execution, merge, deploy or cutover occurred.

Replay now invokes unchanged Java from immutable caller inputs and independently
captures typed caller post-state and return/exception once. `[1]` starts as `[1]`,
returns `1` and finishes as `[2]`. Observable aliases use root equivalence classes,
not unrelated numeric ID labels. A second defect found during the complete profile—
using another seed alias's symbolic array length—was also repaired and revalidated.

## Authority, starting snapshot and Java decisions

Existing Level A/M3 technical/oracle delegation in [FINAL_APPROVAL.md](/Users/hahoangloc/Working/ConcolicTool/FINAL_APPROVAL.md)
and this user request cover these changes. No new approval, identity or user
acceptance was inferred. The M3 delegation record is 2026-09-27T18:39:13.839Z,
with its original user log location retained in FINAL_APPROVAL.md.

[Audit hash comparison](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/audit-delta.json) matched the audit starting revision.
The audit's selected green CLI build was not reused as final source evidence.
All final Java source and tests were repinned and compiled in a fresh copied build.
Existing RefValue/ObjectId, allowed-ID pool, typed heap, Seq&lt;BV16&gt; String backend,
signed BV32 indices/unit decode, and five-type Select/Store were retained.

Semantic sources are the pinned Java 11 JLS 15.7, 15.10.4, 15.12.4.2, 15.21.3,
15.26 and String API in [reference cache and provenance](/Users/hahoangloc/Working/ConcolicTool/references/README.md).
JLS/API determine Java behavior within D03/D04/D08/D10/D15 and A02/A05/A06 scope;
JDT, Z3 and legacy output do not serve as Java oracles. The two required installed
skills and boundary checker match their repository copies; see
[skill identities](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/installed-skill-identities.json).

Reviewed bounds are unchanged: String 16 UTF-16 units, arrays 8, loop 3, depth 3,
paths 100, query 5000 ms, job 60000 ms, seed 0. Four String signatures only:
`length()`, `charAt(int)`, `substring(int,int)`, `equals(Object)`.

The [versioned fixture/goal profile](/Users/hahoangloc/Working/ConcolicTool/acceptance/profiles/reference-string-array-v1.json)
contains 77 configurations / 68 methods, BRANCH plus reviewed MCDC configurations,
two fresh repeats, exact fixture hashes and every emitted source-mapped goal.
The [capability matrix](/Users/hahoangloc/Working/ConcolicTool/acceptance/profiles/reference-string-array-capabilities-v1.json)
records required assertions and unsupported dispositions. Array element compound
assignment and prefix/postfix increment remain explicitly UNSUPPORTED; rejection
is verified. Additional String APIs including isEmpty, other array kinds, general
object fields and enhanced-for remain outside this checkpoint. List/boxed work is paused.

Literal/derived String identity guards remain. Only a String `$outcome` from that
unsupported identity policy may be marked unchecked; content/types/null and all
input alias classes remain checked. Input/array alias masking is rejected.
A zero-arity caller input graph is explicitly empty roots plus empty nodes;
unreachable, dangling, wrong-type and oversized graphs remain invalid. These are
reviewed representation/oracle decisions, not a changed Java expected result.

## Final implementation

Six existing Java files were changed:

- [JavaReplay.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/driver/JavaReplay.java): materialize pre-input only; retain caller roots; invoke once; capture actual pre/post state and exact runtime exception; compare normalized contracts.
- [ReferenceInputs.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/ReferenceInputs.java): separate preGraph/postGraph; validate outcome shape and decoded model carriers/ranges, including unused scoped array slots.
- [PrimitiveExecution.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/PrimitiveExecution.java): preserve each expression's symbolic length/content selection while sharing latest concrete heap content. Seed aliasing does not prove aliasing in a subsequent model.
- [ValueGraph.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/ValueGraph.java): allow an exactly empty zero-arity input graph.
- [PrimitiveCheck.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/cli/PrimitiveCheck.java): completed replay owns its pre/post artifacts; bounded prefixes own separate prefix artifacts, avoiding duplicate CREATE_NEW writes.
- [ProducerBundle.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/reporting/ProducerBundle.java): seal graphs, observations/contracts and verdicts; pin bounds and replay schema 2.

New [ReplayObservation.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/driver/ReplayObservation.java)
is a JDK-only actual observer with no expected graph/model access.
[ReplayContract.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/driver/ReplayContract.java)
adapts expectations without constructing invocation inputs. Original and
instrumented replay share the same immutable-input/post-state contract.

Eight new JUnit files cover replay mutation/exception/alias negatives, zero-arity,
invalid model decode, strict mask policy, ID relabeling, CLI artifact integration,
UTF-16/signed indices/five-type operations, and root-dependent array terms.
Harness changes independently join graphs/contracts/observations to inputs and
producer seals, inventory the full reviewed profiles, retain goal dispositions,
and compare new semantic artifacts across repeats. Strict checker reds for a
forged type suffix, boolean schema version and null result mask were repaired;
re-sealed corruptions must fail joins rather than merely stale hashes.

The exact session delta and before/after file hashes are in
[changed-file inventory](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/changed-files-v2.json) and [session diff](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/session-source-v2.diff).
No existing JUnit was removed, filtered from the full run, or given a changed oracle.

## Red, green and independent oracle evidence

- Primary runtime red: [7-test replay baseline](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/replay-red/build/target/surefire-reports/jcat.domain.ReplayPostStateTest.txt) has 3 failures and 3 errors, including post-state input corruption and accepted wrong mutation/alias expectations. Its [old driver](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/replay-red/raw-replays/replay-state-d0ab137f-1b35-43a3-9e5c-fdaac1c8346c/original-0/JcatReplay.java) initializes the argument from `[2]`, then calls the original mutation expecting return 1.
- Final positive `[1] → return 1 → [2]`: [pre graph](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/replay-state-bdd59322-41f8-4983-803e-452e30d4e12d/original-0/pre-input-graph.json), [expected post graph](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/replay-state-bdd59322-41f8-4983-803e-452e30d4e12d/original-0/expected-post-graph.json), [actual pre](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/replay-state-bdd59322-41f8-4983-803e-452e30d4e12d/original-0/actual-pre-state.json), [actual post](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/replay-state-bdd59322-41f8-4983-803e-452e30d4e12d/original-0/actual-post-state.json), [driver](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/replay-state-bdd59322-41f8-4983-803e-452e30d4e12d/original-0/JcatReplay.java). [Raw replay index](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/raw-replay-index.json) also identifies intentional rejected controls.
- Array prefix red: [requested/concrete prefix](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/checkpoint-profile-v2/M3Checkpoint-byteMultiple-BRANCH-1/prefix-replay.json), [query](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/checkpoint-profile-v2/M3Checkpoint-byteMultiple-BRANCH-1/query-11/constraints.smt2), [model](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/checkpoint-profile-v2/M3Checkpoint-byteMultiple-BRANCH-1/query-11/model.txt); short[] reproduced the same defect. [Corrected baseline red](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/array-root-red-v2/build/target/surefire-reports/jcat.domain.ArrayRootLengthTest.txt) rejects a legal two-root length obligation as UNSAT; [green](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/array-root-green-v2/build/target/surefire-reports/jcat.domain.ArrayRootLengthTest.txt) returns SAT and explores all five multiwrite methods without contradiction.
- UTF-16, boundaries, order, repeated allocations and explicit unsupported operations: [final 6-test matrix](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/build/target/surefire-reports/jcat.domain.CheckpointVerificationTest.txt), with preserved original Java replays, queries, models and graphs under raw-replays.
- Palindrome first mismatch: [new witness graph](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/checkpoint-4509aa22-c0f6-42ab-87be-5768c1d3d93e/palindrome-witness-graph.json), [query](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/checkpoint-4509aa22-c0f6-42ab-87be-5768c1d3d93e/palindrome-query.smt2), [model](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/raw-replays/checkpoint-4509aa22-c0f6-42ab-87be-5768c1d3d93e/palindrome-model.txt). Its length is greater than 1 with unequal endpoint units, and Java returns false. `손` has one UTF-16 unit and returns true; it cannot witness that path. No provenance exists for the user's exact historical run.
- All three codecs: [runtime/JSON/source witness](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/graph-witness-v2/identity.json), with raw graphs, generated Java, actual observations and malformed JSON controls. Equal content with distinct identities, null, empty/NUL/escaping/BMP/surrogates and five array types are represented explicitly.
- Extra source assertions: [reference witness](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/reference-source-witness-v2/replay/stdout.txt) has 10 original + 10 instrumented replays and 4 alias negatives; [primitive closure witnesses](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/m2-source-witness-v2/replay/stdout.txt) supplies independently authored source inputs; [fresh bounded source oracle](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/bounded-source-v2/identity.json) preserves 10 assertions plus a rejected wrong oracle without claiming JCAT bound-three completion.

Earlier interrupted/timed-out phases, artifact-collision reds and harness setup
failures remain saved. `array-root-red`/the first green attempt contain a null-seed
test setup NPE and are not the root-length defect's evidence; the corrected v2 red
is used. Two earlier compilation failures have finished=false deadline receipts,
not source syntax evidence. They did not recur in the final complete profile.
No legacy runner was rerun to inspect evidence.

## Completed checks and mandatory gate status

| Check | Result | Scope/eligibility |
|---|---|---|
| Unfiltered full JUnit | 210 tests, 1 failure + 1 error, 0 skipped | Completed; FAIL on paused List dependency |
| Domain compile / boundary | PASS / PASS | Exact final domain; Java 11, -proc:none, no JDT/Z3 dependency |
| Complete checkpoint profile | 154 runs; 684 inputs; 770 SAT / 890 UNSAT / 0 UNKNOWN / 0 ERROR | All process/materialization/driver PASS; solver 144 PASS, 10 NOT_RUN; raw oracle 154 PARTIAL |
| Full M2 primitive matrix | 176 runs; 446 inputs; 404 SAT / 1654 UNSAT | Diagnostic from final failed-full-suite build |
| M2 closure supplements | 84 runs; 164 inputs; 144 SAT / 650 UNSAT | Diagnostic from same build |
| CFG/stage/evaluation/producer/profile/golden/repeat validators | PASS for applicable checks | Integrity and scoped review, not milestone certification |
| Fresh repeat artifact equality | Checkpoint 77 groups/16,272 pairs; M2 88/9,374; supplements 42/3,795 | Two fresh repeats; no M6 five-run determinism claim |
| Corruption controls | PASS | Typed state/alias/graph, 11 CFG, 5 MCDC, canonical and 12-artifact repeat controls |
| Protected baseline | 425,615 before = after; UNCHANGED | All previous corpus/spike/manifest/cache/legacy source/saved run files |

Both M2 batches have 0 UNKNOWN and 0 ERROR queries. Matrix process, materialization
and driver are 176 PASS; solver is 166 PASS / 10 NOT_RUN; raw oracle is 176 PARTIAL.
Supplements have 84 PASS for process/materialization/driver, solver 76 PASS /
8 NOT_RUN, and raw oracle 84 PARTIAL. Per-input compile, replay and trace receipts
remain separate in run-status reports.

The final checkpoint has 132 raw coverage PASS and 22 PARTIAL reports; the latter
retain bound hits. No emitted edge/MCDC goal lacks an undisposed witness. Eleven
first-repeat bound dispositions are retained, not declared infeasible.
M2 gaps retain 41 reviewed Java source arguments, 21 independent source-input
witness dispositions and 16 bounded non-completion dispositions. No unresolved
goal remains in those reviewed sidecars, and raw PARTIAL statuses were not rewritten.

Receipts: [full JUnit](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/tests/receipt.json),
[domain/boundary identities](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-boundaries-v2/identities.json),
[checkpoint validators](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/checkpoint-validation-v3/summary.json),
[checkpoint goals/stages](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/checkpoint-validation-v3/profile.json),
[M2 matrix checks](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/m2-matrix-validation-v2/summary.json),
[supplement checks](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/m2-supplement-validation-v2/summary.json),
[M2 source/witness/bound dispositions](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/m2-matrix-validation-v2-goals.json),
[supplement dispositions](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/m2-supplement-validation-v2-goals.json),
[typed corruption controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/controls-v4/summary.json),
[CFG controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/cfg-controls-v2/summary.json),
[MCDC controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/mcdc-controls-v2/summary.json),
[all counts](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/closure-facts-v2.json).

## Per-capability verdicts

| Capability | Technical verdict under reviewed bounds |
|---|---|
| Reference/null/identity/typed heap; alias/distinct/rebinding/shadowed/derived roots | Scoped evidence PASS; general object fields excluded |
| Immutable pre-input and independent post-state/return alias/exact exception | PASS for original and instrumented replay; negative controls reject corruption |
| Runtime/source/JSON codecs and invalid graph/model decode | PASS for scoped types, ranges, null/content/aliases and malformed controls |
| Four String APIs and UTF-16/signed boundary behavior | Scoped evidence PASS; observable literal/derived identity remains guarded |
| Palindrome mismatch | New valid SAT witness PASS; historical run provenance MISSING |
| Five 1D integral array types and reviewed simple operations | Scoped evidence PASS, including multiwrite aliases and root-length repair |
| Loop/container bound completion | PARTIAL; explicit goal dispositions, never infeasibility or completion |
| Array element compound/increment, extra String APIs and other excluded constructs | Explicit UNSUPPORTED; not silently approximated |
| List/boxed and mandatory full-suite eligibility | Pending separate dependency; checkpoint/M3 PARTIAL |

## Source, configuration, toolchain and preservation identities

Final Java source/tests inventory SHA-256:
`239684bca8f7b7f4dcaf70ebb2e11ca8dd45e7a434da90f464389e251240a67c`.
Checkpoint profile SHA-256:
`30169af708f806415ded7f0b3736892de4814b4a3dc2e9a1b425ac6fc9e38954`.
Full JUnit receipt SHA-256:
`c0654b847d342deeb97caf060accaced3eaadefa67313a926dd1fee8bd2bd18d`.
All declared source/configuration/oracle/checker inventory SHA-256:
`fbc6ab88f01fa226480fe8d43caee6be23786f93357adb323d1ec161c1530674`.

Individual exact hashes and compiled class identities:
[source/config/oracle/checker hashes](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-source-config-oracle-hashes.json),
[tested build identity](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/tested-build-identity.json),
[Java 11.0.27/JDT 3.33.0/Z3 4.16.0/JNI/dependencies](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-boundaries/toolchain-hashes.json),
[profile/build/fixture joins](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/checkpoint-profile-v3/identity.json).
Offline Maven and copied builds were used throughout; no version refresh,
annotation processing or reference-cache code execution occurred.

[Protected before](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/protected-before.json) and [protected after](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/protected-after.json)
both hash to `108faed65f34e443a4c7da59f9615a05799b872b3161018e8f377f4045f3b738`;
[preservation verdict](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/preservation.json) reports no changed/missing/added protected file.
Preexisting dirty/untracked work was retained and changes were measured against
session before copies, not a clean Git assumption.

## Separate List prerequisite and continuation

The full suite's [unchanged ReferenceSliceTest failure/error](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-rsa-20261003-01/final-full-junit-v4/build/target/surefire-reports/jcat.domain.ReferenceSliceTest.txt)
reproduces `first([7,9])`: Java expects 7, the model returns reference carrier 1.
The solver witness is also rejected by the new typed Java replay. Diagnosis is
in [the existing List blocker report](/Users/hahoangloc/Working/ConcolicTool/acceptance/M3_FULL_JUNIT_LIST_BLOCKER_20260930.md).
The suite's existing TemporaryFolder removed that failing test's temporary raw
witness directory; it is MISSING, not reconstructed or relabelled from older runs.
Assertion/XML/stack and the historical standalone List diagnosis are retained.

Minimal separate dependency task: under new instructions that resume List/boxed,
repair numeric conditional promotion to unbox the Integer payload on concrete and
symbolic paths; preserve null-unboxing NPE, evaluation order and trace. Keep the
current `first`/`get`/dual/alias tests and Java oracles; reproduce nonempty/empty/null,
wrong-outcome and solver-witness controls. Then run unfiltered full JUnit and domain
checks, followed by mandatory M2 + supplements + this complete checkpoint profile
and fresh repeats from the exact eligible build. Changed code invalidates affected
evidence. No such List repair or milestone signoff is authorized by this checkpoint.
