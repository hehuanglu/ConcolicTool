# Bounded Integer–Boolean–Character–integral Math change and closure

Revision wbm-closure-v1, session `acceptance/runs/checkpoint-wbm-20261003-01`.
**Implemented and technically validated within the authorized bounded checkpoint.**
Final eligible copied build: `final-full-v3`, 228 unfiltered JUnit tests, zero
failures/errors/skips. All mandatory runners, validators and corruption controls
below pass. No milestone acceptance or M3 completion is recorded.

The user explicitly authorized this checkpoint extension, reopening wrappers and
minimal existing List<Integer> dependency repairs. Existing M3 technical/oracle
delegation remains in FINAL_APPROVAL.md. No new approval timestamp, identity,
user acceptance, M4 handoff or M6–M7 authorization is recorded. No real project,
merge, deploy or cutover is executed.

Java authority is the unchanged pinned Java 11 JLS (5.1.7/5.1.8, 5.2/5.3/5.6,
15.7, 15.12 and 15.25), pinned Java 11 API and local 11.0.27 source/runtime.
New Boolean/Character/Math API and Integer/Boolean/Character/Math source files
are in `references/cache/2026-10-03-wrapper-v1`, with provenance/hashes; the old
cache is preserved. Source files from the cache were read, never executed.
JDT supplies resolved facts; legacy and Z3 are not Java oracles.

The [context/signature matrix](/Users/hahoangloc/Working/ConcolicTool/acceptance/profiles/wrapper-math-context-v1.json) was drafted
before implementation and captured before the first red. It records exactly 27
API descriptors, declaration/conversion contexts, static qualification and
identity policies. The [reviewed CLI profile](/Users/hahoangloc/Working/ConcolicTool/acceptance/profiles/wrapper-math-v1.json)
contains 69 configurations, including required BRANCH/MCDC goals, two fresh
repeats and immutable fixture hashes. Review is assistant technical/oracle review
under M3 delegation, not a fabricated separate user approval.

Bounds remain String <=16 UTF-16 units; arrays/containers <=8; loop=3, depth=3,
paths=100, query=5000ms, job=60000ms, seed=0.

Shared BoxedRecord stores signed BV32 Integer, Bool Boolean and unsigned BV16
Character. RefValue/ObjectId/null remain distinct from payload. Character
unboxing zero extends before Java numeric promotion. Exact resolved owner/name/
descriptor/kind/receiver dispatch is added for the whitelist. Static type names,
qualified type names and static imports are supported; expression qualifiers are
explicitly rejected because their evaluation is not implemented.

Conversion IR and a shared execution conversion path cover parameters, local
initialization, assignment, returns, selected conditional branches, primitive
operators/conditions/casts, resolved invocation arguments and existing array
initializer/write/index/length contexts. General Object declarations/fields,
wrapper casts, boxed increment/compound assignment and boxed switch remain
explicitly unsupported. Java conversions execute before later operands/arguments;
receiver null is checked after argument evaluation. Unboxing null throws NPE.

Input wrappers are independently materialized once per graph ID using constructor
allocation inside codecs, preserving equal-payload distinct objects and aliases.
Target wrapper constructors remain unsupported. Java 11 source/runtime proves
Boolean singleton valueOf, Integer cache -128..127 and Character cache 0..127.
Supported derived IDs use these caches. Outside those ranges, payload operations
work but observable derived equality/escaping identities are guarded. Arbitrary
interning/freshness is not assumed. List elements retain their existing value/null
profile; observable element identity and cross-root element aliasing are excluded.

The List ternary red reproduced reference carrier 1 instead of payload 7; numeric
conditional promotion now goes through shared unboxing. A neighbor exposed a
second minimal dependency: singleton null List source emitted `Arrays.asList(null)`
and Java selected a null varargs array. Typed `(Integer)null` fixes materialization
without expanding List beyond size/get. Wrapper unboxing in array initializer/
write also had a preserved runtime red (13 expected, 5 modeled), now repaired.

Math abs/min/max preserve Java signed widths and MIN behavior. Exact operations
use solver-neutral overflow predicates and signed double-width BV arithmetic in
the adapter; concrete range checking uses BigInteger. Ordinary overflow wraps;
Exact overflow throws ArithmeticException. Character.compare returns x-y, not a
sign-only approximation.

Independent Java replay uses immutable pre-input, invokes the method once and
captures actual typed outcome/caller post-state/supported aliases. No expected
post-state becomes invocation input; alias classes use observable roots instead
of numeric ID label equality. Runtime/source/JSON preserve wrapper types, values,
null and supported aliases. Negative controls cover wrong payload/null default,
wrong exception/returned alias and malformed graphs/models.

Starting source matches all 78 finaltool files in the prior report. Toolchain
hashes match; baseline full JUnit independently reproduced 210 tests, 1 failure,
1 error, 0 skipped. Its capture reports INPUTS_CHANGED because implementation
advanced while its immutable initial copied build was running; this capture is
not claimed clean. Copied sources match the pre-change inventory; raw test/XML
results and that limitation are preserved. The focused red capture is clean.

Raw session directories: `baseline-full`, `focused-red`, `focused-green-1`,
`contexts-red`, `contexts-green`, `checker-red`, `checker-green`, `neighbors`,
`list-codec-red`, `list-codec-green`, `cache-probe`, `final-full`.
Earlier neighbor failure and every red remain immutable. The exact eligible v3 build, complete regressions, validators, corruption
controls and protected after-snapshot establish the scoped results below.

## Exact API and capability review

All dispatch requires the resolved Java 11 owner, descriptor and static/instance
kind; custom same-name methods, wrong overloads and wrong receivers are rejected.
The machine-readable matrix is the normative scoped inventory.

| Owner | Static signatures | Instance signatures |
| --- | --- | --- |
| java.lang.Integer | valueOf(I)Ljava/lang/Integer;, compare(II)I | intValue()I, byteValue()B, shortValue()S, longValue()J, equals(Ljava/lang/Object;)Z |
| java.lang.Boolean | valueOf(Z)Ljava/lang/Boolean;, compare(ZZ)I | booleanValue()Z, equals(Ljava/lang/Object;)Z |
| java.lang.Character | valueOf(C)Ljava/lang/Character;, compare(CC)I | charValue()C, equals(Ljava/lang/Object;)Z |
| java.lang.Math | abs(I)I / abs(J)J; min(II)I / min(JJ)J; max(II)I / max(JJ)J; addExact(II)I / addExact(JJ)J; subtractExact(II)I / subtractExact(JJ)J; multiplyExact(II)I / multiplyExact(JJ)J | none |

| Declaration / conversion context | Supported scope and review | Independent witness |
| --- | --- | --- |
| Parameters | exact three wrapper types, null, same/distinct graph objects | reads/identity/equals/returns in WrapperMathTest |
| Local initialization | primitive boxing, same-type reference initialization, constant assignment narrowing to Character | integerContext/booleanContext/characterContext/narrowConstant |
| Assignment | shared boxing/unboxing; binding rebinding preserves caller input root | contexts/rebind |
| Returns | unboxing to primitive, reference input alias, proven cache-derived boxes | reads/returns/boxedBooleanReturn; out-of-cache guards |
| Conditional expressions | resolved Java 11 result type; only selected arm converted once; primitive promotion or reference join | three typed ternaries/referenceTernary/boolCondition/ternaryOrder; existing List first |
| Primitive contexts | unbox before later operand; char numeric promotion; Boolean controls; unary/casts/widening | branch/unboxCast/widened/boolControls/mixedOrder |
| Invocation arguments | resolved formal types, left-to-right conversions and side effects | argumentOrder/bothArgumentOrder/wrapperArgumentOrder/instanceOrder |
| equals(Object) argument | runtime type/payload/null for known scoped wrapper/String/array/List objects and permitted primitive boxing | equals and wrongType/wrongChar/wrongBool; no arbitrary Object declarations |
| Existing array contexts | initializer/write/index/length unboxing and existing component conversion | arrayContext red/green; original array checkpoint gate |
| Type-name/FQ-name/static import qualification | exact Java owner/descriptor | factory methods/qualified/imported |
| Expression qualification | explicitly unsupported until qualifier evaluation is modeled | unsupportedQualifier/receiverOrder rejection |
| Other declarations / contexts | Object parameters/fields, wrapper casts, boxed increment/compound/switch explicitly unsupported | rejection controls and frontend binding/type guards |

Primitive boxing to unsupported Byte/Short/Long wrappers is rejected; invocation
constant narrowing is not added. Java 11 source validity determines permitted
assignment narrowing, rather than using same carrier sort as a type oracle.

## Preserved failures and repairs

The first focused red is [raw JUnit](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/focused-red/build/target/surefire-reports/jcat.domain.WrapperMathTest.txt):
11 tests, 2 failures, 9 errors. The first focused green has 11 tests with no
failure/error and 164 saved typed Java observation pairs. Context red/green
captures then cover array unboxing and corrupted alias/model rejection.
The singleton null List red preserves the generated source and Java compiler /
pre-observation failure; the typed-null fix passes that red and all eight existing
ReferenceSliceTest tests, including original and instrumented solver witnesses.

CLI feedback subsequently found an independent trace defect for boxed Boolean
atoms: modeled CFG conversion ID versus original Java atom ID. The preserved
[atomic trace red](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/boolean-trace-red/build/target/surefire-reports/jcat.domain.WrapperMathTest.txt)
reports JAVA_BRANCH_TRACE_MISMATCH. CFG now maps transparent conversions to the
original control atom, while retaining conversion provenance. The new atomic
BRANCH/MCDC test plus seven BranchReplayTest neighbors pass in
[trace green](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/boolean-trace-green/tests/stdout.txt).
Separate BRANCH and MCDC CLI feedback also passes. The first final-full attempt
was intentionally interrupted for that repair and is retained; it is not an
eligible receipt. No actual probe events were discarded and no oracle weakened.


The first eligible full build v2 passed 226 unfiltered JUnit tests. Its full
wrapper CLI profile then preserved multiplyExact int/long query timeouts; process
exit zero is not a solver-completion claim. An isolated pinned-Z3 probe compared
encodings. The adopted optimization keeps the signed double-width predicate and
adds the redundant disjunction a==0 or b==0. Multiplication by zero always fits,
so `(zero || fits)` equals `fits`; no Java expected behavior, scope or oracle is
changed. Its runtime red preserves UNKNOWN, and the focused green finds all four
normal/overflow SAT witnesses within 5000ms. The independent pinned-Java Exact
oracle checks 216 cases, plus 216 contradictory outcome queries required UNSAT.
A test-draft compile error (wrong Result field name) was corrected and retained
separately from that runtime red. The initial isolated probe had a JNI loading
error, also retained; v2 loads the already pinned libraries using the product
loading convention. The final mandatory gate is rerun from source v3.


## Final capability maturity and limits

| Capability | Concrete maturity in this checkpoint | Limit retained |
| --- | --- | --- |
| Typed Integer / Boolean / Character records | Implemented in shared reference/heap/graph infrastructure; runtime, solver-model, replay and codec witnesses cover all three payload types and null | No other wrapper kinds or arbitrary Object declarations |
| Parameters / locals / assignment / returns | Input aliases, distinct equal payloads, rebinding and returned input aliases independently replayed; supported conversions reviewed per context | Fields, wrapper casts, boxed increment/compound/switch remain unsupported |
| Conditional and primitive conversions | Shared unboxing/promotion repairs the original List carrier defect; three wrapper ternaries, primitive contexts and existing array contexts verified | Conversion contexts outside the matrix are rejected |
| Exact API dispatch | 27 signatures implemented and checked against resolved owner/descriptor/kind/receiver; wrong overload/custom owner controls reject | No parsing/formatting/String overload/constructor/Unicode Character APIs or float/double solving |
| Evaluation / exception order | Original and instrumented Java match receiver/argument order, null-unboxing NPE, side effects and typed outcomes | Static expression qualification is explicitly unsupported |
| Input identity | Runtime/source materialize one fresh object per graph ID, retaining aliases and equal-payload distinct objects; all three wrapper input types covered | No cross-root List element identity claim |
| Derived identity | Boolean singleton and required Integer/Character cache ranges are source/runtime proven; boundary controls verified | Integer/Character outside proven caches guard observable equality/escaping identity; no universal interning/freshness claim |
| Integral Math | All 12 int/long overloads implemented; signed MIN/MAX/zero, mixed/equal operands, wrapping vs Exact exceptions, 216 pinned-Java Exact checks and 216 wrong-outcome UNSAT controls | Other overloads are unsupported |
| Math symbolic search | Final reviewed profile finds normal/overflow witnesses with 408 SAT / 374 UNSAT and no UNKNOWN/ERROR, including both fresh multiplyExact repeats | Evidence is bounded search, not exhaustive Java semantics proof |
| List dependency | Original ternary and singleton-null source failures repaired; all existing size/get JUnit and full gates pass | General List expansion and element identity remain excluded |
| Codecs / independent replay | All three wrapper codecs verified with 36 typed roots and 7 malformed controls; source/model/graph and alias corruption controls reject | Graph schema remains scoped; known wrong-type objects do not imply arbitrary Object support |
| Final validation eligibility | Real full JUnit 228/0/0/0, standalone domain compile and pinned toolchain; full 552 CLI runs and all validators pass from the exact tested build | Technical checkpoint closure only; user milestone signoff and broader M3/M4/M6–M7 remain unrecorded |

## Final gate results

| Fresh phase | Runs / inputs | SAT / UNSAT / UNKNOWN / ERROR | Repeat pairs | Raw coverage |
| --- | --- | --- | --- | --- |
| M2 primitive | 176 / 446 | 404 / 1666 / 0 / 0 | 88, identical scoped bytes | 130 PASS, 46 PARTIAL |
| M2 supplements | 84 / 164 | 144 / 650 / 0 / 0 | 42, identical scoped bytes | 64 PASS, 20 PARTIAL |
| Reference/String/array | 154 / 680 | 766 / 892 / 0 / 0 | 77, identical scoped bytes | 132 PASS, 22 PARTIAL |
| Wrapper/Math | 138 / 406 | 408 / 374 / 0 / 0 | 69, identical scoped bytes | 138 PASS |

Total: 552 runs, 1696 concrete inputs, 1722 SAT, 3582 UNSAT, zero UNKNOWN/ERROR,
276 fresh-process repeat pairs without differences. Each input has original and
instrumented Java replay (1696 + 1696), with explicit source witnesses adding
28+28 M2 and 10+10 reference replays. Reference-bearing replay saves actual
pre/post observations separately from immutable pre-input and expected post-state;
pure primitive parameters are by-value and have no caller object/alias state.
The profile inventory has 976 original plus 976 instrumented typed pre/post
observation pairs; remaining primitive-only cases retain typed values and actual
Java outcome/trace receipts. No observation-file count is substituted for input count.

Process/materialization/driver are PASS for all 552. Solver is PASS for 494 and
NOT_RUN for 58 seed-only runs; neither is conflated with solver SAT.
Raw oracle remains PARTIAL for all 552. No raw PARTIAL or bound hit is rewritten.
M2 retains 46+20 partial coverage runs, and reference/String/array retains 22.
Every uncovered goal retains a disposition: M2 41 source arguments, 21 separate
source-input witnesses and 16 bounded-completion exclusions; the checkpoint
validators retain bound goals without claiming completion or infeasibility.
No unresolved goal lacks disposition. There is no M6 five-run determinism claim.

The reference/String/array profile remains exactly 77 reviewed configurations;
680 inputs replace the prior snapshot's 684 through the current typed conversion/
solver model paths. This is not suppression: fixture/profile hashes and all
configurations/goals are joined by the full validator, with all partials retained.
The previous report is a starting snapshot, not the current source oracle.

[Final gate ledger](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-gate-ledger-v2.json),
[M2 validators](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/matrix-validation-v3/summary.json),
[supplement validators](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/supplement-validation-v3/summary.json),
[reference/String/array validators](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/rsa-validation-v3/summary.json),
[wrapper/Math validators](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-validation-v3/summary.json).

The source arguments/witnesses are technical/oracle review under existing M3
and M2 delegation, not a new user approval record. Full graph equivalence and
unbounded proof are not certified by these validators.

## Raw evidence and integrity anchors

- [Initial source/config match to previous report](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/source-start-prior-report-comparison.json), [initial dirty status](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/dirty-status.txt), [dirty binary diff](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/dirty.diff).
- [Baseline full JUnit](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/baseline-full/tests/stdout.txt), [baseline capture limitation](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/baseline-full-capture/phase.json), [focused red draft capture](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/focused-red-capture/inputs.json), [first focused green](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/focused-green-1/tests/stdout.txt).
- [Array conversion runtime red](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/contexts-red/tests/stdout.txt), [context green](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/contexts-green/tests/stdout.txt), [singleton-null List red](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/list-codec-red/tests/stdout.txt), [List/neighbor green](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/list-codec-green/tests/stdout.txt).
- [Preserved full-profile multiply timeouts](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-validation-v2-red/profile.json), [inconclusive/different old repeat](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-validation-v2-red/repeat.json), [runtime query red](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/exact-query-red-v2/tests/stdout.txt), [Exact/query green](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/exact-query-green/tests/stdout.txt), [pinned encoding probe](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/multiply-query-probe-v2/run/stdout.txt).
- [Final unfiltered test receipt](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-full-v3/tests/receipt.json), [final JUnit raw log](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-full-v3/tests/stdout.txt), [clean final capture](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-full-v3-capture/phase.json), [80 source/test hashes](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-full-v3/source-hashes.json).
- [Math SMT query](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-mulL-BRANCH-1/query-0/constraints.smt2), [SAT model](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-mulL-BRANCH-1/query-0/model.txt), [original Java replay](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-mulL-BRANCH-1/input-1/JcatReplay.java), [actual Math outcome](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-mulL-BRANCH-1/input-1/replay-stdout.txt), [instrumented trace verdict](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-mulL-BRANCH-1/input-1/branch-replay/trace-verdict.txt).
- [Immutable boxed pre-input](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-referenceTernary-BRANCH-1/input-1/pre-input-graph.json), [expected post-graph](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-referenceTernary-BRANCH-1/input-1/expected-post-graph.json), [actual pre-state](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-referenceTernary-BRANCH-1/input-1/actual-pre-state.json), [actual post-state](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-referenceTernary-BRANCH-1/input-1/actual-post-state.json), [alias/type/payload contract](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-profile-v3/M3WrapperMath-referenceTernary-BRANCH-1/input-1/replay-contract.json).
- [Three wrapper codecs](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-codecs-v3/identity.json), [runtime graph](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-codecs-v3/evidence/runtime-input-graph.json), [fresh-constructor emitted source](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-codecs-v3/evidence/WrapperGraphSourceWitness.java), [independent runtime/source observations](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-codecs-v3/evidence/source-runtime-observation.json).
- [Cache source/runtime probe](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/cache-probe/runtime/stdout.txt), [new references provenance/hash manifest](/Users/hahoangloc/Working/ConcolicTool/references/cache/2026-10-03-wrapper-v1/manifest.json), [verified reference bytes](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/reference-verification.json).
- [Domain/toolchain identity](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-boundaries-v3/identity.json), [pinned runtime/JNI/dependency hashes](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-boundaries-v3/toolchain-hashes.json), [copied offline dependency inventory](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/final-boundaries-v3/dependency-cache-hashes.json).
- [Wrapper resealed corruption controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/wrapper-controls-v3-v2/summary.json), [array resealed corruption controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/rsa-controls-v3/summary.json), [CFG controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/cfg-controls-v3/summary.json), [MC/DC controls](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/mcdc-controls-v3/summary.json), [bounded original Java and wrong-oracle control](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/bounded-source/identity.json).
- [Protected before](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/protected-before.json), [protected after](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/protected-after.json), [preservation verdict](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/preservation.json).

Protected preservation: all 654339 pre-existing files are byte-identical, none
missing, no unexpected additions. The only eight additions to protected roots
are the authorized new reference snapshot. The new change-session directory is
excluded from old-evidence preservation and has exclusive fresh phase outputs.
All original reds, draft captures, failed helper attempts, interrupted full run,
old eligible-build timeout evidence and source/config versions are retained.
FINAL_APPROVAL.md, AGENTS.md, ACCEPTANCE_CRITERIA.md, TOOLCHAIN.md and architecture
bytes match session start; no approval record or identity/timestamp is fabricated.

## Changed files and remaining dependencies

Production: new `BoxedRecord.java`; updated `ValueGraph`, `ObjectId`,
`ReferenceIdentityPool`, `ReferenceInputs`, `SymbolicReference`, `TypedHeap`,
`PrimitiveExecution`, `LibraryRegistry`, `ControlFlowGraph`, `PrimitiveLowerer`,
`Z3Solver`, `ValueGraphCodec`, `ValueGraphJson` and `ReplayObservation`.
Tests: new `WrapperMathTest.java` (17 tests) and `WrapperRegistryTest.java`.
Existing tests/oracles were not suppressed or weakened.

Evidence tooling: `wrapper_session.py`, `run_wrapper_profile.py`,
`wrapper_boundaries.py`, `wrapper_graph_witness.py`, `WrapperGraphWitness.java`,
`test_wrapper_replay_contract.py`, `checkpoint_validate.py` (optional profile
selection), and `validate_replay_contract.py` (strict typed wrapper records).
Fixture/profile: `M3WrapperMath.java`, `wrapper-math-context-v1.json`,
`wrapper-math-v1.json`. Documentation: this report, JAVA_SEMANTICS_PROFILE.md,
references/README.md, finaltool/README.md, VALIDATION_INDEX.md and
M2_CONTEXT_HANDOFF.md. The initial fixture/matrix/session helper drafts were
created before the input/draft capture; the initial dirty-status inventory has
no wrapper additions. This is distinguished from pre-existing user dirty work.
The new eight-file reference snapshot adds provenance only; dependencies/tools
and the Maven POM remain unchanged.

[Closure source/config/oracle/checker hashes](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/closure-hashes-v2.json)
and [changed-file inventory](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/checkpoint-wbm-20261003-01/changed-files-final-v2.json)
are derived from captured drafts/current source, not from a clean-Git assumption.
All pre-existing user work and protected evidence are preserved.

No implementation dependency blocks eligibility inside this authorized
checkpoint. Remaining exclusions are deliberate capability boundaries: general
List/Object/fields/extra wrappers, unproven derived identities, unsupported
conversion/qualification forms, extra APIs/arrays and float/double solving.
Bounded goals retain their raw status and dispositions. Milestone acceptance,
M3 completion, M4 handoff, M6–M7, real-project execution, merge/deploy/cutover
remain unauthorized and were not performed. The index/handoff now points here;
future continuation must start from this tested source/config revision and review
any new scope/oracle delta explicitly.
