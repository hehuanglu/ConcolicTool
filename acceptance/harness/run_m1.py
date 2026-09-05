"""Compile/test M1 independently; capture commands, source and boundary evidence."""
from pathlib import Path
import json
import shutil
import sys
import run_m0 as harness

root = harness.ROOT
out = (root / sys.argv[1]).resolve()
if out.parent != root / 'acceptance/runs':
    raise ValueError('Use a fresh direct child of acceptance/runs')
out.mkdir()
approval=json.loads((root/'acceptance/oracles/approval-v1.json').read_text())
if approval['oracleSha256'] != harness.sha(root/'acceptance/oracles/candidates.json') or approval['fixtureSha256'] != harness.sha(root/'acceptance/fixtures/FeatureCandidates.java'):
    raise ValueError('Reviewed oracle content changed; review required')
shutil.copyfile(root/'acceptance/oracles/approval-v1.json',out/'oracle-approval.json')
tool = root / 'finaltool'
build=out/'build'; build.mkdir()
shutil.copytree(tool/'src',build/'src')
shutil.copyfile(tool/'pom.xml',build/'pom.xml')
checks=[]
def run(label,args,expected=0):
    result=harness.command(args,root,out/label,180)
    checks.append(dict(check=label,exitCode=result['exitCode'],expected=expected))
    return result['exitCode'] == expected

run('java-version',['java','-version'])
run('git-diff',['git','diff','--binary'])
run('tests',['mvn','-o','-f',build/'pom.xml','test','-Djcat.corpus='+str(root/'corpus')])
if (build/'target/surefire-reports').exists():
    shutil.copytree(build/'target/surefire-reports',out/'surefire-reports')
domain=list(sorted((build/'src/main/java/jcat/domain').glob('*.java')))
classes=out/'domain-classes'; classes.mkdir()
run('domain-compile',['javac','--release','11','-proc:none','-cp',classes,'-d',classes,*domain])
run('domain-scan',[sys.executable,'-B',root/'skills/jcat-semantic-change/scripts/check_boundaries.py',build/'src/main/java/jcat/domain'])
for name,target,snapshot in [('corpus','corpus','corpus'),('spike','spike-results','spike'),('manifest','CORPUS_MANIFEST.md','manifest'),('legacy','original-tool/core-engine/cfg/src','legacy')]:
    run('preserve-'+name,[sys.executable,'-B',harness.EVIDENCE,'verify',root/target,root/f'acceptance/runs/m1-start/{snapshot}.json'])
harness.write(out/'source-hashes.json',{str(p.relative_to(build)):harness.sha(p) for p in sorted((build/'src').rglob('*')) if p.is_file()})
harness.write(out/'summary.json',dict(checks=checks,harnessSha256=harness.sha(Path(__file__)),
    semanticScope='M1 frontend only; no solving, coverage, generated-driver oracle, or release certification'))
print(json.dumps(checks,indent=2))
sys.exit(0 if all(c['exitCode']==c['expected'] for c in checks) else 1)
