"""A completed bounded-only mode has zero witnesses, not a tool failure."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
import experience_evaluate as e

base=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir();checks=[]
for mode in ['BRANCH','MCDC']:
    original=base/mode
    expected=dict(canonicalPath=str(original/f'cfg-{mode}.txt'),canonicalSha256=h.sha(original/f'cfg-{mode}.txt'),
        edgeGoalIds=[s.split('\t')[0] for s in (original/'cfg-goals.txt').read_text().splitlines() if '\t' in s],
        conditionGoalIds=[s.split('\t')[1]+'\t'+s.split('\t')[2] for s in (original/'mcdc-witnesses.txt').read_text().splitlines()[2:]] if mode=='MCDC' else [])
    receipt=json.loads((base/('process-'+mode)/'receipt.json').read_text())
    for control in ['unchanged','missing-prefix']:
        folder=out/(mode+'-'+control);shutil.copytree(original,folder)
        if control=='missing-prefix':(folder/'bounded-0/cfg-edge-trace.txt').unlink()
        audit=out/(mode+'-'+control+'-audit');audit.mkdir();result=e.audit(folder,expected,mode,receipt,audit)
        h.write(audit/'result.json',result)
        passed=(result['display']=='0.00%' and result['status']!='ERROR' and result['rawOracle']=='NOT_RUN') if control=='unchanged' else result['status']=='ERROR' and result['display'] is None
        checks.append(dict(mode=mode,control=control,passed=passed,result=result['status'],display=result['display']))
h.write(out/'summary.json',dict(checks=checks,scope='BOUNDED_PREFIX_NO_COMPLETED_JAVA_INPUT;NO_INFEASIBILITY_OR_ORACLE_PASS_CLAIM'))
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
