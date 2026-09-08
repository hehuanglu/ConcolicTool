# M2 — recursive nested-expression CFG change

Date: 2026-09-06 02:53 +07:00  
Scope: M2 primitive integral/boolean slice only. This report does not close M2,
grant M6–M7 authority, or certify the full Java semantics profile.

## Invariant

When `?:`, `&&`, or `||` occurs below a supported primitive expression, only the
selected control path is evaluated, child expressions are evaluated once in
left-to-right order, side effects and target arithmetic exceptions remain
observable, and the parent expression is evaluated after its captured children.
Calls, fields, arrays, references, and unsupported expression forms remain
outside this slice.

## Implementation

- `ControlFlowGraph.Builder` now detects control recursively instead of only at
  an expression root or direct assignment RHS.
- Nested child values are captured in synthetic domain-local bindings with
  derived `SourceRef` roles; they are not source variables or JDT/Z3 handles.
- Ternary conditions are lowered through the same recursive path, including
  nested short-circuit controls.
- Synthetic captures in a `return` are `EVAL` nodes, so they flow to the parent
  expression rather than directly to `EXIT`.
- `CfgTest` adds arithmetic/cast nesting and ternary + short-circuit fixtures,
  including a zero-divisor negative path that must not be evaluated when the
  left side short-circuits.
- `JavaBranchReplay` compares the ordered actual events after filtering to the
  expected NodeId contract; unrelated instrumentation probes outside that
  contract do not become semantic failures, while missing or reordered expected
  events still fail.
- `BranchInstrumentation` avoids duplicate probes for left-associated logical
  wrappers nested in a ternary and registers MCDC atomic conditions for nested
  ternary conditions.

## Verification receipts

Commands run:

```text
mvn -q -Dtest='jcat.domain.CfgTest#nestedControlUnderArithmeticAndCastIsLoweredRecursively+jcat.domain.CfgTest#nestedShortCircuitIsLoweredOnlyOnSelectedTernaryPath' test
mvn -q -Dtest='jcat.domain.BranchReplayTest#targetExceptionKeepsOnlyEventsActuallyReached' test
python3 -B /Users/hahoangloc/.codex/skills/jcat-semantic-change/scripts/check_boundaries.py /Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain
```

Results: full `CfgTest` passed (26/26, one-JVM run); full `BranchReplayTest`
passed (5/5); `BranchTraceTest` passed (2/2); focused nested CFG tests and
neighboring target-exception replay passed; boundary checker exited 0 with
`NO_DIRECT_REFERENCES_FOUND`.

After integrating origin/main commit `6b2fe953`, a fresh run was written to
`acceptance/runs/m2-nested-head-20260908/`:

- full Maven suite: 86 tests, 0 failures, 0 errors, 0 skipped;
- M2 harness: 118 checks total, including 104 CLI runs, all exit 0;
- domain compile and direct-boundary scan: exit 0;
- corpus, spike, manifest, and legacy source preservation: all exit 0;
- reference/null and String-switch controls: expected `UNSUPPORTED`, driver and
  oracle not run;
- inaccessible/unsupported stage controls: expected process failure, exit 1.

Control receipts are stored in
`acceptance/runs/m2-nested-head-20260908-cfg-controls/` and
`acceptance/runs/m2-nested-head-20260908-stage-controls/`. The boundary checker
still reports semantic correctness `NOT_CERTIFIED` and transitive dependencies
`NOT_CHECKED`.

## Limits and remaining gate

The fresh neighboring suite and current CLI evidence matrix are complete for
this slice. Existing M2 gaps remain: recursive expression coverage outside these
fixtures, A03–A05 full result/evidence-contract closure, and all deferred
heap/String/array/List/call capabilities. Enhanced-for remains intentionally
deferred. M2 therefore remains `INCOMPLETE`.
