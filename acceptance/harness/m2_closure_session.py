"""Fixed, repository-owned commands for the M2 closure work session."""
from pathlib import Path
import json
import shutil
import sys
import run_m0 as h
import change_session as capture

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT / 'acceptance/runs/m2-closure-20260927'
NATIVE = ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
TARGETS = ['corpus', 'spike-results', 'CORPUS_MANIFEST.md',
           'original-tool/core-engine/cfg/src', 'acceptance/runs/m2-casts-red',
           'acceptance/runs/m2-labels-full-profile-20260927',
           'acceptance/profiles/m2-a03-candidate-v3.json']

def inputs():
    return [str(p.relative_to(ROOT)) for p in sorted((ROOT/'finaltool/src').rglob('*')) if p.is_file()] + [
        'finaltool/pom.xml', 'FINAL_APPROVAL.md', 'acceptance/harness/m2_closure_session.py',
        'acceptance/M2_CLOSURE_CHANGE.md', 'acceptance/fixtures/UninitializedLocals.java',
        'acceptance/fixtures/NumericCompositions.java', 'acceptance/fixtures/DefiniteAssignment.java', *capture.TOOLS]

def focused(phase, tests):
    out=BASE/phase
    out.mkdir()
    shutil.copytree(ROOT/'finaltool/src',out/'build/src')
    shutil.copyfile(ROOT/'finaltool/pom.xml',out/'build/pom.xml')
    r=h.command(['mvn','-o','-q','-Dmaven.repo.local='+str(BASE/'dependency-cache'),
        '-f',out/'build/pom.xml','-Dtest='+tests,'-Djcat.native='+str(NATIVE),'test'],ROOT,out/'tests',240)
    return r['exitCode'] or int(r['timedOut'] or r['interrupted'])

if __name__ == '__main__':
    phase=sys.argv[1]
    if phase=='setup':
        h.write(BASE/'targets.json',TARGETS)
        for i,target in enumerate(TARGETS):
            r=h.command([sys.executable,'-B',h.EVIDENCE,'snapshot',ROOT/target,
                '--output',BASE/('before-'+str(i)+'.json')],ROOT,BASE/('snapshot-'+str(i)),120)
            assert r['exitCode']==0 and not r['timedOut']
        shutil.copytree(ROOT/'finaltool/src',BASE/'source-before')
        shutil.copyfile(ROOT/'finaltool/pom.xml',BASE/'pom-before.xml')
        h.write(BASE/'source-before.json',{str(p.relative_to(ROOT/'finaltool')):h.sha(p)
            for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()})
        h.command(['git','diff','--binary'],ROOT,BASE/'dirty-patch')
        h.command(['git','status','--short'],ROOT,BASE/'dirty-status')
        origin=ROOT/'acceptance/runs/m2-a03-cfg-decisions-20260927/dependency-cache'
        shutil.copytree(origin,BASE/'dependency-cache')
        before={str(p.relative_to(origin)):h.sha(p) for p in origin.rglob('*') if p.is_file()}
        assert before=={str(p.relative_to(BASE/'dependency-cache')):h.sha(p)
            for p in (BASE/'dependency-cache').rglob('*') if p.is_file()}
        h.write(BASE/'dependency-cache-before.json',before)
        print('BASELINE_CAPTURED')
    elif phase=='focused-child':
        sys.exit(focused(sys.argv[2],sys.argv[3]))
    elif phase in ('build','build-v2'):
        build_name='m2-closure-final-20260927' if phase=='build' else 'm2-closure-final-v2-20260927'
        args=[sys.executable,'-B','acceptance/harness/run_m2.py','acceptance/runs/'+build_name,
              '--build-only','--maven-repository',str(BASE/'dependency-cache')]
        declared=inputs()+['acceptance/harness/run_m2.py','acceptance/oracles/candidates.json',
            'acceptance/oracles/approval-v1.json','skills/jcat-semantic-change/scripts/check_boundaries.py',
            'skills/jcat-evidence-validation/scripts/evidence.py']
        report,code=capture.run(ROOT,str((BASE/(phase+'-capture')).relative_to(ROOT)),declared,args,900)
        print(report['status'],code)
        sys.exit(code)
    elif phase=='matrix':
        args=[sys.executable,'-B','acceptance/harness/run_m2_profile.py',
              'acceptance/runs/m2-closure-final-v2-20260927','acceptance/runs/m2-labels-full-profile-20260927',
              'acceptance/runs/m2-closure-full-profile-20260927','--workers','2']
        report,code=capture.run(ROOT,str((BASE/'matrix-capture').relative_to(ROOT)),
            inputs()+['acceptance/harness/run_m2_profile.py'],args,1800)
        print(report['status'],code)
        sys.exit(code)
    else:
        tests=sys.argv[2]
        report,code=capture.run(ROOT,str((BASE/(phase+'-capture')).relative_to(ROOT)),inputs(),
            [sys.executable,'-B','acceptance/harness/m2_closure_session.py','focused-child',phase,tests],300)
        print(report['status'],code)
        sys.exit(code)
