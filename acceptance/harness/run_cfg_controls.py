"""Capture explicit reference/null rejection via the actual CLI and stage report."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

run=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if run.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':raise ValueError('Direct run children required')
out.mkdir();cp=str(run/'build/target/classes')+':'+(run/'classpath.txt').read_text().strip()
native=h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin';checks=[]
for name,source in [
    ('null-local','public class UnsupportedReference {public static int f(int x){Object a=null;return a==null?1:2;}}'),
    ('string-switch','public class UnsupportedReference {public static int f(int x){String s=null;switch(s){case "a":return 1;default:return 2;}}}')]:
    fixture=out/(name+'-fixture');fixture.mkdir();src=fixture/'src';src.mkdir()
    (src/'UnsupportedReference.java').write_text(source)
    h.write(fixture/'source-hashes.json',{'UnsupportedReference.java':h.sha(src/'UnsupportedReference.java')})
    target=out/name
    receipt=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',fixture,src,'UnsupportedReference#f(I)I',target,native,'BRANCH'],h.ROOT,out/('cli-'+name),90)
    report=json.loads((target/'run-status.json').read_text())
    passed=receipt['exitCode']==1 and report['stages']['process']=='UNSUPPORTED' and report['stages']['driver']=='NOT_RUN' and not report['inputs'] and any('UNSUPPORTED_OBJECT_NULL' in d for d in report['diagnostics'])
    checks.append({'control':name,'exitCode':receipt['exitCode'],'stages':report['stages'],'passed':passed})
h.write(out/'summary.json',{'checks':checks,'harnessSha256':h.sha(Path(__file__)),
    'scope':'Expected UNSUPPORTED before execution, not Java NullPointerException support'})
print(json.dumps(checks));sys.exit(not all(c['passed'] for c in checks))
