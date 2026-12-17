# M2 — closure work session, 27/09/2026

Status: IMPLEMENTING, A03/A04/primitive A05 remain open until final evidence.
Authority: user's instruction to continue to gate readiness, and the exact
technical delegation recorded in FINAL_APPROVAL.md. No change to Java 11,
scope, product bounds, historical evidence or M3/M6/M7 permissions.

First invariant: an uninitialized primitive local declaration creates a new
binding without a value. Java 11 JLS 14.4/16 permits assignment later; no
implicit zero and no value retained from an earlier loop activation. Lowering
must retain source identity, declared type and declaration order. Compiler
diagnostics reject definite-assignment violations before execution; malformed
domain IR still fails explicitly on an uninitialized read.

Reproducer: declarations followed by branch assignment, basic-for declarations
without an initializer, narrow primitive assignments and distinct lexical
bindings. Negative controls: invalid Java reads and malformed IR/stale-loop
state. Expected values derive from unchanged Java source/JLS, checked with
original Java 11 compile/run. Technical review by assistant under delegation.
Final scope: all JUnit/boundary checks, pinned 176 CLI profile with two repeats,
additional source fixtures, source/config/toolchain identity, stage validators
and shared protected before/after interval. Selected red/green is feedback.

Second invariant: original Java arithmetic divisor evaluation produces ordered
nonzero events at the exact operation source identity; this must match the
model even when the final output is unchanged. Extended left-associative
division throws before evaluating a later divisor. Compound assignment and
32/64-bit promotion retain Java order; probes return the original primitive
value, evaluate it once and do not alter compile-time constant expressions.
Repeated events carry explicit evaluation ordinals, with no loop deduplication.

A04 lifecycle invariant: cancellation is terminal and drains any active native
operation before disposing the context. `cancel()` must not race context
destruction or return with a leaked live context; subsequent solve is UNKNOWN
CANCELLED, while explicit close is ERROR SOLVER_CLOSED. Error/normal completion
retain caller ownership and must close via finally/try-with-resources. Tests
observe an actual JNI solver-check stack frame before cancelling, not a flag
between candidates. Boolean pigeonhole constraints are a lifecycle workload,
not a new Java oracle. SAT/UNSAT/UNKNOWN/ERROR distinctions remain intact.

Primitive A05 codec invariant: declared boolean/byte/short/char/int/long tags
survive runtime, Java source and canonical JSON round trips. JSON stores signed
integral bits as decimal strings to avoid lossy number transports. Missing,
invalid boxed type, out-of-range value, unknown type/version and malformed JSON
fail explicitly; they never substitute null/zero. Reference/null execution is
still outside primitive M2 and is not claimed as M3 completion.

Producer contract: each fresh CLI output receives versioned source/config/
toolchain/oracle-policy inventories and a final seal containing actual files,
hashes and the actual stage report, including failures. Original source replay
expectations generated from the model are explicitly distinguished from an
independent golden review (`NOT_ATTACHED`); the producer cannot invent review
approval. A semantic inventory is compared separately from run ownership and
process telemetry, preserving concrete values, models, drivers and traces.

A03 boolean trace contract: independently observe nonconstant original-source
boolean atoms (comparisons/bitwise boolean expressions and variable reads) and
assignment values. Merge them with control/divisor events in actual evaluation
order and retain every loop evaluation ordinal. Logical/unary/conditional
composites are checked through their existing CFG controls and original outcome
replay; synthetic temporaries and compile-time constants are not presented as
extra original-source events. An unused boolean value with unchanged return
output is a negative control for omitted model events.
