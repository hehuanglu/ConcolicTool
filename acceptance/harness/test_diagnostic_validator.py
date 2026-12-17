#!/usr/bin/env python3
"""DGN-1 negative controls; every case uses a fresh synthetic run."""
import json
import hashlib
import pathlib
import subprocess
import sys
import tempfile
import unittest

VALIDATOR = pathlib.Path(__file__).with_name("validate_diagnostic.py")
from validate_diagnostic import canonical_status
STAGES = ["SYSTEM", "INPUT", "FRONTEND", "LOWERING", "CFG", "EXPLORATION",
          "SOLVER", "SYMBOLIC_HEAP", "MATERIALIZATION", "DRIVER", "TRACE",
          "COVERAGE", "ORACLE", "EVIDENCE"]


class DiagnosticValidatorTest(unittest.TestCase):
    def check(self, mutate=None, expected="VALID", forbidden=None, corrupt_canonical=False):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            (root / "raw.txt").write_text("loopBound=3\nnode=loop-1\n")
            (root / "query-0").mkdir()
            (root / "query-0/model.txt").write_text("SAT model\n")
            (root / "query-0/constraints.smt2").write_text("true\n")
            (root / "query-0/status.txt").write_text("SAT\n")
            event = {"schemaVersion": 1, "eventId": "run/event-000", "runId": "run",
                     "stage": "EXPLORATION", "code": "EXP-002", "verdict": "PARTIAL",
                     "classification": "ALGORITHM_LIMITATION_SUSPECTED",
                     "severity": "WARNING", "confidence": "CONFIRMED",
                     "message": "loop bound", "causeEventIds": [],
                     "evidence": {"artifactPaths": ["raw.txt"]},
                     "detectorVersion": "failure-taxonomy-v1"}
            status = {"schemaVersion": 1, "diagnosticSchemaVersion": 1,
                      "runId": "run", "diagnosticStatus": "PARTIAL",
                      "primaryFailure": "run/event-000", "failureCounts": {"EXP-002": 1},
                      "queries": [{"id": "query-0", "status": "SAT"}],
                      "notRunCauses": [],
                      "diagnosticStages": {stage: "PARTIAL" if stage in ("EXPLORATION", "ORACLE") else "PASS"
                                           for stage in STAGES}}
            if mutate:
                mutate(root, event, status)
            (root / "failure-events.jsonl").write_text(json.dumps(event) + "\n")
            (root / "run-status.json").write_text(json.dumps(status) + "\n")
            (root / "run-status-canonical.json").write_text(json.dumps(canonical_status(status, [event])) + "\n")
            if corrupt_canonical:
                (root / "run-status-canonical.json").write_text('{"fabricated":"PASS"}\n')
            result = subprocess.run([sys.executable, "-B", str(VALIDATOR), str(root)],
                                    capture_output=True, text=True)
            self.assertIn(expected, result.stdout + result.stderr)
            if forbidden:
                self.assertNotIn(forbidden, result.stdout + result.stderr)
            if expected == "VALID":
                self.assertEqual(0, result.returncode)
            else:
                self.assertNotEqual(0, result.returncode)

    def test_valid_bound(self):
        self.check()

    def test_path_limit_receipt_and_missing_budget_control(self):
        def case(receipt):
            def mutate(root,event,status):
                event.update(code="EXP-001")
                status["failureCounts"]={"EXP-001":1}
                (root/"raw.txt").write_text(receipt)
            return mutate
        self.check(case("pathLimit=1\nattempted=1\n"))
        self.check(case("attempted=1\n"),"missing bound/unknown receipt","VALID")

    def test_missing_evidence(self):
        self.check(lambda root, event, status: event["evidence"].update(artifactPaths=["absent.txt"]), "DIA-001")

    def test_invalid_path(self):
        self.check(lambda root, event, status: event["evidence"].update(artifactPaths=["../escape"]), "DIA-001")

    def test_stage_mismatch(self):
        self.check(lambda root, event, status: event.update(stage="SOLVER"), "DIA-001")

    def test_causal_cycle(self):
        self.check(lambda root, event, status: event.update(causeEventIds=["run/event-000"]), "DIA-001")

    def test_unproved_algorithm_confirmation_is_rejected(self):
        def mutate(root, event, status):
            event.update(code="EXP-005", confidence="CONFIRMED",
                         classification="ALGORITHM_LIMITATION_CONFIRMED")
            status["failureCounts"] = {"EXP-005": 1}
        self.check(mutate, "EXP-005 unproved CONFIRMED", "VALID")

    def test_sat_alone_is_not_prefix_mismatch(self):
        def mutate(root, event, status):
            event.update(code="SOL-005", stage="SOLVER", verdict="FAIL",
                         classification="PRODUCT_DEFECT", severity="ERROR")
            status["failureCounts"] = {"SOL-005": 1}
            status["diagnosticStatus"] = "FAIL"
            status["diagnosticStages"]["SOLVER"] = "FAIL"
            status["diagnosticStages"]["EXPLORATION"] = "PASS"
        self.check(mutate, "SOL-005 missing concrete prefix receipt", "VALID")

    def test_sat_from_another_query_is_not_prefix_evidence(self):
        def mutate(root, event, status):
            (root / "query-1").mkdir()
            (root / "query-1/status.txt").write_text("UNSAT\n")
            (root / "prefix-replay.json").write_text(json.dumps({
                "queryId": "query-1", "expected": ["branch=true"],
                "actual": ["branch=false"], "concreteInput": {"x": "INT32:0"}}))
            event.update(code="SOL-005", stage="SOLVER", verdict="FAIL",
                         queryId="query-1", classification="PRODUCT_DEFECT", severity="ERROR")
            event["evidence"]["artifactPaths"] = ["query-0/status.txt", "prefix-replay.json"]
            status["failureCounts"] = {"SOL-005": 1}
            status["diagnosticStatus"] = "FAIL"
            status["diagnosticStages"]["SOLVER"] = "FAIL"
            status["diagnosticStages"]["EXPLORATION"] = "PASS"
        self.check(mutate, "SOL-005 missing SAT receipt", "VALID")

    def test_summary_contradiction(self):
        self.check(lambda root, event, status: status.update(failureCounts={}), "DIA-001")

    def test_canonical_contradiction(self):
        self.check(expected="canonical diagnostic status contradiction", corrupt_canonical=True)

    def test_solver_pass_without_model(self):
        self.check(lambda root, event, status: (root / "query-0/model.txt").unlink(), "SOLVER PASS without model")

    def test_coverage_pass_with_missing_goal(self):
        self.check(lambda root, event, status: (root / "cfg-goals.txt").write_text("goal\tNOT_WITNESSED\n"),
                   "COVERAGE PASS with missing goal")

    def test_independent_oracle_partial_cannot_be_diagnostic_pass(self):
        def mutate(root, event, status):
            status["diagnosticStages"]["ORACLE"] = "PASS"
            status["stages"] = {"oracle": "PARTIAL"}
        self.check(mutate,
                   "ORACLE PASS contradicts")

    def test_fake_clean_pass(self):
        def mutate(root, event, status):
            status.update(diagnosticStatus="PASS", primaryFailure=None, failureCounts={})
            event.clear()
        self.check(mutate, "DIA-001")

    def test_empty_ledger_cannot_clean_pass_without_artifacts(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            (root / "failure-events.jsonl").write_text("")
            status = {"schemaVersion": 1, "diagnosticSchemaVersion": 1, "runId": "run",
                      "diagnosticStatus": "PASS", "primaryFailure": None, "failureCounts": {},
                      "notRunCauses": [], "diagnosticStages": {stage: "PASS" for stage in STAGES}}
            (root / "run-status.json").write_text(json.dumps(status))
            (root / "run-status-canonical.json").write_text(json.dumps(canonical_status(status, [])))
            result = subprocess.run([sys.executable, "-B", str(VALIDATOR), str(root)],
                                    capture_output=True, text=True)
            self.assertNotEqual(0, result.returncode)
            self.assertIn("clean PASS missing", result.stdout)
            self.assertNotIn("VALID", result.stdout)

    def test_empty_ledger_accepts_complete_synthetic_contract(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            status = {"schemaVersion": 1, "diagnosticSchemaVersion": 1, "runId": "run",
                      "diagnosticStatus": "PASS", "primaryFailure": None, "failureCounts": {},
                      "notRunCauses": [], "diagnosticStages": {stage: "PASS" for stage in STAGES},
                      "stages": {"oracle": "PASS"}, "queries": [{"id": "query-0", "status": "SAT"}]}
            (root / "failure-events.jsonl").write_text("")
            (root / "run-status.json").write_text(json.dumps(status))
            (root / "run-status-canonical.json").write_text(json.dumps(canonical_status(status, [])))
            for name in ("producer-config.json", "producer-toolchain.json", "producer-source.json",
                         "structured-ir.txt", "result.txt", "cfg-goals.txt"):
                (root / name).write_text("goal\tWITNESSED\n")
            (root / "producer-oracle.json").write_text(json.dumps({"independentGoldenReview": "APPROVED"}))
            (root / "oracle-review.json").write_text(json.dumps({"verdict": "PASS"}))
            (root / "query-0").mkdir()
            for name in ("model.txt", "constraints.smt2", "status.txt"):
                (root / "query-0" / name).write_text("SAT\n")
            (root / "input-0/branch-replay").mkdir(parents=True)
            for name in ("values.txt", "compile-receipt.txt", "branch-replay/branch-trace.txt"):
                (root / "input-0" / name).write_text("raw\n")
            artifacts = {str(path.relative_to(root)): {"path": str(path.relative_to(root)), "runId": "run",
                         "sha256": hashlib.sha256(path.read_bytes()).hexdigest()} for path in root.rglob("*") if path.is_file()}
            (root / "producer-bundle.json").write_text(json.dumps(
                {"runId": "run", "stageReport": status, "artifacts": artifacts}))
            result = subprocess.run([sys.executable, "-B", str(VALIDATOR), str(root)],
                                    capture_output=True, text=True)
            self.assertEqual(0, result.returncode, result.stdout + result.stderr)
            self.assertIn('"verdict": "VALID"', result.stdout)

    def test_artifact_hash_mismatch_is_not_write_failure(self):
        def mutate(root, event, status):
            digest = hashlib.sha256((root / "raw.txt").read_bytes()).hexdigest()
            bundle = {"runId": "run", "stageReport": status,
                      "artifacts": {"raw.txt": {"path": "raw.txt", "runId": "run", "sha256": digest}}}
            (root / "producer-bundle.json").write_text(json.dumps(bundle))
            (root / "raw.txt").write_text("loopBound=3\ntampered\n")
        self.check(mutate, "EVD-003", "EVD-002")

    def test_duplicate_event_key_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            (root / "failure-events.jsonl").write_text('{"code":"EXP-002","code":"SOL-002"}\n')
            (root / "run-status.json").write_text('{"schemaVersion":1,"diagnosticSchemaVersion":1}')
            result = subprocess.run([sys.executable, "-B", str(VALIDATOR), str(root)],
                                    capture_output=True, text=True)
            self.assertEqual(1, result.returncode)
            self.assertIn("duplicate key", result.stdout)


if __name__ == "__main__":
    unittest.main()
