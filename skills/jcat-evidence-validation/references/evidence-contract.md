# Evidence bundle contract v1

The validator is a local consistency check, not an authenticity verifier, semantic oracle or approval parser. A malicious producer can lie consistently. Review original run capture and approval provenance independently. Existing legacy artifacts do not meet this contract automatically; do not retrofit guessed metadata to pass it.

## Manifest

`manifest.json` is an object with `schemaVersion: 1`, nonempty `runId` and `caseId`, `artifacts` and `stages`. Reject duplicate JSON keys, non-finite numbers and unknown schema versions.

Each artifact is keyed by role and contains `{path, sha256, runId}`. Paths are relative to the manifest directory; no absolute paths, `..`, backslashes or symlinks. Files must exist, hashes must match, and artifact runId must equal manifest runId. Files cannot be reused under different roles. This is declared provenance consistency only; isolate capture at producer time for freshness assurance.

Always include roles `source`, `config`, `toolchain`, `oracleSpec`, `log`. Toolchain is a file capturing JDK/JDT/Z3/native platform; config includes bounds/seed; source is the immutable source snapshot or its full inventory. Pin these files when comparing runs. Log contains both captured stdout and stderr, with stage attribution where possible; retain structured process receipts in additional artifacts when available.

`stages` contains exactly `process`, `solver`, `materialization`, `driver`, `oracle`, each one of `PASS`, `FAIL`, `PARTIAL`, `UNSUPPORTED`, `NOT_RUN`. Each PASS requires additional artifacts:

- process: `log` (nonempty capture, not merely exit status).
- solver: `constraints`, `model`.
- materialization: `values`.
- driver: `driver`, `trace`.
- oracle: `review`, `replay`.

Every declared artifact must pass integrity validation, even on a failed run. Non-PASS stages yield INCOMPLETE, not clean semantic success. Contradictions/missing required artifacts yield INVALID. Stage status truth cannot be proved from arbitrary text; this check verifies declared evidence consistency plus selected known internal-error markers.

`review` JSON requires nonempty `quote`, `location`, `timestamp`, and `oracleSha256` equal to the oracleSpec hash. The caller must verify the quotation actually approves that oracle, at that original log location; the script does not infer authorization from prose. Do not supply an assistant-generated statement as user approval.

`replay` JSON requires `runId`, `caseId`, `sourceSha256`, `oracleSha256`, and `verdict: PASS`, consistent with this manifest. Its real producer must replay the generated inputs against source and assertions; the validator itself does not execute or verify Java semantics.

## Comparison

At least two individually complete manifests, distinct run IDs, identical case/source/config/toolchain/oracleSpec are required. Canonical roles `cfg`, `paths`, `constraints`, `model`, `driver`, `result` must all exist and match byte-for-byte; log/trace telemetry can differ. Include concrete inputs/outcomes in canonical `result`; never move semantic differences into excluded telemetry to pass comparison. Fresh-process execution is a producer obligation, not inferred from different run IDs. Five runs or other acceptance thresholds come from the approved project criteria, not the two-run minimum CLI.

## Protected snapshots

Snapshot inventory includes every regular file (including dotfiles) under the selected root, relative path and SHA-256; symlinks are rejected. Verification also checks the resolved root and detects additions/deletions/modifications. Snapshotting a file supports protecting the baseline manifest separately. Snapshots must be captured before work and preserved outside the protected root. Passing verification against a just-recomputed snapshot proves nothing about earlier preservation. No checker can reconstruct a missing before-snapshot.

## Legacy audit

Read each status.json beside run-log.txt and emit declared status, source file hashes, result lines and line-numbered known error markers. Empty trees, missing logs and malformed status files are invalid; valid saved bundles still return LEGACY_INCOMPLETE because per-stage/oracle/freshness evidence is missing. Caught-error markers must be reviewed; absence of known markers is not absence of errors. This mode does not alter, reclassify or rerun legacy cases.
