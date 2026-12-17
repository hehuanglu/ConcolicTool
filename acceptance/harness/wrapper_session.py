"""One bounded wrapper/Math change session, exclusive captured phases."""
from pathlib import Path
import shutil,sys,json
import run_m0 as h
import change_session as c
ROOT=h.ROOT
BASE=ROOT/'acceptance/runs/checkpoint-wbm-20261003-01'
NATIVE=ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
def inputs():
 return sorted({str(p.relative_to(ROOT)) for r in ['finaltool/src','acceptance/fixtures','acceptance/harness','acceptance/profiles'] for p in (ROOT/r).rglob('*') if p.is_file() and '__pycache__' not in p.parts}|{'finaltool/pom.xml','JAVA_SEMANTICS_PROFILE.md'})
def child(label,tests):
 out=BASE/label;out.mkdir();build=out/'build'
 src=BASE/'inputs/finaltool' if label=='baseline-full' else ROOT/'finaltool'
 shutil.copytree(src/'src',build/'src');shutil.copyfile(src/'pom.xml',build/'pom.xml')
 evidence=out/'raw-replays';evidence.mkdir()
 argv=['mvn','-o','-f',str(build/'pom.xml'),'-Dmaven.repo.local='+str(BASE/'dependency-cache'),'-Djcat.corpus='+str(ROOT/'corpus'),'-Djcat.native='+str(NATIVE),'-Djcat.checkpoint.evidence='+str(evidence)]
 if tests!='FULL':argv+=['-Dtest='+tests]
 argv+=['test','dependency:build-classpath','-Dmdep.outputFile='+str(out/'classpath.txt')]
 r=h.command(argv,ROOT,out/'tests',3600 if tests=='FULL' else 900)
 h.write(out/'source-hashes.json',{str(p.relative_to(build)):h.sha(p) for p in sorted((build/'src').rglob('*')) if p.is_file()})
 return r['exitCode'] or int(r['timedOut'] or r['interrupted'])
if __name__=='__main__':
 if sys.argv[1]=='child':sys.exit(child(*sys.argv[2:]))
 label,tests=sys.argv[1:];report,code=c.run(ROOT,str((BASE/(label+'-capture')).relative_to(ROOT)),inputs(),[sys.executable,'-B','acceptance/harness/wrapper_session.py','child',label,tests],3660 if tests=='FULL' else 960)
 print(report['status'],code);sys.exit(code)
