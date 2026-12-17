"""Freeze then perform one serial BRANCH/MCDC attempt per selected declaration.

No mutation/retry of frozen engine, data, oracle, mock or selectors is provided.
Read-only audits live outside sealed producer outputs.
"""
from pathlib import Path
from collections import Counter
import hashlib,json,os,shutil,sys,time
import run_m0 as h
import validate_cfg_run as cfg
import validate_arithmetic_trace as arithmetic
import validate_producer_bundle as producer
from experience_session import BASE,ROOT,NATIVE
from experience_matrix_finalize import assemble

GATE=BASE/'final-gate-eligible-summary.json'

CHECKERS=['acceptance/harness/experience_evaluate.py','acceptance/harness/experience_session.py','acceptance/harness/ExperienceFreeze.java',
 'acceptance/harness/ExperienceInventory.java','acceptance/harness/validate_cfg_run.py',
 'acceptance/harness/validate_stage_reports.py','acceptance/harness/validate_arithmetic_trace.py',
 'acceptance/harness/validate_producer_bundle.py','acceptance/harness/validate_replay_contract.py',
 'acceptance/harness/validate_diagnostic.py','acceptance/harness/run_m0.py',
 'acceptance/harness/test_experience_evidence.py','acceptance/harness/test_experience_bounded.py']

def percentage(n,d):
    assert isinstance(n,int) and isinstance(d,int) and 0<=n<=d
    return 'N/A' if d==0 else f'{100*n/d:.2f}%'

def audit(folder,expected,mode,receipt,auditdir,stage_check=True):
    errors=[];checks={};report=None;value=None
    try:
        report=producer.read(folder/'run-status.json')
        if receipt['exitCode'] or receipt['timedOut'] or receipt['interrupted']:errors.append('PROCESS_ATTEMPT_FAILED')
        queries=Counter(q['status'] for q in report['queries'])
        if queries['UNKNOWN'] or queries['ERROR']:errors.append('SOLVER_UNKNOWN_OR_ERROR')
        if report['stages']['process']!='PASS':errors.append('PROCESS_'+report['stages']['process'])
        if report['inputs']:
            if report['stages']['materialization']!='PASS' or report['stages']['driver']!='PASS':errors.append('NO_COMPLETE_TYPED_REPLAY')
        elif report.get('boundedPaths') and report.get('coverage',{}).get('bounded') and all(report['stages'][s]=='NOT_RUN' for s in ['materialization','driver','oracle']):
            checks['replay']='NOT_RUN_BOUNDED_ONLY;NO_COMPLETED_INPUT_OR_ORACLE_PASS'
        else:errors.append('NO_COMPLETE_TYPED_REPLAY')
        producer.check(folder);checks['producer']='CONSISTENT_NOT_CERTIFIED'
        if stage_check:
            r=h.command([sys.executable,'-B',ROOT/'acceptance/harness/validate_stage_reports.py',folder,auditdir/'stage.json'],ROOT,auditdir/'stage-command',60)
            assert r['exitCode']==0 and not r['timedOut'],'STAGE_CHECK_FAILED'
            checks['stage']='CONSISTENT_NOT_CERTIFIED'
        result=cfg.validate(folder);checks['cfg']=result
        checks['evaluation']=arithmetic.check(folder)
        if 'canonicalSha256' in expected:assert h.sha(Path(expected['canonicalPath']))==expected['canonicalSha256'],'FROZEN_CANONICAL_CHANGED'
        assert (folder/f'cfg-{mode}.txt').read_bytes()==Path(expected['canonicalPath']).read_bytes(),'FROZEN_CFG_DENOMINATOR_CHANGED'
        edges={line.split('\t')[0]:line.split('\t')[1] for line in (folder/'cfg-goals.txt').read_text().splitlines() if '\t' in line}
        assert set(edges)==set(expected['edgeGoalIds']),'FROZEN_EDGE_GOALS_CHANGED'
        rows=[line.split('\t') for line in (folder/'mcdc-witnesses.txt').read_text().splitlines()[2:]] if mode=='MCDC' else []
        if mode=='MCDC':assert {r[1]+'\t'+r[2] for r in rows}==set(expected['conditionGoalIds']),'FROZEN_MCDC_GOALS_CHANGED'
        n=sum(v=='WITNESSED' for v in edges.values()) if mode=='BRANCH' else sum(r[0]=='WITNESS' for r in rows)
        d=len(edges) if mode=='BRANCH' else len(rows)
        if not errors:value=percentage(n,d)
        checks['goalCounts']=dict(numerator=n,denominator=d,edgeGoalIds=sorted(edges),conditionGoalIds=expected['conditionGoalIds'])
    except Exception as e:
        errors.append('EVIDENCE_ERROR: '+repr(e));queries=Counter(q['status'] for q in report.get('queries',[])) if report else Counter()
    return dict(mode=mode,display=value,status='ERROR' if errors else 'OBSERVED_BOUNDED_COVERAGE',errors=list(dict.fromkeys(errors)),
        stages=report.get('stages') if report else None,solverStatuses={x:queries[x] for x in ['SAT','UNSAT','UNKNOWN','ERROR']},
        bounded=bool(report and report.get('coverage',{}).get('bounded')),rawOracle=report.get('stages',{}).get('oracle') if report else None,
        checks=checks,rawEvidence=str(folder.relative_to(ROOT)),receipt=receipt)

def freeze(build):
    assert not (BASE/'execution-manifest.json').exists(),'ALREADY_FROZEN'
    gate=json.loads(GATE.read_text());assert gate['status']=='PASS' and gate['build']==str(build),'COMPLETE_EXACT_BUILD_GATES_REQUIRED'
    identity=json.loads((build/'tests/receipt.json').read_text());assert not identity['exitCode'] and not identity['timedOut'] and not identity['interrupted']
    assert not any(str(x).startswith('-Dtest=') for x in identity['command']),'UNFILTERED_FULL_TESTS_REQUIRED'
    expected=json.loads((build/'source-hashes.json').read_text());assert expected=={str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
    matrix=json.loads((BASE/'capability-matrix-v1.json').read_text());prep=BASE/'freeze-preparation';prep.mkdir()
    classes=prep/'scanner-classes';classes.mkdir();cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
    r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,ROOT/'acceptance/harness/ExperienceInventory.java',ROOT/'acceptance/harness/ExperienceFreeze.java'],ROOT,prep/'scanner-compile',60);assert r['exitCode']==0
    declarations=[]
    for number,row in enumerate(matrix['declarations']):
        entry=dict(declarationId=row['declarationId'],file=row['file'],group=row['group'],selector=row.get('selector'),
            sourceSha256=row['sourceSha256'],disposition=row['disposition'],reasons=row['reasons'],modes={})
        if entry['disposition'] in ['RUN_CANDIDATE','ADAPT_SMALL']:
            name=f'd{number:03d}';folder=prep/name;folder.mkdir();project=folder/'project'
            dest=project/row['file'];dest.parent.mkdir(parents=True);shutil.copyfile(BASE/'data-copy'/row['file'],dest)
            assert h.sha(dest)==row['sourceSha256']
            source=project/row['group']/'java';plan=folder/'static-plan'
            r=h.command(['java','-cp',str(classes)+os.pathsep+cp,'jcat.frontend.ExperienceFreeze',project,source,row['selector'],plan],ROOT,folder/'static-plan-command',120)
            if r['exitCode'] or r['timedOut']:
                entry.update(disposition='SKIP_HARD',reasons=['STATIC_FINAL_BUILD_PLAN_UNSUPPORTED; '+(folder/'static-plan-command/stderr.txt').read_text()[:800]])
            else:
                compileclasses=folder/'compile-classes';compileclasses.mkdir()
                r=h.command(['javac','--release','11','-proc:none','-d',compileclasses,*sorted(source.rglob('*.java'))],ROOT,folder/'source-compile',60)
                if r['exitCode'] or r['timedOut']:entry.update(disposition='INPUT_ERROR',reasons=['REQUIRED_SOURCE_CLOSURE_COMPILE_FAILED; raw source-compile receipt retained'])
                else:
                    entry.update(disposition='RUN',id=name,project=str(project),sourceRoot=str(source),compileFiles={row['file']:row['sourceSha256']})
                    for mode,data in json.loads((plan/'plan.json').read_text())['modes'].items():entry['modes'][mode]=dict(**data,canonicalPath=str(plan/f'cfg-{mode}.txt'),canonicalSha256=h.sha(plan/f'cfg-{mode}.txt'))
        declarations.append(entry)
        if number%25==0:print('FREEZE_STATIC_DECLARATIONS',number+1,'/',len(matrix['declarations']),flush=True)
    frozen=BASE/'frozen-engine';frozen.mkdir();shutil.copytree(build/'build/target/classes',frozen/'classes')
    dependencies=[]
    for i,p in enumerate((build/'classpath.txt').read_text().strip().split(os.pathsep)):
        original=Path(p);dest=frozen/f'dependency-{i}.jar';shutil.copyfile(original,dest);assert h.sha(dest)==h.sha(original);dependencies.append(str(dest))
    cp=str(frozen/'classes')+os.pathsep+os.pathsep.join(dependencies)
    finalMatrix=assemble(matrix,declarations,build)
    h.write(BASE/'capability-matrix-v2.json',finalMatrix)
    manifest=dict(schemaVersion=1,revision='experience-execution-v1',freezeEpoch=time.time(),scope='LOCAL_BENCHMARK_COPIES_ONLY',
        bounds=json.loads((BASE/'session.json').read_text())['bounds'],eligibleBuild=str(build),fullTestReceiptSha256=h.sha(build/'tests/receipt.json'),
        sourceInventory=expected,sourceInventorySha256=h.sha(build/'source-hashes.json'),classpath=cp,native=str(NATIVE),mockRules=[],
        executables={name:dict(path=str(Path(shutil.which(name)).resolve()),sha256=h.sha(Path(shutil.which(name)).resolve())) for name in ['java','javac']},
        engineFiles={str(p):h.sha(p) for p in frozen.rglob('*') if p.is_file()},checkerHashes={str(p.relative_to(ROOT)):h.sha(p) for p in (ROOT/'acceptance/harness').rglob('*') if p.is_file() and '__pycache__' not in p.parts},
        toolchainHashes=json.loads((BASE/'final-boundaries/toolchain-hashes.json').read_text()),
        configHashes={p:h.sha(ROOT/p) for p in ['finaltool/pom.xml','JAVA_SEMANTICS_PROFILE.md']},
        gateSummaryPath=str(GATE),gateSummarySha256=h.sha(GATE),supplementalAuditHashes=finalMatrix['supplementalAuditHashes'],
        profileHashes={str(p.relative_to(ROOT)):h.sha(p) for p in (ROOT/'acceptance/profiles').glob('*.json')},
        independentOracleHashes={str(p):h.sha(p) for p in [BASE/'independent-oracle/runtime/stdout.txt',BASE/'small-change-review.json',BASE/'scope-test-delta-review.json',ROOT/'acceptance/harness/ExperienceJava11Oracle.java']},
        denominatorPolicy='All frozen source-mapped CFG TRUE/FALSE/CASE/DEFAULT edge goals for BRANCH; MASKING_SHORT_CIRCUIT condition goal pairs for MCDC; zero N/A; missing/corrupt ERROR; bounds never remove goals',
        capabilityMatrixSha256=h.sha(BASE/'capability-matrix-v2.json'),initialCapabilityMatrixSha256=h.sha(BASE/'capability-matrix-v1.json'),declarations=declarations,
        summary=dict(javaFiles=141,declarations=len(declarations),dispositions=dict(Counter(d['disposition'] for d in declarations))))
    h.write(BASE/'execution-manifest.json',manifest)
    (BASE/'execution-manifest.sha256').write_text(h.sha(BASE/'execution-manifest.json')+'\n')
    print('FROZEN',json.dumps(manifest['summary']),flush=True)

def evaluate():
    manifest=producer.read(BASE/'execution-manifest.json')
    assert h.sha(BASE/'execution-manifest.json')==(BASE/'execution-manifest.sha256').read_text().strip()
    for p,sha in manifest['engineFiles'].items():assert h.sha(Path(p))==sha,'FROZEN_ENGINE_CHANGED'
    for p,sha in manifest['checkerHashes'].items():assert h.sha(ROOT/p)==sha,'FROZEN_CHECKER_CHANGED'
    for key in ['toolchainHashes','independentOracleHashes']:
        for p,sha in manifest[key].items():assert h.sha(Path(p))==sha,'FROZEN_IDENTITY_CHANGED: '+p
    for key in ['profileHashes','configHashes']:
        for p,sha in manifest[key].items():assert h.sha(ROOT/p)==sha,'FROZEN_CONFIG_CHANGED: '+p
    assert h.sha(BASE/'capability-matrix-v2.json')==manifest['capabilityMatrixSha256']
    assert h.sha(Path(manifest['gateSummaryPath']))==manifest['gateSummarySha256']
    for p,sha in manifest['supplementalAuditHashes'].items():assert h.sha(Path(p))==sha,'FROZEN_AUDIT_CHANGED'
    for name,record in manifest['executables'].items():
        actual=Path(shutil.which(name)).resolve();assert str(actual)==record['path'] and h.sha(actual)==record['sha256'],'EXECUTABLE_IDENTITY_CHANGED'
    out=BASE/'evaluation';out.mkdir();results=[];declarations=[]
    for entry in manifest['declarations']:
        declaration=dict(declarationId=entry['declarationId'],selector=entry['selector'],file=entry['file'],group=entry['group'],disposition=entry['disposition'],reasons=entry['reasons'],attempts=[])
        if entry['disposition']=='RUN':
            for mode in ['BRANCH','MCDC']:
                attempt=out/(entry['id']+'-'+mode);attempt.mkdir();project=attempt/'project'
                shutil.copytree(entry['project'],project);source=project/Path(entry['sourceRoot']).relative_to(entry['project'])
                for p,sha in entry['compileFiles'].items():assert h.sha(project/p)==sha,'FROZEN_SOURCE_CHANGED'
                receipt=h.command([manifest['executables']['java']['path'],'-cp',manifest['classpath'],'jcat.cli.PrimitiveCheck',project,source,entry['selector'],attempt/'output',manifest['native'],mode],ROOT,attempt/'process',100)
                auditdir=attempt/'audit';auditdir.mkdir();result=audit(attempt/'output',entry['modes'][mode],mode,receipt,auditdir)
                result.update(declarationId=entry['declarationId'],selector=entry['selector'],file=entry['file'],group=entry['group'],attemptId=attempt.name)
                h.write(auditdir/'result.json',result);results.append(result);declaration['attempts'].append(str((auditdir/'result.json').relative_to(ROOT)))
                with (out/'attempts.jsonl').open('a') as stream:stream.write(json.dumps(result,ensure_ascii=False)+'\n')
                print(json.dumps(dict(completed=len(results),selector=entry['selector'],mode=mode,status=result['status'],coverage=result['display']),ensure_ascii=False),flush=True)
        declarations.append(declaration)
    assert len(results)==2*sum(e['disposition']=='RUN' for e in manifest['declarations'])
    assert len({(r['declarationId'],r['mode']) for r in results})==len(results),'DUPLICATE_FINAL_ATTEMPT'
    h.write(out/'summary.json',dict(schemaVersion=1,executionManifestSha256=h.sha(BASE/'execution-manifest.json'),attempts=results,declarations=declarations,
        allDeclarationsDisposed=True,completedEpoch=time.time(),attemptCounts=dict(Counter(r['status'] for r in results)),solverStatuses={s:sum(r['solverStatuses'][s] for r in results) for s in ['SAT','UNSAT','UNKNOWN','ERROR']},
        policy='EXACTLY_ONE_ATTEMPT_EACH_RUN_METHOD_MODE;NO_RETRIES_OR_REPAIRS_AFTER_FREEZE;RAW_ORACLE_PARTIAL_UNCHANGED'))

if __name__=='__main__':
    if sys.argv[1]=='freeze':freeze(Path(sys.argv[2]).resolve())
    elif sys.argv[1]=='evaluate':evaluate()
    else:raise ValueError('Unknown action')
