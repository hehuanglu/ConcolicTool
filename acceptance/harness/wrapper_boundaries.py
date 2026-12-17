"""Exact tested build, standalone domain boundary and pinned environment identities."""
from pathlib import Path
import sys,json,os
import run_m0 as h
build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
root=h.ROOT;checks=[]
def command(label,argv,timeout=60):
 r=h.command(argv,root,out/label,timeout);checks.append(dict(label=label,exitCode=r['exitCode'],timedOut=r['timedOut']));assert not r['exitCode'] and not r['timedOut']
source=json.loads((build/'source-hashes.json').read_text());assert source=={str(p.relative_to(root/'finaltool')):h.sha(p) for p in (root/'finaltool/src').rglob('*') if p.is_file()}
assert source=={str(p.relative_to(build/'build')):h.sha(p) for p in (build/'build/src').rglob('*') if p.is_file()}
classes=out/'domain-classes';classes.mkdir()
command('domain-compile',['javac','--release','11','-proc:none','-cp',classes,'-d',classes,*sorted((build/'build/src/main/java/jcat/domain').glob('*.java'))])
command('domain-scan',[sys.executable,'-B','/Users/hahoangloc/.codex/skills/jcat-semantic-change/scripts/check_boundaries.py',build/'build/src/main/java/jcat/domain'])
command('java',['java','-version']);command('maven',['mvn','-version'])
command('boxing-bytecode',['javap','-c','-p','-classpath',build/'build/target/classes','jcat.domain.BoxedRecord'])
old=root/'acceptance/runs/checkpoint-rsa-20261003-01/final-boundaries/toolchain-hashes.json';pinned=json.loads(old.read_text());assert all(h.sha(Path(p))==sha for p,sha in pinned.items())
paths=[Path(p) for p in (build/'classpath.txt').read_text().strip().split(':')]+[Path(p) for p in pinned if not '/dependency-cache/' in p]
h.write(out/'toolchain-hashes.json',{str(p):h.sha(p) for p in paths})
h.write(out/'dependency-cache-hashes.json',{str(p.relative_to(build.parent/'dependency-cache')):h.sha(p) for p in sorted((build.parent/'dependency-cache').rglob('*')) if p.is_file()})
receipt=json.loads((build/'tests/receipt.json').read_text());h.write(out/'identity.json',dict(checks=checks,fullTestReceiptSha256=h.sha(build/'tests/receipt.json'),unfiltered=not any(str(x).startswith('-Dtest=') for x in receipt['command']),fullTestsPassed=receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted'],sourceInventorySha256=h.sha(build/'source-hashes.json'),classHashes={str(p.relative_to(build/'build/target/classes')):h.sha(p) for p in sorted((build/'build/target/classes').rglob('*.class'))},env={k:os.environ.get(k) for k in ['JAVA_HOME','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','LANG']}))
print('DOMAIN_COMPILE_BOUNDARY_AND_PINNED_TOOLCHAIN_PASS')
