# Reviewed M3-NL six-context source-derived heap/loop contract v1

Assistant technical review under the user's exact delegation in `authority.json`
(2026-10-05T09:39:39.088Z, original JSONL line12). This is a reviewed contract
revision within that authority, not milestone or operational acceptance.

Generated input containers remain0..8; String remains0..16 UTF-16 units, with
null and all65536 code units retained. Depth3, paths100, query5000ms, job60000ms
and seed0 remain fixed. APIs/helpers/fields/List do not expand. List development
is paused; every existing List test is unchanged and remains in the full gate.

Each of the six exact bindings has one source allocation. For longest-substring,
per-object and total allocated integral cells are128; for the other five both
are26. Each permits one target integral-array allocation. Inputs consume the
separate existing input pool, not this target allocation budget. Accounting is
cumulative per invocation; these sources allocate once, so this also bounds
their peak retained internal cells. Defaults for other sources retain internal
array8 and their previous allocation behavior. The candidate256 cells/16
allocations is not adopted: no second allocation exists in these six sources.
128 is the minimum needed by the compulsory128-cell object; no optimality or
general sufficiency for all63 declarations is claimed.

Loop overrides use exact original UTF-16 source starts. Longest-substring:
149→16 and254→16 (right moves at most16, left advances at most15).
The inner-loop16 is an explicitly conservative input16 envelope, not a claim
that16 is minimal:15 body entries suffice for this source;14 blocks the repeated16
witness. The unused one-entry allowance admits no extra body under the unchanged
String16/source predicates. No scheduling/encoding optimality is claimed. Anagram:
186→16 and319→26. Construct:129→16 and238→16. Unique:128→16 and214→16.
Difference:115→16 and210→17; the17th body must execute to observe charAt(16)'s
exact StringIndexOutOfBoundsException when no difference is found in String16.
Replacement:169→16. All other loop sites retain3. Full binding ID AND SHA256
of original source bytes must match; changed/unreviewed same-name source gets
the default policy. No source goal, CFG edge or missing-goal disposition is
removed. An operational predicate is not a target source coverage goal.

Independent Java11 source witnesses determined these bounds. The six red tests
all failed on the old CONTAINER_BOUND, with0 compile/setup errors. Green tests
exercise empty, null, surrogate,16-unit repeated/distinct inputs and the26-cell
scan; pinned witness queries must be SAT and deliberately wrong normal outcomes
must be UNSAT. Reflection uses independently compiled unchanged Java source,
not JDT/Z3/legacy as oracle. Original and instrumented replays remain separate.
Focused receipts and each attempt's execution nanoseconds/visited count are
saved; final telemetry and kernel/process-tree measurements are additional
operational evidence. A successful witness does not prove all missing paths.

Graph roles are explicit: input constructors/decoders/ReferenceInputs reject
array9; heap/post-state nodes and purpose-selected runtime/JSON/source codecs
permit produced integral arrays up to128, keeping every typed element and alias.
Post graphs cannot bypass input validation. List8 and String16 are unchanged.
Transport capacity128 does not authorize allocation in an unrelated method.
Solver input constraints/model decoding still use8; internal arrays use typed
zero arrays and Store/Select, not128 new free symbolic input variables. Aggregate
allocation checks include symbolic preceding lengths, not concrete seed totals.

Negative dimensions and evaluation order retain exact Java exceptions. Exceeding
operational heap budget yields INTERNAL_HEAP_BOUND/PARTIAL, no outcome/exception
or post-state/replay credit. Bound receipts include requested length, allocated
cells/count and limits. No OutOfMemoryError is synthesized. Initializer storage
budget is checked before element effects, following JLS10.6 allocation order.
Fresh invocations reset counters and heap state. Alias/mutation, narrowing,
negative-size effects, returned128, input9 and cumulative/count controls are
independently replayed or explicitly operational controls.

Producer config identifies the purpose contract and sealed execution-bounds
artifact. The sidecar carries exact source/binding, default and overridden loop
limits, heap and input limits. Read-only validators retain historical v1 receipts
and reject altered input bounds, candidate256/16 limits, loop3 substitution and
wrong source/snapshot identity. Synthetic fault controls only validate checkers;
the healthy positive uses an actual emitter run.

Java authority: [JLS15.10.2](https://docs.oracle.com/javase/specs/jls/se11/html/jls-15.html#jls-15.10.2),
[JLS10.6](https://docs.oracle.com/javase/specs/jls/se11/html/jls-10.html#jls-10.6),
[JLS14.14.1](https://docs.oracle.com/javase/specs/jls/se11/html/jls-14.html#jls-14.14.1),
[String Java11](https://docs.oracle.com/en/java/javase/11/docs/api/java.base/java/lang/String.html).
Reference cache is not refreshed or executed.

Full integration gates, source/query completeness, remaining observations,
detector positives, UNKNOWN/resource/repeat debt and historical integrity
VIOLATION remain independent prerequisites. Freeze/campaign/closure labels
stay pending until their actual required evidence passes.

Exact-build focused cost observations are saved in
`six-source-witness-measurements.json`:29 independent-source concrete executions,
0 PARTIAL, with maximum IR visited counts539..778 and maximum per-binding model
execution times1.17..42.94ms on this invocation. These exclude frontend, solver,
compile, replay and IO, and are not cold/warm matched timings. They support the
feasibility of the source-tight concrete budget; they do not claim solver/path
completion or that a larger gratuitous budget would improve operation.

`bound-countercontrols/summary.json` preserves29 actual source-derived controls:
11 reduced loop-site budgets block obligatory Java outcomes/exceptions and18
reduced object/cell/allocation budgets yield explicit PARTIAL with no fabricated
exception. The longest-substring inner control is explicitly14, not a false
claim that15 would block. Concrete source witnesses do not discharge encoding
cutoffs measured by `six-query-cases-v2`.
