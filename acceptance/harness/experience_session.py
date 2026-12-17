"""Exclusive local benchmark change session; never invokes legacy runners."""
from pathlib import Path
import json, os, shutil, subprocess, sys
import run_m0 as h
import change_session as c

ROOT = h.ROOT
BASE = ROOT / 'acceptance/runs/experience-data-20261003-01'
PRIOR = ROOT / 'acceptance/runs/checkpoint-wbm-20261003-01'
NATIVE = ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
PROTECTED = ['corpus', 'spike-results', 'CORPUS_MANIFEST.md', 'original-tool',
             'references/cache', 'acceptance/runs', 'acceptance/bundles', 'acceptance/reviews']

def inventory():
    result = {}
    for name in PROTECTED:
        root = ROOT / name
        if not root.exists():
            raise RuntimeError('MISSING_PROTECTED_ROOT: ' + name)
        files = [root] if root.is_file() else root.rglob('*')
        for p in files:
            if p == BASE or BASE in p.parents:
                continue
            if p.is_symlink():
                raise RuntimeError('SYMLINK_PROTECTED: ' + str(p))
            if p.is_file():
                result[str(p.relative_to(ROOT))] = h.sha(p)
    return dict(sorted(result.items()))

def inputs():
    return sorted({str(p.relative_to(ROOT)) for name in ['finaltool/src', 'acceptance/harness',
                   'acceptance/profiles', 'acceptance/fixtures'] for p in (ROOT/name).rglob('*')
                   if p.is_file() and '__pycache__' not in p.parts} | {'finaltool/pom.xml', 'JAVA_SEMANTICS_PROFILE.md'})

def initialize():
    BASE.mkdir()
    for name, argv in [('dirty-status', ['git', 'status', '--short', '--untracked-files=all']),
                       ('dirty-diff', ['git', 'diff', '--binary']), ('head', ['git', 'rev-parse', 'HEAD'])]:
        h.command(argv, ROOT, BASE/name)
    h.write(BASE/'protected-before.json', inventory())
    shutil.copytree(ROOT/'original-tool/experienceData', BASE/'data-copy')
    shutil.copytree(ROOT/'finaltool/src', BASE/'source-before/src')
    shutil.copyfile(ROOT/'finaltool/pom.xml', BASE/'source-before/pom.xml')
    h.write(BASE/'source-before.json', {str(p.relative_to(ROOT/'finaltool')):h.sha(p)
            for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()})
    # Existing pinned cache is read-only until a product build requires a copy.
    h.write(BASE/'session.json', dict(schemaVersion=1, sessionId=BASE.name,
            scope='LOCAL_BENCHMARK_COPIES_ONLY', priorBuild=str(PRIOR/'final-full-v3'),
            bounds=dict(stringUtf16=16, containerLength=8, loop=3, depth=3, paths=100,
                        queryMs=5000, jobMs=60000, seed=0), protectedRoots=PROTECTED))
    c.documents(ROOT, str((BASE/'docs-start').relative_to(ROOT)))
    print('INITIALIZED', BASE, flush=True)

def verify():
    before=json.loads((BASE/'protected-before.json').read_text()); after=inventory()
    h.write(BASE/'protected-after.json',after)
    delta=dict(changed=[p for p in before.keys() & after.keys() if before[p]!=after[p]],
               missing=sorted(before.keys()-after.keys()), added=sorted(after.keys()-before.keys()))
    h.write(BASE/'preservation.json',dict(status='UNCHANGED' if not any(delta.values()) else 'VIOLATION',
                beforeCount=len(before),afterCount=len(after),**delta))
    print('PRESERVATION', len(before), delta, flush=True)

def survey():
    assert (BASE/'protected-before.json').is_file()
    phase=BASE/'survey';phase.mkdir()
    build=PRIOR/'final-full-v3'
    cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
    classes=phase/'classes';classes.mkdir()
    receipt=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,
                       ROOT/'acceptance/harness/ExperienceInventory.java'],ROOT,phase/'compile',60)
    if receipt['exitCode']:return receipt['exitCode']
    for group in sorted((BASE/'data-copy').iterdir()):
        source=group/'java'
        if source.is_dir():
            r=h.command(['java','-cp',str(classes)+os.pathsep+cp,'jcat.frontend.ExperienceInventory',
                         BASE/'data-copy',source,phase/group.name],ROOT,phase/('capture-'+group.name),120)
            if r['exitCode']:return r['exitCode']
            print('SURVEY',group.name,flush=True)
    return 0

def child(label, tests):
    out=BASE/label;out.mkdir();build=out/'build'
    shutil.copytree(ROOT/'finaltool/src', build/'src');shutil.copyfile(ROOT/'finaltool/pom.xml',build/'pom.xml')
    raw=out/'raw-replays';raw.mkdir()
    argv=['mvn','-o','-f',str(build/'pom.xml'),'-Dmaven.repo.local='+str(BASE/'dependency-cache'),
          '-Djcat.corpus='+str(ROOT/'corpus'),'-Djcat.native='+str(NATIVE),'-Djcat.checkpoint.evidence='+str(raw)]
    if tests!='FULL':argv+=['-Dtest='+tests]
    argv+=['test','dependency:build-classpath','-Dmdep.outputFile='+str(out/'classpath.txt')]
    receipt=h.command(argv,ROOT,out/'tests',3600 if tests=='FULL' else 900)
    h.write(out/'source-hashes.json',{str(p.relative_to(build)):h.sha(p) for p in (build/'src').rglob('*') if p.is_file()})
    return receipt['exitCode'] or int(receipt['timedOut'] or receipt['interrupted'])

if __name__=='__main__':
    action=sys.argv[1]
    if action=='init': initialize()
    elif action=='verify': verify()
    elif action=='survey':sys.exit(survey())
    elif action=='child':sys.exit(child(*sys.argv[2:]))
    else:
        label,tests=sys.argv[1:]
        if not (BASE/'dependency-cache').exists():shutil.copytree(PRIOR/'dependency-cache',BASE/'dependency-cache')
        report,code=c.run(ROOT,str((BASE/(label+'-capture')).relative_to(ROOT)),inputs(),
                    [sys.executable,'-B',str(Path(__file__)), 'child',label,tests],3660 if tests=='FULL' else 960)
        print(report['status'],code);sys.exit(code)
