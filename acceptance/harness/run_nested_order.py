"""Fresh primitive composition replays; scoped evidence, not an M2 gate."""
from pathlib import Path
import shutil
import sys
import run_m0 as h

root = h.ROOT
out = (root / sys.argv[1]).resolve()
if out.parent != root / 'acceptance/runs':
    raise ValueError('Use a fresh direct child of acceptance/runs')
out.mkdir()
build = out / 'build'
shutil.copytree(root / 'finaltool/src', build / 'src')
shutil.copyfile(root / 'finaltool/pom.xml', build / 'pom.xml')
source = out / 'fixture/src/main/java'
source.mkdir(parents=True)
shutil.copyfile(root / 'acceptance/fixtures/NestedEvaluationOrder.java', source / 'NestedEvaluationOrder.java')
h.write(out / 'source-hashes.json', {str(p.relative_to(out)): h.sha(p)
    for parent in [build, out / 'fixture'] for p in sorted(parent.rglob('*')) if p.is_file()})
native = root / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
checks = []

def run(label, args, timeout=90):
    receipt = h.command(args, root, out / label, timeout)
    checks.append(dict(label=label, exitCode=receipt['exitCode']))
    return receipt['exitCode'] == 0

run('revision', ['git', 'rev-parse', 'HEAD'])
run('patch', ['git', 'diff', '--binary'])
run('java', ['java', '-version'])
run('maven', ['mvn', '-version'])
cpfile = out / 'classpath.txt'
if run('compile', ['mvn', '-o', '-q', '-f', build / 'pom.xml', '-DskipTests', 'compile',
                  'dependency:build-classpath', '-Dmdep.outputFile=' + str(cpfile)], 180):
    cp = str(build / 'target/classes') + ':' + cpfile.read_text().strip()
    h.write(out / 'dependency-hashes.json', {str(p): h.sha(p)
        for p in [Path(x) for x in cpfile.read_text().strip().split(':')] +
        [native / 'libz3.dylib', native / 'libz3java.dylib']})
    for mode in ['BRANCH', 'MCDC']:
        for method in ['returnedAssignment', 'compoundAssignment', 'promotion',
                       'divisionOrder', 'narrowing', 'returnedCompound']:
            for repeat in [1, 2]:
                name = mode + '-' + method + '-' + str(repeat)
                run('cli-' + name, ['java', '-cp', cp, 'jcat.cli.PrimitiveCheck',
                    out / 'fixture', source, 'NestedEvaluationOrder#' + method + '(I)I',
                    out / name, native, mode])
h.write(out / 'summary.json', dict(checks=checks, harnessSha256=h.sha(Path(__file__)),
                                 fullM2='INCOMPLETE', scope='six primitive composition fixtures'))
print(checks)
sys.exit(0 if all(c['exitCode'] == 0 for c in checks) else 1)
