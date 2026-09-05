"""Fresh source/build capture for CFG regression red/green; no corpus writes."""
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

out=(h.ROOT/sys.argv[1]).resolve()
if out.parent!=h.ROOT/'acceptance/runs': raise ValueError('Fresh acceptance/runs child required')
out.mkdir();build=out/'build';build.mkdir()
shutil.copytree(h.ROOT/'finaltool/src',build/'src')
shutil.copyfile(h.ROOT/'finaltool/pom.xml',build/'pom.xml')
h.write(out/'source-hashes.json',{str(p.relative_to(build)):h.sha(p) for p in sorted(build.rglob('*')) if p.is_file()})
h.write(out/'harness-hash.json',{'sha256':h.sha(Path(__file__))})
args=['mvn','-o','-f',build/'pom.xml','test','-Djcat.corpus='+str(h.ROOT/'corpus'),
      '-Djcat.native='+str(h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin')]
if len(sys.argv)>2:args+=['-Dtest='+sys.argv[2]]
receipt=h.command(args,h.ROOT,out/'tests',600)
checks=[]
for name,target in [('corpus','corpus'),('spike','spike-results'),('manifest','CORPUS_MANIFEST.md'),('legacy','original-tool/core-engine/cfg/src')]:
    result=h.command([sys.executable,'-B',h.EVIDENCE,'verify',h.ROOT/target,h.ROOT/f'acceptance/runs/m2-cfg-before-{name}.json'],h.ROOT,out/('preserve-'+name))
    checks.append({'name':name,'exitCode':result['exitCode']})
h.write(out/'summary.json',{'testExitCode':receipt['exitCode'],'preservation':checks,'fullM2':'INCOMPLETE'})
print(json.dumps(receipt));sys.exit(receipt['exitCode'] if receipt['exitCode'] else int(any(c['exitCode'] for c in checks)))
