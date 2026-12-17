# Candidate D15 delta — internal allocation separate from generated inputs

Status: CANDIDATE_REQUIRES_CONTRACT_REVIEW; NOT_IMPLEMENTED. D08 and D15 unchanged.
This is a proposed deviation from the current all-container8 policy, not a routine
technical decision or a recorded user acceptance. No API/helper/fields/List scope
extension. Six methods remain IN_SCOPE regardless of approval outcome.

Current PrimitiveExecution array-new checks negative size first (Java target
exception), then length<=8 and emits CONTAINER_BOUND; array-init also stops above8.
ReferenceInputs, ValueGraph, replay/source/JSON codecs and read-only graph validators
use8. Thus changing one constant would leave an inconsistent representation and
may cause codec or reporting errors. Internal arrays26/128 are compulsory even for
empty non-null String input; input String16 and loop3 do not make these allocations
small. Treat this as BOUND_LIMIT_WITH_MISSING_COMPLETION, not algorithm infeasibility.

Candidate policy for review:

- Keep generated input containers0..8, String input0..16 UTF-16, all D08 budgets.
- Permit target internal 1D integral arrays up to128 elements per object, with a
  per-execution aggregate ceiling of256 live integral cells and at most16 target
  allocations. These numbers are a proposed conservative starting budget, not
  measured acceptable cost or proven sufficient for all63 methods.
- Negative dimensions retain exact NegativeArraySizeException. Null/bounds/order
  semantics remain Java11. Exceeding internal budget emits INTERNAL_HEAP_BOUND
  PARTIAL with requested size/live cells/allocation count/node+occurrence and no
  fabricated outcome/replay. Do not model this budget as OutOfMemoryError.
- Derived return arrays and caller post-state can exceed input8 only when produced
  by authorized target allocation. Separate input and post-state/heap validation
  contracts; do not relax original input graphs. Internal cells are distinct from
  reference-pool input slots. Mutation/alias and solver Store/Select stay exact.
- Distinguish INPUT_CONTAINER_BOUND, INTERNAL_HEAP_BOUND and STRING_BOUND in
  configuration, canonical receipts, failure packets, goals/dispositions and
  validators. Budget checks are operational prefixes, not target-source branches
  for coverage denominator. Retain historical CONTAINER_BOUND8 receipts unchanged.
- Serialize every actually produced internal/returned cell with proper component
  narrowing and UTF-16 semantics. No truncation, sparse omission or model/outcome
  cache. Source emission/runtime/JSON and original/instrumented observation must
  agree on alias and contents. Keep domain free of JDT/Z3 handles.

Impacts requiring proof before integration: input vs heap constructor invariants,
symbolic allocation length0..128, Select/Store on larger arrays, dynamic allocation
and negative-size/null/index exceptions, exact exception precedence, typed carrier
narrowing, reachable heap and output codecs, failed materialization diagnostics,
CFG mapping and canonical repeat receipts. Controls need input9 rejection adjacent
to permitted internal26/128, internal129/aggregate257/allocation17 rejection,
same-object alias mutation, returned128/caller alias, fresh fork state and completed
Java11 comparisons. All source methods must remain byte-identical.

Resource exposure: a 128-cell object is16x input8 in cell count, not a proven16x
runtime or memory increase. Unrolled writes, symbolic updates and encoding can
increase query size; allocation alone should use zero-constant arrays rather than
128 new symbolic inputs. Measure compile/query/replay/materialization/canonical
artifact size, cold/warm parent wall, CPU/RSS and completed outputs on all six
contexts in both modes/repeats before any cost claim. Loop3 still limits later
algorithm exploration and must retain goal-level dispositions.

Additional source-witness finding: even isAnagram("", "") must scan all26
frequency cells before returning true. Separating internal allocation alone does
not permit that completion under loop3. This candidate deliberately leaves D08
unchanged; a separately reviewed loop/goal policy would still be required for
those normal paths. Do not claim all six methods complete after an allocation fix.

Without this review, independent checker/diagnostic fixes can proceed; six full
method comparisons and DATA_TECHNICALLY_CLEAN cannot be promised under bound8.
