"""Fresh build/test and CLI corpus replays, with protected evidence checks."""
import argparse
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

root=h.ROOT
parser=argparse.ArgumentParser()
parser.add_argument('output')
parser.add_argument('--maven-repository',type=Path)
parser.add_argument('--build-only',action='store_true',
                    help='Run the full tests/boundary checks without starting the CLI matrix')
args=parser.parse_args()
out=(root/args.output).resolve()
maven_repository=[] if args.maven_repository is None else ['-Dmaven.repo.local='+str(args.maven_repository.resolve())]
if out.parent!=root/'acceptance/runs':raise ValueError('Use a new direct child of acceptance/runs')
out.mkdir(); build=out/'build';build.mkdir()
approval=json.loads((root/'acceptance/oracles/approval-v1.json').read_text())
if approval['oracleSha256']!=h.sha(root/'acceptance/oracles/candidates.json'):raise ValueError('Oracle changed')
shutil.copyfile(root/'acceptance/oracles/approval-v1.json',out/'approval.json')
shutil.copytree(root/'finaltool/src',build/'src');shutil.copyfile(root/'finaltool/pom.xml',build/'pom.xml')
native=root/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
checks=[]
def run(label,args,timeout=180):
    receipt=h.command(args,root,out/label,timeout)
    checks.append(dict(label=label,exitCode=receipt['exitCode']))
    return receipt['exitCode']==0

protected=[('corpus','corpus'),('spike-results','spike'),
           ('CORPUS_MANIFEST.md','manifest'),('original-tool/core-engine/cfg/src','legacy')]
baseline=out/'baseline'
baseline.mkdir()
for target,snapshot in protected:
    if not run('snapshot-'+snapshot,[sys.executable,'-B',h.EVIDENCE,'snapshot',root/target,
                              '--output',baseline/(snapshot+'.json')]):
        raise RuntimeError('Cannot preserve baseline; no build/engine run started')

try:
    run('java',['java','-version']);run('maven',['mvn','-version']);run('git-diff',['git','diff','--binary'])
    cpfile=out/'classpath.txt'
    passed=run('tests',['mvn','-o',*maven_repository,'-f',build/'pom.xml','test','dependency:build-classpath','-Dmdep.outputFile='+str(cpfile),
                       '-Djcat.corpus='+str(root/'corpus'),'-Djcat.native='+str(native)],600)
    if passed:
        h.write(out/'dependency-hashes.json',{str(p):h.sha(p) for p in [Path(x) for x in cpfile.read_text().strip().split(':')]+[native/'libz3.dylib',native/'libz3java.dylib']})
    if (build/'target/surefire-reports').exists():shutil.copytree(build/'target/surefire-reports',out/'surefire-reports')
    classes=out/'domain-classes';classes.mkdir()
    run('domain-compile',['javac','--release','11','-proc:none','-cp',classes,'-d',classes,*sorted((build/'src/main/java/jcat/domain').rglob('*.java'))])
    run('domain-scan',[sys.executable,'-B',root/'skills/jcat-semantic-change/scripts/check_boundaries.py',build/'src/main/java/jcat/domain'])
    if passed and not args.build_only:
        cp=str(build/'target/classes')+':'+cpfile.read_text().strip()
        cases=json.loads((root/'acceptance/oracles/candidates.json').read_text())['cases']
        signatures={'primitive-basic':'PrimitiveBasic#classify(IZ)I','primitive-overflow':'PrimitiveOverflow#overflow(I)I',
                    'logical-assignment':'LogicalAssignment#check(II)Z','ternary-return':'TernaryReturn#choose(I)I'}
        for case in cases:
            if case['id'] not in signatures:continue
            prepared=out/('fixture-'+case['id']);prepared.mkdir();source,_=h.source_copy(case,prepared)
            for repeat in [1,2]:
                target=out/(case['id']+'-'+str(repeat))
                run('cli-'+case['id']+'-'+str(repeat),['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared/'project',source,
                        signatures[case['id']],target,native],90)
        # Derived numeric tests do not modify the pinned M0 oracle catalog or
        # pretend to carry a separate user approval for each new fixture.
        prepared=out/'fixture-narrowing'; source=prepared/'src/main/java';source.mkdir(parents=True)
        shutil.copyfile(root/'acceptance/fixtures/NarrowingExpressions.java',source/'NarrowingExpressions.java')
        h.write(prepared/'source-inventory.json',{'NarrowingExpressions.java':h.sha(source/'NarrowingExpressions.java')})
        for method in ['byteBranch','shortBranch','charBranch','effects']:
            for repeat in [1,2]:
                name='narrow-'+method+'-'+str(repeat)
                run('cli-'+name,['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared,source,
                    'NarrowingExpressions#'+method+'(I)I',out/name,native],90)
        prepared=out/'fixture-storage'; source=prepared/'src/main/java';source.mkdir(parents=True)
        shutil.copyfile(root/'acceptance/fixtures/NarrowStorage.java',source/'NarrowStorage.java')
        h.write(prepared/'source-inventory.json',{'NarrowStorage.java':h.sha(source/'NarrowStorage.java')})
        for method,descriptor in [('byteStep','(B)B'),('byteBranch','(B)I'),('shortStep','(S)S'),('charStep','(C)C'),('locals','(I)I'),('guarded','(SC)C')]:
            for repeat in [1,2]:
                name='storage-'+method+'-'+str(repeat)
                run('cli-'+name,['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared,source,
                    'NarrowStorage#'+method+descriptor,out/name,native],90)
        prepared=out/'fixture-long'; source=prepared/'src/main/java';source.mkdir(parents=True)
        shutil.copyfile(root/'acceptance/fixtures/LongExpressions.java',source/'LongExpressions.java')
        h.write(prepared/'source-inventory.json',{'LongExpressions.java':h.sha(source/'LongExpressions.java')})
        for method,descriptor in [('overflow','(J)Z'),('mixed','(IJ)J'),('division','(J)J'),('shift','(JI)J'),('narrowing','(J)I'),('conditional','(IJ)J')]:
            for repeat in [1,2]:
                name='long-'+method+'-'+str(repeat)
                run('cli-'+name,['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared,source,
                    'LongExpressions#'+method+descriptor,out/name,native],90)
        prepared=out/'fixture-branches'; source=prepared/'src/main/java';source.mkdir(parents=True)
        shutil.copyfile(root/'acceptance/fixtures/BranchControls.java',source/'BranchControls.java')
        h.write(prepared/'source-inventory.json',{'BranchControls.java':h.sha(source/'BranchControls.java')})
        for method in ['effects','sameOutput','constants','nested']:
            for repeat in [1,2]:
                name='branch-'+method+'-'+str(repeat)
                run('cli-'+name,['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared,source,
                    'BranchControls#'+method+'(I)I',out/name,native],90)
        prepared=out/'fixture-cfg';source=prepared/'src/main/java';source.mkdir(parents=True)
        shutil.copyfile(root/'acceptance/fixtures/CfgControls.java',source/'CfgControls.java')
        h.write(prepared/'source-inventory.json',{'CfgControls.java':h.sha(source/'CfgControls.java')})
        for mode in ['BRANCH','MCDC']:
            for method in ['defaults','fallThrough','grouped','noDefault','shortCircuit','sameOutput','mcdcPair','nested','selectorException',
                           'whileFlow','doFlow','forFlow','labeledLoop','labeledBlock']:
                for repeat in [1,2]:
                    name='cfg-'+mode+'-'+method+'-'+str(repeat)
                    run('cli-'+name,['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared,source,
                        'CfgControls#'+method+'(I)I',out/name,native,mode],90)
        for fixture,prefix,methods in [
            ('NestedEvaluationOrder','nested',['returnedAssignment','compoundAssignment','promotion','divisionOrder','narrowing','returnedCompound']),
            ('BoundedQueue','queue',['value','exception']),
            ('ConditionConsumers','condition',['ifLeaf','whileCondition','doCondition','forCondition','selector','conditionException',
                                               'incompleteDecision','ternaryCondition','logicalNegation','nestedLogical'])]:
            prepared=out/('fixture-'+prefix);source=prepared/'src/main/java';source.mkdir(parents=True)
            shutil.copyfile(root/'acceptance/fixtures'/str(fixture+'.java'),source/str(fixture+'.java'))
            h.write(prepared/'source-inventory.json',{fixture+'.java':h.sha(source/str(fixture+'.java'))})
            for mode in ['BRANCH','MCDC']:
                for method in methods:
                    for repeat in [1,2]:
                        name=prefix+'-'+mode+'-'+method+'-'+str(repeat)
                        run('cli-'+name,['java','-cp',cp,'jcat.cli.PrimitiveCheck',prepared,source,
                            fixture+'#'+method+'(I)I',out/name,native,mode],90)
finally:
    for target,snapshot in protected:
        run('preserve-'+snapshot,[sys.executable,'-B',h.EVIDENCE,'verify',root/target,baseline/(snapshot+'.json')])
    h.write(out/'source-hashes.json',{str(p.relative_to(build)):h.sha(p) for p in sorted((build/'src').rglob('*')) if p.is_file()})
    h.write(out/'summary.json',dict(checks=checks,harnessSha256=h.sha(Path(__file__)),
                                 executionScope='BUILD_ONLY' if args.build_only else 'FULL_PROFILE',fullM2='INCOMPLETE'))
print(json.dumps(checks,indent=2))
sys.exit(0 if all(c['exitCode']==0 for c in checks) else 1)
