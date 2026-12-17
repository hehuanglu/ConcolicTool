"""Fresh focused CLI evidence for bounded 1D integral arrays."""
from pathlib import Path
import json
import shutil
import sys
import run_m0 as h

ROOT = h.ROOT
if len(sys.argv) != 4:
    raise SystemExit('usage: run_m3_integral_array.py <tested-build-copy> <classpath-file> <new-output>')
build = (ROOT / sys.argv[1]).resolve()
classpath = (ROOT / sys.argv[2]).resolve().read_text().strip()
out = (ROOT / sys.argv[3]).resolve()
if out.parent != ROOT / 'acceptance/runs' or out.exists():
    raise SystemExit('output must be a fresh direct child of acceptance/runs')
out.mkdir()
project = out / 'project'
source = project / 'src/main/java'
source.mkdir(parents=True)
shutil.copyfile(ROOT / 'acceptance/fixtures/M3IntegralArrays.java', source / 'M3IntegralArrays.java')
native = ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
cp = str(build / 'target/classes') + ':' + classpath
methods = {
    'byteWrite': '([BIB)I',
    'shortWrite': '([SIS)I',
    'charWrite': '([CIC)I',
    'longWrite': '([JIJ)J',
    'newBytes': '(I)[B',
    'newShorts': '(I)[S',
    'newChars': '(I)[C',
    'newLongs': '(I)[J',
    'longBranch': '([JI)Z',
    'longAfterWrite': '([JIJ)Z',
}
checks = []
for name, descriptor in methods.items():
    target = out / ('cli-' + name)
    command = ['java', '-cp', cp, 'jcat.cli.PrimitiveCheck', str(project), str(source),
               'M3IntegralArrays#' + name + descriptor, str(target), str(native), 'BRANCH']
    receipt = h.command(command, ROOT, out / ('capture-' + name),240)
    checks.append({'method': name, 'exitCode': receipt['exitCode'], 'timedOut': receipt['timedOut']})
h.write(out / 'command-summary.json', {'checks': checks, 'build': str(build),
        'fixtureSha256': h.sha(source / 'M3IntegralArrays.java')})
print(json.dumps(checks))
sys.exit(0 if all(item['exitCode'] == 0 and not item['timedOut'] for item in checks) else 1)
