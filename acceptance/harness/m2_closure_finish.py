"""Final source/dependency/protected-state audit; no product execution."""
from pathlib import Path
import json
import sys
import run_m0 as h
import change_session as capture

ROOT=h.ROOT;BASE=ROOT/'acceptance/runs/m2-closure-20260927'
BUILD=ROOT/'acceptance/runs/m2-closure-final-v2-20260927'
if len(sys.argv)==1:
    inputs=['acceptance/harness/m2_closure_finish.py','skills/jcat-evidence-validation/scripts/evidence.py',
        'acceptance/runs/m2-closure-20260927/targets.json',*capture.TOOLS]
    inputs += [str((BASE/f'before-{i}.json').relative_to(ROOT)) for i in range(7)]
    inputs += [str(p.relative_to(ROOT)) for p in sorted((ROOT/'finaltool/src').rglob('*')) if p.is_file()]
    result,code=capture.run(ROOT,str((BASE/'final-audit-capture').relative_to(ROOT)),inputs,
        [sys.executable,'-B','acceptance/harness/m2_closure_finish.py','child'],240)
    print(result['status'],code);sys.exit(code)
out=BASE/'final-audit';out.mkdir();checks=[]
for i,target in enumerate(json.loads((BASE/'targets.json').read_text())):
    r=h.command([sys.executable,'-B',h.EVIDENCE,'verify',ROOT/target,BASE/f'before-{i}.json'],ROOT,out/f'preserve-{i}',120)
    checks.append(dict(target=target,exitCode=r['exitCode'],timedOut=r['timedOut']))
current={str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
tested=json.loads((BUILD/'source-hashes.json').read_text())
assert current==tested,'CURRENT_SOURCE_NOT_THE_TESTED_BUILD'
assert h.sha(ROOT/'finaltool/pom.xml')==h.sha(BUILD/'build/pom.xml'),'POM_NOT_TESTED'
before=json.loads((BASE/'source-before.json').read_text())
h.write(out/'source-identity.json',dict(source=current,testedSourceInventorySha256=h.sha(BUILD/'source-hashes.json'),
    changedFiles=[p for p in sorted(before.keys()|current.keys()) if before.get(p)!=current.get(p)],
    currentEqualsTested=True,pomEqualsTested=True))
dependencies=json.loads((BUILD/'dependency-hashes.json').read_text())
assert dependencies and all(h.sha(Path(p))==s for p,s in dependencies.items()),'RUNTIME_DEPENDENCY_CHANGED'
cache={str(p.relative_to(BASE/'dependency-cache')):h.sha(p) for p in (BASE/'dependency-cache').rglob('*') if p.is_file()}
cache_before=json.loads((BASE/'dependency-cache-before.json').read_text())
changes=[p for p in sorted(cache.keys()|cache_before.keys()) if cache.get(p)!=cache_before.get(p)]
h.write(out/'dependencies.json',dict(runtimeFiles=len(dependencies),runtimeHashesMatch=True,
    cacheChanges=changes,cacheByteIdentical=not changes))
r=h.command(['git','diff','--check'],ROOT,out/'diff-check',60)
assert r['exitCode']==0,'DIFF_CHECK_FAILED'
h.command(['git','diff','--binary'],ROOT,out/'dirty-patch',60)
h.command(['git','status','--short'],ROOT,out/'dirty-status',60)
h.write(out/'summary.json',dict(checks=checks,sourceEqualsTested=True,runtimeHashesMatch=True,
    scope='PROTECTED_INTERVAL_AND_FINAL_REVISION;NOT_SEMANTIC_OR_MILESTONE_SIGNOFF'))
print(json.dumps(dict(protected=len(checks),failed=[c for c in checks if c['exitCode'] or c['timedOut']],
    changedProductFiles=len([p for p in before.keys()|current.keys() if before.get(p)!=current.get(p)]),
    runtimeFiles=len(dependencies),cacheChanges=len(changes))))
sys.exit(any(c['exitCode'] or c['timedOut'] for c in checks))
