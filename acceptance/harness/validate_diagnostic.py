#!/usr/bin/env python3
"""Independent DGN-1 ledger/summary consistency validator."""
import collections
import hashlib
import json
import pathlib
import sys

STAGES = ("SYSTEM", "INPUT", "FRONTEND", "LOWERING", "CFG", "EXPLORATION",
          "SOLVER", "SYMBOLIC_HEAP", "MATERIALIZATION", "DRIVER", "TRACE",
          "COVERAGE", "ORACLE", "EVIDENCE")
VERDICTS = {"PASS", "FAIL", "PARTIAL", "UNSUPPORTED", "NOT_RUN"}
CLASSIFICATIONS = {"SYSTEM_FAILURE", "PRODUCT_DEFECT", "ALGORITHM_LIMITATION_SUSPECTED",
                   "ALGORITHM_LIMITATION_CONFIRMED", "USER_INPUT", "UNSUPPORTED",
                   "DIAGNOSTIC_INSUFFICIENT_EVIDENCE"}
PREFIX_STAGE = dict(SYS="SYSTEM", INP="INPUT", FRT="FRONTEND", LOW="LOWERING",
                    CFG="CFG", EXP="EXPLORATION", SYM="SYMBOLIC_HEAP",
                    SOL="SOLVER", MEM="SYMBOLIC_HEAP", MAT="MATERIALIZATION",
                    DRV="DRIVER", TRC="TRACE", COV="COVERAGE",
                    EVD="EVIDENCE", DIA="EVIDENCE")
P1 = set("""SYS-001 SYS-002 SYS-003 SYS-004 FRT-001 FRT-002 LOW-001 LOW-003
CFG-001 CFG-004 EXP-001 EXP-002 EXP-003 EXP-005 SYM-001 SYM-002 SYM-003
SYM-004 SOL-001 SOL-002 SOL-003 SOL-004 SOL-005 MEM-001 MEM-002 MEM-003
MEM-004 MAT-001 MAT-003 DRV-001 DRV-002 DRV-003 TRC-001 TRC-002 TRC-004
COV-001 COV-002 EVD-001 EVD-002 EVD-003 EVD-005 DIA-001 DIA-002 DIA-003""".split())
REQUIRED_CLEAN = ("producer-config.json", "producer-toolchain.json",
                  "producer-source.json", "producer-oracle.json", "oracle-review.json",
                  "producer-bundle.json", "cfg-goals.txt",
                  "structured-ir.txt", "result.txt", "run-status.json")


def strict_object(pairs):
    obj = {}
    for key, value in pairs:
        if key in obj:
            raise ValueError("duplicate key: " + key)
        obj[key] = value
    return obj


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=strict_object,
                      parse_constant=lambda x: (_ for _ in ()).throw(ValueError(x)))


def artifact(root, relative):
    if not isinstance(relative, str) or not relative or "\\" in relative:
        return False
    path = pathlib.PurePosixPath(relative)
    if path.is_absolute() or any(part in (".", "..") for part in path.parts):
        return False
    cursor = root
    for part in path.parts:
        cursor = cursor / part
        if cursor.is_symlink():
            return False
    return cursor.is_file()


def canonical_status(status, events):
    value = {key: item for key, item in status.items() if key not in
             {"runId", "primaryFailure", "notRunCauses", "diagnostics"}}
    ordinals = {event.get("eventId"): number for number, event in enumerate(events)
                if isinstance(event, dict)}
    normalized = []
    for event in events:
        if not isinstance(event, dict):
            continue
        item = {key: event[key] for key in ("stage", "code", "verdict", "classification",
                                            "confidence", "severity", "inputId", "queryId") if key in event}
        item["causeOrdinals"] = [ordinals.get(cause) for cause in event.get("causeEventIds", [])
                                 ] if isinstance(event.get("causeEventIds"), list) else []
        evidence = event.get("evidence")
        item["evidence"] = {key: entry for key, entry in evidence.items() if key != "requestedOutput"} \
            if isinstance(evidence, dict) else evidence
        normalized.append(item)
    value["canonicalSchemaVersion"] = 1
    value["failureEvents"] = normalized
    return value


def validate(root):
    errors = []
    try:
        status = read_json(root / "run-status.json")
        events = [json.loads(line, object_pairs_hook=strict_object,
                             parse_constant=lambda x: (_ for _ in ()).throw(ValueError(x)))
                  for line in (root / "failure-events.jsonl").read_text(encoding="utf-8").splitlines()]
    except (OSError, ValueError, TypeError) as exc:
        return ["missing or invalid ledger/status: " + str(exc)]
    if not isinstance(status, dict):
        return ["run-status must be a JSON object"]
    run_id = status.get("runId")
    stages = status.get("diagnosticStages")
    if status.get("schemaVersion") != 1 or status.get("diagnosticSchemaVersion") != 1 or not isinstance(run_id, str) or not run_id:
        errors.append("invalid schema/runId")
    if not artifact(root, "run-status-canonical.json"):
        errors.append("missing canonical diagnostic status")
    else:
        try:
            if read_json(root / "run-status-canonical.json") != canonical_status(status, events):
                errors.append("canonical diagnostic status contradiction")
        except (OSError, ValueError, TypeError, AttributeError):
            errors.append("malformed canonical diagnostic status")
    if not isinstance(stages, dict) or set(stages) != set(STAGES) or not all(
            isinstance(value, str) and value in VERDICTS for value in stages.values()):
        errors.append("invalid diagnosticStages")
    by_id = {}
    counts = collections.Counter()
    for number, event in enumerate(events):
        if not isinstance(event, dict) or not event:
            errors.append(f"event {number}: invalid object")
            continue
        event_id, code, stage = event.get("eventId"), event.get("code"), event.get("stage")
        if not isinstance(event_id, str) or not event_id or event_id in by_id:
            errors.append(f"event {number}: invalid eventId")
        else:
            by_id[event_id] = event
        if event.get("schemaVersion") != 1 or event.get("runId") != run_id:
            errors.append(f"event {number}: schema/run mismatch")
        if not isinstance(code, str) or code not in P1 or PREFIX_STAGE.get(code.split("-")[0]) != stage:
            errors.append(f"event {number}: stage/code mismatch")
        else:
            counts[code] += 1
        verdict = event.get("verdict")
        if not isinstance(verdict, str) or verdict not in VERDICTS or not isinstance(event.get("classification"), str) or \
                event.get("classification") not in CLASSIFICATIONS:
            errors.append(f"event {number}: verdict/classification invalid")
        if not isinstance(event.get("confidence"), str) or event.get("confidence") not in {"CONFIRMED", "SUSPECTED", "INSUFFICIENT"}:
            errors.append(f"event {number}: confidence invalid")
        if event.get("detectorVersion") != "failure-taxonomy-v1":
            errors.append(f"event {number}: detectorVersion invalid")
        evidence = event.get("evidence")
        paths = evidence.get("artifactPaths") if isinstance(evidence, dict) else None
        if not isinstance(paths, list) or not paths or not all(artifact(root, p) for p in paths):
            errors.append(f"event {number}: missing/invalid evidence path")
        if verdict == "FAIL" and isinstance(paths, list) and not any(
                artifact(root, p) and (root / p).stat().st_size > 0 and
                ("exception" in p or "diagnostic" in p or "status.txt" in p or "receipt" in p)
                for p in paths):
            errors.append(f"event {number}: missing raw failure receipt")
        if verdict == "PARTIAL" and code in {"SYS-003", "SYS-004", "EXP-001", "EXP-002", "EXP-003", "SOL-003"}:
            if not isinstance(paths, list) or not any(artifact(root, p) and any(
                    token in (root / p).read_text(errors="replace") for token in
                    ("Bound", "bound", "Budget", "budget", "cancelled", "UNKNOWN", "unknown", "LIMIT", "limit", "pathLimit=", "failureKind=DEADLINE", "failureKind=TIMEOUT", "failureKind=CANCELLED")) for p in paths):
                errors.append(f"event {number}: missing bound/unknown receipt")
        causes = event.get("causeEventIds")
        if not isinstance(causes, list) or (verdict == "NOT_RUN" and not causes):
            errors.append(f"event {number}: invalid causes")
        if isinstance(stages, dict) and stage in stages and verdict != "NOT_RUN":
            actual = stages[stage]
            if actual in {"PASS", "NOT_RUN"} or (actual == "PARTIAL" and verdict == "FAIL"):
                errors.append(f"event {number}: stage verdict contradicts event")
        if code == "EXP-005":
            bound_nodes = {e.get("evidence", {}).get("cfgNodeId") for e in events
                           if isinstance(e, dict) and e.get("code") == "EXP-002" and
                           isinstance(e.get("evidence"), dict)}
            if not bound_nodes:
                errors.append("EXP-005 missing EXP-002")
            if not isinstance(evidence, dict) or evidence.get("cfgNodeId") not in bound_nodes or \
                    not isinstance(paths, list) or not any(
                    artifact(root, p) and p.endswith("bound.txt") and
                    ("node=" + str(evidence.get("cfgNodeId"))) in (root / p).read_text(errors="replace") for p in paths):
                errors.append("EXP-005 unrelated loop bound")
            if event.get("classification") == "ALGORITHM_LIMITATION_CONFIRMED":
                if event.get("confidence") != "CONFIRMED":
                    errors.append("EXP-005 confirmed classification without confirmed confidence")
                required = {"javaWitness", "sourcePath", "configPath", "cfgPath", "sourceHash",
                            "configHash", "cfgHash", "missingGoal"}
                if not isinstance(evidence, dict) or not required <= set(evidence):
                    errors.append("EXP-005 unproved CONFIRMED")
                else:
                    for kind in ("source", "config", "cfg"):
                        path = evidence[kind + "Path"]
                        if not artifact(root, path) or hashlib.sha256((root / path).read_bytes()).hexdigest() != evidence[kind + "Hash"]:
                            errors.append("EXP-005 " + kind + " hash mismatch")
                    witness = evidence["javaWitness"]
                    if not isinstance(witness, dict) or witness.get("goal") != evidence["missingGoal"] or \
                            not artifact(root, witness.get("receipt")) or not isinstance(paths, list) or \
                            witness.get("receipt") not in paths:
                        errors.append("EXP-005 independent Java witness missing")
                    else:
                        try:
                            from goal_witness import validate as validate_witness
                            validate_witness(root,evidence,run_id)
                        except (OSError,ValueError,AssertionError,KeyError,TypeError,StopIteration):
                            errors.append("EXP-005 executed typed goal witness missing or inconsistent")
            elif event.get("classification") != "ALGORITHM_LIMITATION_SUSPECTED":
                errors.append("EXP-005 invalid classification")
            elif event.get("confidence") != "SUSPECTED":
                errors.append("EXP-005 suspected classification without suspected confidence")
            if not any(e.get("code") == "COV-001" for e in events if isinstance(e, dict)):
                errors.append("EXP-005 missing COV-001")
            if not isinstance(paths, list) or not any(p.endswith("cfg-goals.txt") for p in paths):
                errors.append("EXP-005 missing goals receipt")
            goal = evidence.get("missingGoal") if isinstance(evidence, dict) else None
            if not isinstance(goal, str) or not artifact(root, "cfg-goals.txt") or not any(
                    line.startswith(goal + "\tNOT_WITNESSED") for line in
                    (root / "cfg-goals.txt").read_text(errors="replace").splitlines()):
                errors.append("EXP-005 missing related goal evidence")
        matching_status = (event.get("queryId") + "/status.txt") if isinstance(event.get("queryId"), str) else None
        if code == "SOL-005" and (not isinstance(paths, list) or not matching_status or
                matching_status not in paths or not artifact(root, matching_status) or
                not (root / matching_status).read_text(errors="replace").startswith("SAT")):
            errors.append("SOL-005 missing SAT receipt")
        if code == "SOL-005":
            if not isinstance(paths, list) or "prefix-replay.json" not in paths or not artifact(root, "prefix-replay.json"):
                errors.append("SOL-005 missing concrete prefix receipt")
            else:
                try:
                    prefix = read_json(root / "prefix-replay.json")
                    if prefix.get("queryId") != event.get("queryId") or not prefix.get("expected") or not isinstance(prefix.get("actual"), list) or \
                            prefix.get("expected") == prefix.get("actual") or not prefix.get("concreteInput"):
                        errors.append("SOL-005 unproved concrete prefix mismatch")
                    from nl_model_link import validate as validate_model_link
                    try:
                        validate_model_link(root,prefix,read_json)
                    except (OSError,ValueError,KeyError,TypeError) as failure:
                        errors.append("SOL-005 unproved model linkage: " + str(failure))
                except (OSError, ValueError, TypeError, AttributeError):
                    errors.append("SOL-005 malformed concrete prefix receipt")
        if code == "TRC-004":
            expected_paths = [p for p in paths if isinstance(p, str) and "expected-" in p and
                              p.endswith("-trace.txt")] if isinstance(paths, list) else []
            mismatch = False
            for expected_path in expected_paths:
                name = pathlib.PurePosixPath(expected_path).name
                actual_name = "branch-trace.txt" if name == "expected-control-trace.txt" else name[len("expected-"):]
                actual_path = str(pathlib.PurePosixPath(expected_path).with_name(actual_name))
                if actual_path in paths and artifact(root, expected_path) and artifact(root, actual_path):
                    mismatch |= (root / expected_path).read_bytes() != (root / actual_path).read_bytes()
            if not mismatch:
                errors.append("TRC-004 missing or equal expected/actual trace")
    state = {}
    def visit(event_id):
        if state.get(event_id) == 1:
            errors.append("causal cycle")
            return
        if state.get(event_id) == 2:
            return
        state[event_id] = 1
        causes = by_id[event_id].get("causeEventIds", [])
        for cause in causes if isinstance(causes, list) else []:
            if cause not in by_id:
                errors.append("missing causal event: " + str(cause))
            else:
                visit(cause)
        state[event_id] = 2
    for event_id in by_id:
        visit(event_id)
    if status.get("failureCounts") != dict(counts):
        errors.append("failureCounts contradict ledger")
    primary = next((e.get("eventId") for e in events if isinstance(e, dict) and e.get("verdict") == "FAIL"),
                   events[0].get("eventId") if events else None)
    if status.get("primaryFailure") != primary:
        errors.append("primaryFailure contradict ledger")
    blocking = next((e.get("eventId") for e in reversed(events) if isinstance(e, dict) and
                     e.get("verdict") in {"FAIL", "UNSUPPORTED"}),
                    events[0].get("eventId") if events else None)
    not_run = [{"stage": stage, "causeEventIds": [blocking]} for stage in STAGES
               if isinstance(stages, dict) and stages.get(stage) == "NOT_RUN" and events]
    if status.get("notRunCauses") != not_run:
        errors.append("notRunCauses contradict ledger")
    if isinstance(stages, dict) and any(v == "NOT_RUN" for v in stages.values()) and not events:
        errors.append("NOT_RUN without causal event")
    if isinstance(stages, dict):
        for stage in STAGES:
            observed = {e.get("verdict") for e in events if isinstance(e, dict) and e.get("stage") == stage
                        and e.get("verdict") != "NOT_RUN"}
            expected = "FAIL" if "FAIL" in observed else "UNSUPPORTED" if "UNSUPPORTED" in observed else \
                       "PARTIAL" if "PARTIAL" in observed else None
            if expected is not None and stages.get(stage) != expected:
                errors.append("stage transition/summary mismatch: " + stage)
        expected_status = "PASS" if not events and all(v == "PASS" for v in stages.values()) else \
                          "FAIL" if "FAIL" in stages.values() else \
                          "UNSUPPORTED" if "UNSUPPORTED" in stages.values() else "PARTIAL"
        if status.get("diagnosticStatus") != expected_status:
            errors.append("diagnosticStatus contradicts stages/ledger")
    if isinstance(stages, dict) and stages.get("SOLVER") == "PASS":
        queries = status.get("queries")
        if not isinstance(queries, list) or not queries or not all(
                isinstance(query, dict) and isinstance(query.get("id"), str) and
                artifact(root, query["id"] + "/model.txt") and
                artifact(root, query["id"] + "/constraints.smt2") and
                artifact(root, query["id"] + "/status.txt") for query in queries):
            errors.append("SOLVER PASS without model")
    if isinstance(stages, dict) and stages.get("COVERAGE") == "PASS" and artifact(root, "cfg-goals.txt"):
        if "NOT_WITNESSED" in (root / "cfg-goals.txt").read_text(errors="replace"):
            errors.append("COVERAGE PASS with missing goal")
    legacy = status.get("stages")
    if isinstance(legacy, dict) and legacy.get("oracle") == "PARTIAL" and isinstance(stages, dict) and stages.get("ORACLE") == "PASS":
        errors.append("ORACLE PASS contradicts independent-oracle evidence status")
    if isinstance(stages, dict) and stages.get("ORACLE") == "PASS":
        if not artifact(root, "producer-oracle.json") or not artifact(root, "oracle-review.json"):
            errors.append("ORACLE PASS without independent review artifact")
        else:
            try:
                policy = read_json(root / "producer-oracle.json")
                review = read_json(root / "oracle-review.json")
                if policy.get("independentGoldenReview") == "NOT_ATTACHED" or not isinstance(review, dict) or \
                        review.get("verdict") != "PASS":
                    errors.append("ORACLE PASS without approved review verdict")
            except (OSError, ValueError, TypeError, AttributeError):
                errors.append("ORACLE PASS with malformed review")
    if (root / "producer-bundle.json").exists():
        try:
            bundle = read_json(root / "producer-bundle.json")
            if bundle.get("runId") != run_id or bundle.get("stageReport") != status:
                errors.append("producer bundle run/summary contradiction")
            actual_names = {str(path.relative_to(root)) for path in root.rglob("*") if path.is_file()
                            and path != root / "producer-bundle.json"}
            if not isinstance(bundle.get("artifacts"), dict) or set(bundle["artifacts"]) != actual_names:
                errors.append("EVD-005 producer manifest omits artifacts")
            for name, entry in bundle.get("artifacts", {}).items():
                path = entry.get("path") if isinstance(entry, dict) else None
                if name != path or not artifact(root, path) or entry.get("runId") != run_id:
                    errors.append("EVD-005 missing/invalid producer artifact: " + name)
                elif hashlib.sha256((root / path).read_bytes()).hexdigest() != entry.get("sha256"):
                    errors.append("EVD-003 artifact hash mismatch: " + name)
        except (OSError, ValueError, TypeError, AttributeError) as exc:
            errors.append("invalid producer bundle: " + str(exc))
    if status.get("diagnosticStatus") == "PASS":
        if events or not isinstance(stages, dict) or any(v != "PASS" for v in stages.values()):
            errors.append("clean PASS contradicts ledger/stages")
        for path in REQUIRED_CLEAN:
            if not artifact(root, path):
                errors.append("clean PASS missing " + path)
        if not list(root.glob("input-*/values.txt")) or not list(root.glob("input-*/compile-receipt.txt")) or \
                not list(root.glob("input-*/branch-replay/branch-trace.txt")):
            errors.append("clean PASS missing input/driver/trace evidence")
        if artifact(root, "cfg-goals.txt") and "NOT_WITNESSED" in (root / "cfg-goals.txt").read_text(errors="replace"):
            errors.append("clean PASS with missing coverage goal")
    elif status.get("diagnosticStatus") not in {"FAIL", "PARTIAL", "UNSUPPORTED"}:
        errors.append("invalid diagnosticStatus")
    return errors


class DiagnosticValidator:
    def __init__(self, run_directory):
        self.run_directory = pathlib.Path(run_directory)

    def validate(self):
        return validate(self.run_directory)


def main():
    if len(sys.argv) != 2:
        print("usage: validate_diagnostic.py RUN_DIRECTORY", file=sys.stderr)
        return 2
    errors = DiagnosticValidator(sys.argv[1]).validate()
    if errors:
        print(json.dumps({"verdict": "DIA-001", "errors": errors}, sort_keys=True))
        return 1
    print(json.dumps({"verdict": "VALID", "schemaVersion": 1}, sort_keys=True))
    return 0


if __name__ == "__main__":
    sys.exit(main())
