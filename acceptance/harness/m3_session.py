"""Caller-owned M3 commands, exclusive outputs and capture; not semantic verdicts."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
import change_session as c
ROOT=h.ROOT
BASE=ROOT/'acceptance/runs/m3-20260928'
NATIVE=ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
def inputs():
 return [str(p.relative_to(ROOT)) for p in sorted((ROOT/'finaltool/src').rglob('*')) if p.is_file()]+['finaltool/pom.xml','FINAL_APPROVAL.md','acceptance/M3_WORKFLOW.md','acceptance/M3_DECISIONS_20260928.md','acceptance/fixtures/M3References.java','acceptance/fixtures/M3ReferenceOracle.java','acceptance/harness/m3_session.py',*c.TOOLS]
def child(phase,tests):
 out=BASE/phase;out.mkdir()
 shutil.copytree(ROOT/'finaltool/src',out/'build/src');shutil.copyfile(ROOT/'finaltool/pom.xml',out/'build/pom.xml')
 r=h.command(['mvn','-o','-q','-Dmaven.repo.local='+str(BASE/'dependency-cache'),'-f',out/'build/pom.xml','-Dtest='+tests,'-Djcat.corpus='+str(ROOT/'corpus'),'-Djcat.native='+str(NATIVE),'test'],ROOT,out/'tests',240)
 return r['exitCode'] or int(r['timedOut'] or r['interrupted'])
if __name__=='__main__':
 phase=sys.argv[1]
 if phase=='child':sys.exit(child(sys.argv[2],sys.argv[3]))
 if phase=='verify':
  ok=True
  for i,p in enumerate(json.loads((BASE/'targets.json').read_text())):
   r=h.command([sys.executable,'-B',h.EVIDENCE,'verify',ROOT/p,BASE/f'before-{i}.json'],ROOT,BASE/('verify-'+sys.argv[2]+'-'+str(i)),120)
   ok &= r['exitCode']==0 and not r['timedOut']
  print('PROTECTED_IDENTICAL' if ok else 'PRESERVATION_FAILED');sys.exit(0 if ok else 1)
 if phase=='build':
  argv=[sys.executable,'-B','acceptance/harness/run_m2.py',sys.argv[2],'--build-only','--maven-repository',str(BASE/'dependency-cache')]
  names=inputs()+['acceptance/harness/run_m2.py','acceptance/oracles/candidates.json','acceptance/oracles/approval-v1.json','skills/jcat-semantic-change/scripts/check_boundaries.py','skills/jcat-evidence-validation/scripts/evidence.py']
  report,code=c.run(ROOT,str((BASE/'build-capture').relative_to(ROOT)),names,argv,900)
 else:
  report,code=c.run(ROOT,str((BASE/(phase+'-capture')).relative_to(ROOT)),inputs(),[sys.executable,'-B','acceptance/harness/m3_session.py','child',phase,sys.argv[2]],300)
 print(report['status'],code);sys.exit(code)
