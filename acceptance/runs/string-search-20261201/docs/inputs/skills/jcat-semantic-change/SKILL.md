---
name: jcat-semantic-change
description: Implement or repair an authorized JCAT Java semantic change using reviewed decisions, an independent oracle, focused regression tests and domain boundary checks. Use for CFG lowering, symbolic state, library dispatch or model materialization changes; not for granting approvals or merely auditing saved evidence.
---

# JCAT semantic change

## Establish the change, not a new permission

Read the repository's current `FINAL_APPROVAL.md`, `PROPOSED_ARCHITECTURE.md`, `ACCEPTANCE_CRITERIA.md`, applicable AGENTS.md and the exact target code. Identify the user's requested behavior, milestone/capability and affected decisions. A skill invocation is not approval of unrelated work, an oracle, M6–M7, merge or deployment.

If the ledger is stale or contradicts a newer message, check original conversation records and quote the exact user statement with its timestamp/location. Do not infer approval from tone, a quoted example, blank answer cells or an assistant summary; do not demand a duplicate approval when a clear one is already verifiable. Stop only the scope requiring missing authority or a human semantic decision. Keep historical records and distinguish source documents from live user instructions.

## Change workflow

### Keep the feedback loop proportional

Read required documents once for the current revision; on continuation check their
hashes/diff and read changed sections. A new or conflicting approval still needs
the original record. Reuse one change-scoped baseline/capture session with the
evidence skill; do not take duplicate snapshots for each helper invocation.
When `acceptance/harness/change_session.py` exists, use its `docs` delta and
`run` capture as documented in `acceptance/M2_WORKFLOW.md`. Reuse unchanged text
only if it was already read in this conversation; snapshots do not prove reading
or approval. Capture the actual draft implementation, tests, checker and profile
before the first red command, including new untracked files, then again for each
changed phase. Declare relevant inputs explicitly; do not reconstruct a failed
draft after fixing it. This capture complements the shared protected baseline.

Before execution, name the acceptance gap being closed, the smallest reproducer,
neighboring tests and the final regression scope. Use saved receipts to choose
timeouts and scheduling before starting. Product/query budgets remain unchanged;
an outer harness timeout is a different limit and a timeout is never a pass.

Use focused red/green and relevant neighboring tests while iterating. Run the
approved relevant full regression on the final product source, then reuse that
tested build for CLI evidence with its source/config/toolchain identity recorded.
If product code changes afterwards, invalidate affected results and rerun the
reproducer plus relevant regression. A documentation-only edit or checker repair
needs its own checks, not an automatic rerun of every Java case. Partial selections
are feedback, not completion of the full profile or repeatability gate.

For this repository's M2 commands and current gate backlog, use
`acceptance/M2_WORKFLOW.md` when present. Keep final acceptance checks intact; do
not turn a fast development tier into a reduced acceptance scope.

1. **State the invariant.** Record a compact change note: requested scope, D/RC/A links when applicable, expected Java behavior, affected layers, exclusions, and exact oracle source/revision. Consult [references/semantic-checklist.md](references/semantic-checklist.md) only for the relevant feature families. Do not copy legacy output into expected results just because it exists.
2. **Preserve the starting state.** Inspect the dirty worktree; separate user edits from this change. Capture code/config/toolchain hashes and protected corpus/manifest fingerprints before running anything. Use fresh run directories, never overwrite baseline or surviving shared driver/trace files.
3. **Make the bug observable.** Add a minimal regression with a reviewed oracle on the original Java semantics. Demonstrate the old implementation fails for the relevant reason; a compiler/setup failure is not a semantic counterexample. Include at least one negative control that would catch a plausible wrong implementation. If no approved oracle exists, prepare a candidate and report the gate pending rather than declaring correctness.
4. **Implement the narrow semantic fix.** Preserve evaluation order, type/promotion/exception rules and state identity. Keep JDT ownership in frontend and Z3 ownership in the solver adapter. Domain IR uses IDs and solver-neutral values, not copied AST handles, class-name memory keys or raw native expressions. Do not introduce broad textual `size/get` dispatch or parse solver-generated Java source back into values.
5. **Verify both behavior and boundaries.** Run the focused oracle/replay tests, neighboring regression cases, domain dependency checks, then the approved relevant corpus/profile. Driver compile/run is required where code generation changes. Keep process, solver, materialization, driver and oracle verdicts separate. Test count, build success, marker absence and a lexical boundary scan are not semantic certification.
6. **Repair from evidence.** Preserve failed logs and hashes in a separate run directory; distinguish test-harness/environment defects from product defects. Repair only authorized code or the demonstrably faulty test harness. Never change oracle expectations, bounds or unsupported exclusions to manufacture green results without a reviewed semantic decision. Rerun the reproducer and the relevant component suite after each repair; run final regression as described above. Stop for missing authority/oracle/environment; report partial work precisely.
7. **Hand off.** Update the change note and affected implementation documents with actual commands, outcomes, changed files, before/after evidence links, regressions and unresolved limits. Claim only the capability exercised. Do not mark a milestone approved or proceed beyond its gate automatically.

For evidence collection/checking, use `$jcat-evidence-validation` when available and read its instructions before applying it. That helper checks integrity, not Java truth. If unavailable, preserve per-run commands/stdout/stderr/exit codes, checksums, source/config/oracle identity and before/after baseline verification manually; report that no automated evidence checker ran.

## Lightweight lexical boundary check

Run against the **explicit new domain source roots**, not the entire legacy engine or frontend/solver adapters:

```sh
python3 -B "$SKILL_DIR/scripts/check_boundaries.py" /absolute/path/to/domain/src
```

The standard-library checker detects direct `org.eclipse.jdt` and `com.microsoft.z3` references, including fully-qualified names. It masks comments/string literals, preserves line numbers, hashes inputs and rejects missing/empty/symlink roots. Empty/comment-only Java files, Unicode escapes and unterminated lexical constructs return an inconclusive diagnostic rather than a clean pass. Resolve a system symlink path to its physical path before use.

Exit 0 means **no direct forbidden references found**, not type correctness or transitive dependency isolation; exit 1 means violations/invalid input; exit 2 means inconclusive lexical inspection. Back this up with actual compilation and build/dependency architecture tests in the project. Reflection through strings, imports of intermediary wrappers, generated code and build descriptors are outside this scanner's proof boundary.

## Skill regression tests

`python3 -B scripts/test_semantic_change.py --output /absolute/new/evidence-directory` runs black-box scanner tests and a standalone Java oracle example with an intentional wrong candidate and repaired candidate. Requires Python 3.9+, `java` and `javac` supporting `--release 11`. It only executes bundled, transparent synthetic fixtures, not repository or manifest-supplied code. Output directories are exclusive-create and contain raw receipts/source hashes.

The synthetic negative candidate is a test control, not an observed JCAT defect or genuine skill bug. Missing JDK is reported as missing verification, not a green test. This suite tests helper behavior and an example red/green workflow; it does not prove a model will always follow the prose correctly or that JCAT implements the tested semantics.
