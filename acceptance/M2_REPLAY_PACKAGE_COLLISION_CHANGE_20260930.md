# M2 replay package/class-name collision repair — 2026-09-30

## Scope and invariant

User reported that the local frontend failed for `addDigits.addDigits#addDigits(I)I`.
The relevant primitive replay invariant is: generated `JcatReplay` source must
compile and invoke the selected original Java method exactly once. This is a
driver-materialization repair in M2 scope; it does not change Java method
semantics, solver behavior, bounds, frontend service capability, M6/M7 status,
or any oracle expectation.

The supplied method is an instance method in package `addDigits` whose class is
also named `addDigits`. The failed live artifact generated a replay class in
that package and declared `addDigits.addDigits jcatInstance`. In that lexical
context Java resolves the leading `addDigits` as the class, then searches for a
nested `addDigits` class. `javac` correctly rejects it.

## Change

`JavaReplay` retains the fully-qualified owner spelling for ordinary packages.
Only when the final package segment equals the target top-level owner simple
name does it use the owner relative to the replay package. Thus the affected
driver declares `addDigits jcatInstance = new addDigits();`; ordinary instance
replays remain `new demo.Sample()`.

`JavaReplayPackageCollisionTest` uses an independently compiled original
source file in `package addDigits` with `class addDigits`, runs the original
Java replay, and asserts its pass marker plus the generated simple owner
spelling. `InstanceVoidReplayTest` is the negative control for normal package
qualification; `ReplayTimingTest` covers retained invocation/timing behavior.

## Evidence

All outputs are new and isolated under
`acceptance/runs/replay-package-collision-20260930/`. Protected `corpus/`,
`spike-results/`, and `CORPUS_MANIFEST.md` were snapshotted before execution.

- `red/` is an environment-only failed attempt: Maven used an empty default
  offline cache and never compiled the regression.
- `red-reproducer/` captured the initial regression draft with the frontend's
  pinned dependency cache; its test source itself had an inaccessible
  `TestInput` constructor and did not reach the product defect. The user
  frontend artifact remains the preserved direct reproducer of the old driver
  compile failure.
- `green-focused-repaired-test/` passed the collision regression.
- `green-neighbors-final/` compiled the current product source and passed five
  tests: collision replay, normal instance/void replay, and three timing/
  replay negative controls. It is a focused component regression, not a full
  M2/M3 profile or milestone certification.

The domain boundary scanner reported no direct JDT/Z3 reference in
`finaltool/src/main/java/jcat/domain`; that scan does not certify semantics or
transitive dependencies.

An attempted full `finaltool` test run timed out at its 300-second outer
harness limit while `CfgTest` was running. Earlier in that same run, native
solver-dependent tests reported `NullPointerException` before reaching their
assertions because the current test invocation did not configure a native Z3
directory. Those are not attributed to this replay change; the five-test driver
component regression above is the completed validation for this repair.

## Limits

The frontend invokes `run_report.py`, which recompiles `finaltool` for every
submitted run; therefore the next browser submission will consume this source
repair without restarting the HTTP process. No live service E2E claim is made
here, and M6/M7 remain outside the approved scope.
