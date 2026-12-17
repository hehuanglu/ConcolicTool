import json
from pathlib import Path
import sys
from validate_cfg_run import validate as cfg
from validate_stage_reports import validate as stages

root = Path(sys.argv[1])
result = {}
for mode in ("BRANCH", "MCDC"):
    output = root / f"out-{mode}"
    result[mode] = {"cfg": cfg(output), "stages": stages(output / "run-status.json")}
print(json.dumps(result, indent=2))
