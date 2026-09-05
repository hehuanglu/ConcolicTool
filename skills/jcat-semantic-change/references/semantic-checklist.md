# Feature-specific invariants

Use the relevant checks below, not every feature for every patch. Resolve behavior against the project's reviewed Java profile/oracle; when uncertain about language/library rules, consult the primary Java specification/API documentation. This checklist is not a replacement specification.

## CFG/lowering

Preserve left-to-right evaluation and short-circuit side effects; evaluate receivers/arguments/loop iterable the correct number of times. Test ternary in return/assignment/declaration, false-edge negation, break/continue targets and update order. Keep SourceRef origin plus lowering role for synthetic nodes; domain never owns JDT ASTNode/IBinding. Empty constraint accumulation has identity true. Bounded exploration must report partial, not infer impossible paths outside the bound.

## Numeric/String

Test relevant zero/min/max/negative values, overflow, promotion/narrowing, signed/unsigned shifts and division exceptions. Do not equate Java wrapping addition with exact/checked arithmetic or mathematical integers. For String, use UTF-16 code-unit behavior, boundaries and escaping; preserve null/exception outcomes where the profile includes them. Keep domain restrictions explicit in config, never silently shrink them to pass a test.

## State/heap/collections

Key locals by binding/scope, fields by object identity plus field identity, collections by receiver identity. Test two objects/Lists of the same type with different values, alias to the same object, shadowing, mutation and branch-fork isolation. For `size/get`, verify resolved owner hierarchy/signature, not just method name. Add a non-List class with a same-named method as a negative control. Empty, null and unresolved are distinct states.

## Solver/model/driver boundaries

Domain carries solver-neutral terms; solver adapter owns native context lifetime. Distinguish SAT/UNSAT/UNKNOWN/error. Test typed model-to-runtime and model-to-Java-fixture conversions; do not parse source strings such as `new int{0}` as List values. Compile emitted driver, replay values, compare expected outcomes and preserve canonical array contents rather than `[I@...]`. Caught conversion errors are stage failures, not substituted null tests.

## Calls/instrumentation/relocation

Use approved library/inline/mock policy with signature, owner, receiver and call-site occurrence identity. Do not execute arbitrary calls while inferring semantics. Keep source immutable and mock plans separate. Test cross-package imports, qualified references, generated fixtures and NodeId trace mapping. No regex rewrite may silently change runtime semantics. Constructor mocking, reflective calls or new project shapes require their own approved scope when not in the current profile.

## Evidence note

Record authorization source, invariant/oracle revision, source/config/tool hashes, reproducer and failure reason, exact changed files, commands/raw outputs for before/fix/regression, boundary checks, baseline verification and remaining unknowns. Keep the oracle stable across red/green runs. An expected target exception is different from a compiler error, engine crash or test harness failure. Never label synthetic test approval/replay files as real user or JCAT evidence.
