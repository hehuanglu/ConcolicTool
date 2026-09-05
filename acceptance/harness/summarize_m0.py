"""Read raw M0 receipts, retain stage uncertainty and package inventory explicitly."""
import json
import os
from pathlib import Path
import shutil
import sys
import run_m0 as harness

root = Path(sys.argv[1]).resolve()
out = Path(sys.argv[2]).resolve()
out.mkdir(parents=True, exist_ok=False)
oracle = [json.loads(p.read_text()) for p in sorted(root.glob('oracle-*/result.json'))]
cases = []
markers = ['Compilation failed', 'NumberFormatException', 'Exception in thread', 'HỆ THỐNG CRASH',
           'Lỗi nghiêm trọng làm dừng quá trình Test', 'Exception:', 'Error:']
for path in sorted(root.glob('legacy-*/process/receipt.json')):
    receipt = json.loads(path.read_text())
    directory = path.parent
    hits = []
    for filename in ['stdout.txt','stderr.txt']:
        for number, line in enumerate((directory / filename).read_text(errors='replace').splitlines(),1):
            if any(marker in line for marker in markers):
                hits.append(dict(file=str((directory/filename).relative_to(root)),line=number,text=line))
    cases.append(dict(run=directory.parent.name, exitCode=receipt['exitCode'], timeout=receipt['timedOut'],
                      durationSeconds=receipt['durationSeconds'], diagnostics=hits,
                      stages=dict(process='FAIL' if receipt['exitCode'] or hits else 'PASS', solver='UNVERIFIED',
                                  materialization='UNVERIFIED',driver='UNVERIFIED',oracle='NOT_RUN'),
                      semanticStatus='NOT_CERTIFIED'))
dependencies = root / 'dependency-classpath.txt'
tool_files = [Path(x) for x in dependencies.read_text().strip().split(os.pathsep)]
native = harness.ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
tool_files += [native/'libz3.dylib', native/'libz3java.dylib']
harness.write(out/'toolchain-hashes.json',{str(p):harness.sha(p) for p in tool_files})
# These remain historical evidence, never presented as fresh run logs.
historical = out/'historical-determinism'
historical.mkdir()
for name in ['run-1.log','run-2.log']:
    shutil.copyfile(harness.ROOT/'spike-results/determinism/repeated-primitive-basic'/name, historical/name)
harness.write(out/'summary.json',dict(sourceRun=str(root), candidateCases=len(oracle),
              candidatePass=sum(x['candidatePass'] for x in oracle),oracleReview='PENDING_USER_REVIEW',
              legacyInvocations=len(cases),cases=cases,preservation=json.loads((root/'preservation.json').read_text()),
              milestone='M0_INCOMPLETE',semanticStatus='NOT_CERTIFIED'))
# Includes .log and all hidden files; no git-ignore based omissions.
inventory = {str(p.relative_to(root)):harness.sha(p) for p in sorted(root.rglob('*')) if p.is_file()}
harness.write(out/'run-inventory.json',inventory)
harness.write(out/'historical-log-hashes.json',{p.name:harness.sha(p) for p in historical.iterdir()})
print(json.dumps(dict(candidatePass=sum(x['candidatePass'] for x in oracle),candidateCases=len(oracle),
       invocations=len(cases),withDiagnostics=sum(bool(x['diagnostics']) for x in cases),
       nonzeroExit=sum(x['exitCode']!=0 for x in cases),maxSeconds=max(x['durationSeconds'] for x in cases),
       minSeconds=min(x['durationSeconds'] for x in cases),inventoryFiles=len(inventory)),indent=2))
