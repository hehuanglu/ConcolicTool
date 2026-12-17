"""Capture synthetic CLI failures/cancellation after real bounded attempts."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

base=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if not base.is_relative_to(h.ROOT/'acceptance/runs') or out.parent!=h.ROOT/'acceptance/runs':
    raise ValueError('Saved build and fresh direct run child required')
out.mkdir();native=h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
classpath_file=Path(sys.argv[3]).resolve() if len(sys.argv)>3 else base/'classpath.txt'
dependencies=classpath_file.read_text().strip()
cp=str(base/'build/target/classes')+':'+dependencies
h.write(out/'producer-hashes.json',dict(buildSource={str(p.relative_to(base/'build')):h.sha(p)
    for p in sorted((base/'build/src/main').rglob('*.java'))},pom=h.sha(base/'build/pom.xml'),
    classpathFile=str(classpath_file),classpathSha256=h.sha(classpath_file),
    dependencies={str(Path(p)):h.sha(Path(p)) for p in dependencies.split(':')},
    native={str(p):h.sha(p) for p in sorted(native.glob('*.dylib'))}))
classes=out/'capture-classes';classes.mkdir()
receipt=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,
                  h.ROOT/'acceptance/harness/BoundedFailureCapture.java'],h.ROOT,out/'compile-capture')
if receipt['exitCode']:raise RuntimeError('Capture compilation failed')
cp=str(classes)+':'+cp
project=out/'project';source=project/'src/main/java';source.mkdir(parents=True)
shutil.copyfile(h.ROOT/'acceptance/fixtures/BoundedQueue.java',source/'BoundedQueue.java')
(source/'BoundedSeed.java').write_text('public class BoundedSeed {public static int value(int x){int i=0;while(i<4)i++;return x;}}\n')
h.write(out/'source-inventory.json',{str(p.relative_to(project)):h.sha(p) for p in source.glob('*.java')})
checks=[]
for mode in ['BRANCH','MCDC']:
    for control,owner in [('replay-error','BoundedQueue'),('solver-error','BoundedQueue'),('cancel-error','BoundedQueue'),
                          ('seed-cancel-error','BoundedSeed'),('cooperative-cancel','BoundedQueue')]:
        for repeat in [1,2]:
            name=mode+'-'+control+'-'+str(repeat);target=out/name
            arg='cancel-error' if control=='seed-cancel-error' else control
            r=h.command(['java','-cp',cp,'jcat.cli.BoundedFailureCapture',project,source,
                owner+'#value(I)I',target,native,mode,arg],h.ROOT,out/('command-'+name),90)
            report=json.loads((target/'run-status.json').read_text())
            expected=0 if control=='cooperative-cancel' else 1
            passed=r['exitCode']==expected and not r['timedOut'] and len(report['boundedPaths'])==1
            passed &= report['stages']['process']==('PASS' if expected==0 else 'FAIL')
            passed &= report['exploration']==('PARTIAL' if expected==0 else 'NOT_COMPLETED')
            checks.append(dict(run=name,expectedExit=expected,exitCode=r['exitCode'],controlPassed=passed))
h.write(out/'summary.json',dict(checks=checks,harnessSha256=h.sha(Path(__file__)),
    captureSha256=h.sha(h.ROOT/'acceptance/harness/BoundedFailureCapture.java'),
    base=str(base),sourceInventorySha256=h.sha(out/'source-inventory.json'),
    scope='Synthetic replay-boundary, adapter rejection and cancellation controls; not native in-flight solver cancellation or Java target exceptions'))
print(json.dumps(checks));sys.exit(not all(x['controlPassed'] for x in checks))
