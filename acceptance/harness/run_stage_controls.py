"""Save negative CLI evidence using a successfully tested build snapshot."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve()
out=(h.ROOT/sys.argv[2]).resolve()
if base.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':
    raise ValueError('Run paths must be direct children of acceptance/runs')
summary=json.loads((base/'summary.json').read_text())
if not any(c['label']=='tests' and c['exitCode']==0 for c in summary['checks']):
    raise ValueError('Successful build/tests required')
out.mkdir()
project=out/'project'; source=project/'src/main/java';source.mkdir(parents=True)
shutil.copyfile(h.ROOT/'acceptance/fixtures/StageControl.java',source/'StageControl.java')
cp=str(base/'build/target/classes')+':'+(base/'classpath.txt').read_text().strip()
checks=[]
for method,stage in [('inaccessible','FAIL'),('unsupported','UNSUPPORTED')]:
    target=out/method
    receipt=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',project,source,
        'StageControl#'+method+'(I)I',target,h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'],h.ROOT,out/('command-'+method),90)
    report=json.loads((target/'run-status.json').read_text())
    passed=receipt['exitCode']==1 and not receipt['timedOut'] and report['stages']['process']==stage
    checks.append(dict(case=method,expectedExitCode=1,actualExitCode=receipt['exitCode'],controlPassed=passed))
h.write(out/'summary.json',dict(checks=checks,buildSourceHashesSha256=h.sha(base/'source-hashes.json'),
    fixtureSha256=h.sha(source/'StageControl.java'),harnessSha256=h.sha(Path(__file__))))
print(json.dumps(checks,indent=2))
sys.exit(0 if all(c['controlPassed'] for c in checks) else 1)
