"""Capture a stage-check invocation (including expected checker failures)."""
from pathlib import Path
import sys
import run_m0 as h

source=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if out.parent!=h.ROOT/'acceptance/runs':raise ValueError('Fresh run child required')
out.mkdir()
receipt=h.command([sys.executable,'-B',h.ROOT/'acceptance/harness/validate_stage_reports.py',source,out/'report.json'],h.ROOT,out/'check')
h.write(out/'checker-hash.json',{'sha256':h.sha(h.ROOT/'acceptance/harness/validate_stage_reports.py')})
print(receipt);sys.exit(receipt['exitCode'])
