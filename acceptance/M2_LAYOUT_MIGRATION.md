# M2 — repository layout migration

Date: 2026-09-08
Scope: repository organization and generated-data cleanup; no new semantic
capability is claimed by this change.

## Result

- `main` was fast-forwarded from `f2f4491e` to origin commit `6b2fe953`
  (`Organize legacy tool and project workspace`).
- The legacy engine, services, datasets, and installation guide now live under
  `original-tool/`. The active implementation remains `finaltool/`.
- Active harnesses, corpus runners, documentation, and Z3 paths use
  `original-tool/`; historical run receipts were not rewritten.
- Tracked `finaltool/target/` output and tracked `.DS_Store` metadata were
  removed. `finaltool/target/` is ignored and remains reproducible by Maven.
- Evidence artifacts under `acceptance/runs/` were retained.

## Migration integrity

Before moving the legacy directories, snapshots were captured under
`acceptance/runs/m2-layout-migration/`. Because the evidence snapshot schema
records an absolute root, direct `verify` correctly rejects a relocated root.
Comparing the relative file/hash maps showed:

- `core-engine`: 344 before, 344 after, no added/removed/changed file;
- `processing-service`: 103 before, 103 after, no added/removed/changed file;
- `experienceData`: 166 before, 166 after, no added/removed/changed file.

The subsequent removal of tracked `.DS_Store` files is explicit generated
metadata cleanup, not an unexplained integrity drift. The legacy source used by
M2 is independently snapshotted and re-verified by the fresh M2 harness.

## Harness correction

`acceptance/harness/run_m2.py` now captures protected-tree snapshots inside
each new run before build/replay and verifies those same snapshots in
`finally`. This avoids false failures caused by historical snapshots whose
absolute roots predate the repository relocation, while preserving immutable
historical receipts.

This migration does not close M2 or authorize M3/M6–M7.
