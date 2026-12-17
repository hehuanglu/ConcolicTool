"""One RSA change session; captures draft before each caller-owned phase."""
from pathlib import Path
import sys,shutil,json
import run_m0 as h
import change_session as c
ROOT=h.ROOT
BASE=ROOT/'acceptance/runs/checkpoint-rsa-20261003-01'
NATIVE=ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
def inputs():
 roots=['finaltool/src','acceptance/fixtures','acceptance/harness','acceptance/profiles']
 return sorted({str(p.relative_to(ROOT)) for r in roots for p in (ROOT/r).rglob('*') if p.is_file() and '__pycache__' not in p.parts}|{'finaltool/pom.xml','acceptance/REFERENCE_STRING_ARRAY_AUDIT_20261003.md'})
def child(label,tests):
 out=BASE/label;out.mkdir();build=out/'build'
 shutil.copytree(ROOT/'finaltool/src',build/'src');shutil.copyfile(ROOT/'finaltool/pom.xml',build/'pom.xml')
 evidence=out/'raw-replays';evidence.mkdir()
 argv=['mvn','-o','-f',str(build/'pom.xml'),'-Dmaven.repo.local='+str(BASE/'dependency-cache'),'-Djcat.corpus='+str(ROOT/'corpus'),'-Djcat.native='+str(NATIVE),'-Djcat.checkpoint.evidence='+str(evidence)]
 if tests!='FULL':argv+=['-Dtest='+tests]
 argv+=['test','dependency:build-classpath','-Dmdep.outputFile='+str(out/'classpath.txt')]
 r=h.command(argv,ROOT,out/'tests',3600 if tests=='FULL' else 600)
 h.write(out/'source-hashes.json',{str(p.relative_to(build)):h.sha(p) for p in sorted((build/'src').rglob('*')) if p.is_file()})
 return r['exitCode'] or int(r['timedOut'] or r['interrupted'])
if __name__=='__main__':
 if sys.argv[1]=='child':sys.exit(child(*sys.argv[2:]))
 label,tests=sys.argv[1:];report,code=c.run(ROOT,str((BASE/(label+'-capture')).relative_to(ROOT)),inputs(),[sys.executable,'-B','acceptance/harness/checkpoint_session.py','child',label,tests],3660 if tests=='FULL' else 660)
 print(report['status'],code);sys.exit(code)
