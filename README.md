# ConcolicTool

ConcolicTool is the workspace for the Java concolic-semantics redesign. The repository keeps the imported legacy implementation separate from the new implementation, validation corpus, and review evidence.

## Layout

- `original-tool/`: imported legacy LICO tool, including `core-engine`, `processing-service`, `experienceData`, and its original installation guide.
- `finaltool/`: current redesign implementation and its focused regression tests.
- `corpus/`: frozen input corpus and corpus runners.
- `acceptance/`: acceptance harnesses, fixtures, reports, and run artifacts.
- `spike-results/`: experimental rerun evidence kept separate from the frozen corpus.
- `references/`: versioned reference snapshots and validation metadata.
- `skill-validation/`: validation runs for the local JCAT skills.
- `skills/`: project-local validation and semantic-change skills.
- `tools/`: small repository maintenance and cache-validation utilities.
- `*.md` at the repository root: governance, scope, architecture, and milestone records.

## Current Checks

Build and test the redesign with:

```sh
mvn -f finaltool/pom.xml test \
  -Djcat.corpus="$PWD/corpus" \
  -Djcat.native="$PWD/original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin"
```

For the validation scope and known limitations, start with [`VALIDATION_INDEX.md`](VALIDATION_INDEX.md), [`FINAL_APPROVAL.md`](FINAL_APPROVAL.md), and [`TOOLCHAIN.md`](TOOLCHAIN.md).

The original LICO workflow and service installation instructions are preserved in [`original-tool/README.md`](original-tool/README.md).
