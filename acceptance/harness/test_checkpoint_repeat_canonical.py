"""Only declared run ownership may differ; canonical semantic changes must remain visible."""
from pathlib import Path
import json,sys
import run_m0 as h
out=Path(sys.argv[1]);out.mkdir();run=out/'fixture';run.mkdir()
for repeat in [1,2]:
 folder=run/('control-'+str(repeat));folder.mkdir()
 (folder/'run-status.json').write_text(json.dumps({'stages':{'process':'PASS'},'queries':[],'runId':'run-'+str(repeat)}))
 (folder/'run-status-canonical.json').write_text('{"semantic":"same","inputs":[1]}\n')
 (folder/'result.txt').write_text('SAME_CONCRETE_RESULT\n')
first=h.command(['python3','-B','acceptance/harness/m2_repeat_profile.py',run,out/'same.json'],h.ROOT,out/'same',30);assert first['exitCode']==0
(run/'control-2/run-status-canonical.json').write_text('{"semantic":"same","inputs":[2]}\n')
second=h.command(['python3','-B','acceptance/harness/m2_repeat_profile.py',run,out/'different.json'],h.ROOT,out/'different',30);assert second['exitCode']==1
assert 'run-status-canonical.json' in json.loads((out/'different.json').read_text())['comparisons'][0]['differences']
print('RUN_ID_EXCLUDED_BY_VERSIONED_CANONICAL_SCHEMA;INPUT_DIFFERENCE_REJECTED')
