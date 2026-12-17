"""Fresh, scoped String CLI evidence; exit status is not a semantic verdict."""
from pathlib import Path
import json
import shutil
import sys
import run_m0 as h

ROOT = h.ROOT
if len(sys.argv) != 4:
    raise SystemExit('usage: run_m3_string.py <tested-build-copy> <classpath-file> <new-output>')
build = (ROOT / sys.argv[1]).resolve()
classpath = (ROOT / sys.argv[2]).resolve().read_text().strip()
out = (ROOT / sys.argv[3]).resolve()
if out.parent != ROOT / 'acceptance/runs' or out.exists():
    raise SystemExit('output must be a fresh direct child of acceptance/runs')
out.mkdir()
project = out / 'project'
source = project / 'src/main/java'
source.mkdir(parents=True)
shutil.copyfile(ROOT / 'acceptance/fixtures/M3References.java', source / 'M3References.java')
native = ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
cp = str(build / 'target/classes') + ':' + classpath
methods = {
    'basic': '(Ljava/lang/String;)Z',
    'substring': '(Ljava/lang/String;)Z',
    'charAt': '(Ljava/lang/String;I)C',
    'slice': '(Ljava/lang/String;II)Ljava/lang/String;',
    'equalsText': '(Ljava/lang/String;Ljava/lang/String;)Z',
    'nested': '(Ljava/lang/String;I)C',
}
checks = []
for name, descriptor in methods.items():
    target = out / ('cli-' + name)
    command = ['java', '-cp', cp, 'jcat.cli.PrimitiveCheck', str(project), str(source),
               'M3References#' + name + descriptor, str(target), str(native), 'BRANCH']
    receipt = h.command(command, ROOT, out / ('capture-' + name),240)
    checks.append({'method': name, 'exitCode': receipt['exitCode'], 'timedOut': receipt['timedOut']})
h.write(out / 'command-summary.json', {'checks': checks, 'build': str(build),
        'fixtureSha256': h.sha(source / 'M3References.java')})
print(json.dumps(checks))
sys.exit(0 if all(item['exitCode'] == 0 and not item['timedOut'] for item in checks) else 1)
