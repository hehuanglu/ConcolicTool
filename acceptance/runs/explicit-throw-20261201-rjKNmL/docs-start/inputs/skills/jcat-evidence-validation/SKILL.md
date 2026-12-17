---
name: jcat-evidence-validation
description: Validate JCAT corpus, spike and regression evidence for integrity, stage claims and reproducibility. Use when checking run artifacts, preserving a baseline, or preparing milestone evidence; not for implementing Java semantics or granting approvals.
---

# JCAT evidence validation

## Scope

Validate evidence, not the answer someone hopes to obtain. A process returning zero or printing `CORPUS_RESULT` is not semantic success. Report missing artifacts as missing; do not reconstruct solver/CFG/oracle evidence from narrative or make failing evidence green by changing expectations.

This skill does not grant permission to run the engine, modify its code, change an oracle, approve a milestone, merge, or continue into M6–M7. For execution, check the user's actual authorization and the repository's approval ledger. Approval must have its original quotation and log location; a skill cannot supply it. Read the current repository's `FINAL_APPROVAL.md` and `ACCEPTANCE_CRITERIA.md` when those files exist; do not assume a remembered decision is still current.

## Choose the evidence path

- **Existing legacy corpus/spike:** use `legacy-audit` below. It reads saved logs/status only and never upgrades them to semantic pass. Do not run `corpus/tools/run-spike.sh` merely to review: it overwrites output paths and uses shared driver/trace locations.
- **New evidence bundle:** read [references/evidence-contract.md](references/evidence-contract.md), then use `validate`. Ask for missing oracle approval/evidence; do not fabricate it.
- **Repeated-run comparison:** validate each bundle first, then `compare`. Match source/config/toolchain/oracle hashes; preserve all semantic content. Different inputs/models are not removable telemetry.

## Preserve, inspect, conclude

For a workflow retrospective, inventory saved receipts/reports first and select
raw logs by failures, duration and the claims being reviewed. State what was
read versus merely inventoried. No engine rerun is needed just to measure saved
evidence. Do not interpret intentional red tests/corruption controls as product
failures or sum copied/overlapping receipts as elapsed working time.

Share the semantic change's before-snapshots and per-run capture metadata when
they cover the same protected roots and interval; verify after execution. Keep
one authoritative change report and link it from other documents. Reuse saved
checker results only when checker, artifacts and applicable contract identities
are unchanged. Otherwise rerun the affected checker and its relevant controls;
do not rerun Java just because a read-only checker changed.

Read required documents once for their current revision, then check hashes/diffs
on continuation. If a claim, authority or oracle conflicts, inspect the original
source; a summary or handoff cannot override it. When the repository provides
`acceptance/harness/change_session.py`, use the commands in
`acceptance/M2_WORKFLOW.md` for document deltas and pre-run draft captures. Include
new checker/test/profile files before the first red; capture changed phases
separately. Its inventory covers declared inputs and its capture tools, not all
transitive dependencies. An unchanged hash allows reuse only of text already read
in this conversation; capture status/child exit code is not semantic certification
or a replacement for protected snapshots. Missing historical drafts stay missing.
For JCAT M2 timing inventories,
use `acceptance/harness/audit_m2_workflow.py` when present; it reports workflow
observations only and is not a replacement for the validators below.

1. Resolve the repository and exact case/run scope. For authorized reruns, capture baseline and manifest fingerprints **before** execution, keep the snapshots outside protected directories, then verify them afterwards. Do not run source/build scripts from untrusted evidence.
2. Require a fresh output directory per run. Never copy a surviving shared driver or trace after an early failure and call it fresh evidence. Collect producer/run IDs and hashes at emission time, not retrospectively to disguise provenance gaps.
3. Separate process, solver, materialization, driver and oracle verdicts. Inspect both stdout/stderr. A caught internal error, fabricated null, timeout/unknown or unsupported feature blocks a clean semantic claim. Target exceptions may be legitimate only with explicit oracle/replay evidence.
4. Run the relevant checker below. Its JSON includes stable diagnostic codes; preserve the command, exit code, output and tool/package hash in the validation report. Empty/missing input must not yield a pass.
5. Report evidence integrity, stage outcome, baseline status and semantic limitations separately. Hashes prove byte consistency, not who produced the data or whether the oracle is correct. `CONSISTENT_NOT_CERTIFIED` is not Java correctness certification or milestone approval.

## Commands (Python 3.9+, standard library)

Resolve `SKILL_DIR` to this installed skill's absolute directory; replace paths with the authorized local paths. The checker never launches Java, Maven, network calls or a shell from manifest content.

```sh
python3 -B "$SKILL_DIR/scripts/evidence.py" legacy-audit /path/to/JCAT/spike-results
python3 -B "$SKILL_DIR/scripts/evidence.py" snapshot /path/to/JCAT/corpus --output /path/to/new-baseline.json
python3 -B "$SKILL_DIR/scripts/evidence.py" verify /path/to/JCAT/corpus /path/to/new-baseline.json
python3 -B "$SKILL_DIR/scripts/evidence.py" validate /path/to/run/manifest.json
python3 -B "$SKILL_DIR/scripts/evidence.py" compare /path/to/run1/manifest.json /path/to/run2/manifest.json
```

Snapshot output must not already exist or be inside the protected directory. Other commands are read-only and emit JSON to stdout. `validate` and `compare` check the manifest contract, not engine capabilities. Exit 0 = this check passed within its stated scope; exit 1 = invalid/error/contradiction/difference; exit 2 = incomplete evidence, non-pass stages, or legacy evidence that cannot certify semantics. Never collapse these outcomes into a single green status.

## Repair loop

If the checker/skill is wrong, capture the failure, add a reproducing test, repair only the checker/skill in scope, and rerun both the failing case and the full test suite. Never edit protected logs, hashes or oracle expectations to remove a real defect. Preserve failed and repaired validation records in separate directories. If evidence is missing or the engine is wrong, report that finding and the next authorized action; do not silently repair the engine. Stop for missing authority or human oracle decisions, not by guessing them.

For skill regression tests, run `python3 -B scripts/test_evidence.py --output /path/to/new-test-evidence`. The tests create isolated synthetic bundles, exercise the real CLI and preserve commands/stdout/stderr/exit codes. A synthetic pass tests the validator, not JCAT. Use `legacy-audit` on real saved evidence as a separate read-only application test.
