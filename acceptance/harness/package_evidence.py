"""Package legacy partial evidence honestly under the existing v1 contract."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as harness

run = Path(sys.argv[1]).resolve()
report = Path(sys.argv[2]).resolve()
output = Path(sys.argv[3]).resolve()
output.mkdir(parents=True, exist_ok=False)
summary = json.loads((report/'summary.json').read_text())
checks = []
for case in summary['cases']:
    bundle = output/case['run']
    bundle.mkdir()
    original = run/case['run']
    for src, dest in [(original/'source-inventory.json','source.json'), (run/'config.json','config.json'),
                      (run/'oracle-candidates.json','oracle.json')]:
        shutil.copyfile(src,bundle/dest)
    shutil.copytree(original/'project',bundle/'project')
    toolchain = dict(dependencies=json.loads((report/'toolchain-hashes.json').read_text()),
        java=(run/'environment-java/stderr.txt').read_text(),
        maven=(run/'environment-maven/stdout.txt').read_text())
    harness.write(bundle/'toolchain.json',toolchain)
    (bundle/'log.txt').write_text('STDOUT\n'+(original/'process/stdout.txt').read_text()+
                                '\nSTDERR\n'+(original/'process/stderr.txt').read_text())
    shutil.copyfile(original/'process/receipt.json',bundle/'receipt.json')
    artifacts = {}
    for role, name in [('source','source.json'),('config','config.json'),('oracleSpec','oracle.json'),
                       ('toolchain','toolchain.json'),('log','log.txt'),('receipt','receipt.json')]:
        artifacts[role] = dict(path=name,sha256=harness.sha(bundle/name),runId=case['run'])
    for index,path in enumerate(sorted((bundle/'project').rglob('*.java'))):
        artifacts['sourceFile'+str(index)] = dict(path=str(path.relative_to(bundle)),sha256=harness.sha(path),runId=case['run'])
    # Stage output existence cannot prove successful compile/run or solver behavior.
    # Keep optional legacy outputs as capture roles, never as a claimed stage PASS.
    capture = bundle/'captured'
    capture.mkdir()
    capture_inventory = []
    for index,path in enumerate(sorted((original/'core-engine').rglob('*'))):
        if path.is_file() and path.suffix in ['.java','.txt']:
            destination = capture/(str(index)+'-'+path.name)
            shutil.copyfile(path,destination)
            capture_inventory.append(dict(path=str(destination.relative_to(bundle)),
                originalPath=str(path.relative_to(original)),sha256=harness.sha(destination),
                bytes=destination.stat().st_size,status='CAPTURED' if destination.stat().st_size else 'EMPTY_NOT_USABLE'))
            if destination.stat().st_size == 0:
                continue
            artifacts['legacyCapture'+str(index)] = dict(path=str(destination.relative_to(bundle)),
                          sha256=harness.sha(destination),runId=case['run'])
    harness.write(bundle/'capture-inventory.json',dict(files=capture_inventory,
                  note='Empty raw files retained on disk and hashed here, not supplied as valid stage artifacts.'))
    artifacts['captureInventory'] = dict(path='capture-inventory.json',sha256=harness.sha(bundle/'capture-inventory.json'),runId=case['run'])
    stages = dict(process=case['stages']['process'],solver='PARTIAL',materialization='PARTIAL',driver='PARTIAL',oracle='NOT_RUN')
    harness.write(bundle/'manifest.json',dict(schemaVersion=1,runId=case['run'],caseId=case['run'].removeprefix('legacy-').removesuffix('-repeat'),
                  artifacts=artifacts,stages=stages))
    result = harness.command([sys.executable,'-B',harness.EVIDENCE,'validate',bundle/'manifest.json'],
                             harness.ROOT,bundle/'validation')
    checks.append(dict(bundle=case['run'],exitCode=result['exitCode'],expected=2))
harness.write(output/'validation-summary.json',dict(checks=checks,
              expectedIncomplete=sum(x['exitCode']==2 for x in checks),semanticStatus='NOT_CERTIFIED'))
print(json.dumps(dict(bundles=len(checks),expectedIncomplete=sum(x['exitCode']==2 for x in checks))))
sys.exit(0 if all(x['exitCode']==2 for x in checks) else 1)
