"""Complete P7 profile gates in an explicit fresh session; never starts a campaign."""
import argparse
import json
from pathlib import Path
import sys
import time
import change_session as c
import run_m0 as h

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--session',type=Path,required=True)
    parser.add_argument('--build',type=Path,required=True)
    parser.add_argument('--manifest',type=Path,required=True)
    parser.add_argument('--wait-build',action='store_true')
    args=parser.parse_args();base=args.session.resolve();build=args.build.resolve()
    assert base.is_relative_to(h.ROOT/'acceptance/runs') and (base/'protected-before.json').is_file()
    start=time.time()
    while not (build/'tests/receipt.json').exists() and args.wait_build and time.time()-start<4300:time.sleep(5)
    receipt=json.loads((build/'tests/receipt.json').read_text())
    assert receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted'],'UNFILTERED_FULL_JUNIT_MUST_PASS'
    assert not any(str(x).startswith('-Dtest=') for x in receipt['command']),'FILTERED_TESTS_NOT_FULL_GATE'
    expected=json.loads((build/'source-hashes.json').read_text())
    assert expected=={str(p.relative_to(h.ROOT/'finaltool')):h.sha(p) for p in (h.ROOT/'finaltool/src').rglob('*') if p.is_file()}
    out=base/'p7-gates';out.mkdir()
    names=[str(p.relative_to(h.ROOT)) for folder in ['finaltool/src','acceptance/harness','acceptance/profiles','acceptance/fixtures'] for p in (h.ROOT/folder).rglob('*') if p.is_file() and '__pycache__' not in p.parts]
    names+=['finaltool/pom.xml','JAVA_SEMANTICS_PROFILE.md',str(args.manifest.resolve().relative_to(h.ROOT))]
    checks=[]
    def step(label,argv,timeout=600,expected_exit=0):
        print('GATE_STEP',label,flush=True)
        report,code=c.run(h.ROOT,str((out/(label+'-capture')).relative_to(h.ROOT)),names,list(map(str,argv)),timeout)
        item=dict(label=label,exitCode=code,expectedExit=expected_exit,capture=report['status'],passed=code==expected_exit and report['status']=='CAPTURED',receipt=str(out/(label+'-capture/process/receipt.json')))
        checks.append(item);h.write(out/f'step-{len(checks):02}.json',item);print('GATE_RESULT',json.dumps(item),flush=True)
        return item['passed']
    def script(label,name,arguments,timeout=600,expected_exit=0):
        return step(label,[sys.executable,'-B',h.ROOT/'acceptance/harness'/name,*arguments],timeout,expected_exit)
    script('isolated-d110','nl_selected.py',['--build',build,'--manifest',h.ROOT/'acceptance/runs/experience-data-20261003-01/execution-manifest.json','--output',out/'isolated-d110','--ids','d110'],300)
    classes=out/'domain-classes';classes.mkdir()
    step('domain-compile',['javac','--release','11','-proc:none','-cp',classes,'-d',classes,*sorted((build/'build/src/main/java/jcat/domain').rglob('*.java'))])
    step('domain-scan',[sys.executable,'-B',h.ROOT/'skills/jcat-semantic-change/scripts/check_boundaries.py',build/'build/src/main/java/jcat/domain'])
    script('m2','run_checkpoint_regression.py',[build,out/'m2'],15000)
    script('rsa','run_checkpoint_profile.py',[build,out/'rsa'],10000)
    script('wrapper','run_wrapper_profile.py',[build,out/'wrapper'],10000)
    script('additive','run_experience_gate.py',[build,out/'additive'],4000)
    for label,phase,profile in [('matrix-validation',out/'m2/matrix',None),('supplement-validation',out/'m2/supplement',None),('rsa-validation',out/'rsa','reference-string-array-v1.json'),('wrapper-validation',out/'wrapper','wrapper-math-v1.json'),('additive-raw-validation',out/'additive','experience-small-v1.json')]:
        script(label,'checkpoint_validate.py',[phase,out/label,*([h.ROOT/'acceptance/profiles'/profile] if profile else [])],1600,1 if label=='additive-raw-validation' else 0)
    oracle=out/'independent-oracle';oracle.mkdir();oc=oracle/'classes';oc.mkdir()
    step('oracle-compile',['javac','--release','11','-proc:none','-d',oc,h.ROOT/'acceptance/fixtures/ExperienceSmall.java',h.ROOT/'acceptance/harness/ExperienceJava11Oracle.java'])
    # The disposition checker consumes the fresh original-Java receipt here.
    r=h.command(['java','-cp',oc,'ExperienceJava11Oracle'],h.ROOT,oracle/'runtime',60)
    h.write(oracle/'source-hashes.json',{n:h.sha(h.ROOT/n) for n in ['acceptance/fixtures/ExperienceSmall.java','acceptance/harness/ExperienceJava11Oracle.java']})
    assert r['exitCode']==0 and not r['timedOut']
    script('additive-dispositions','experience_constant_dispositions.py',[build,out/'additive',out/'additive-raw-validation',out/'additive-dispositions','--oracle',oracle],300)
    for label,name,argv,timeout in [
        ('primitive-producer-controls','test_m2_producer_bundle.py',[out/'m2/matrix/branch-constants-1',out/'primitive-producer-controls'],250),
        ('reference-exception-controls','test_producer_reference_exception.py',[out/'rsa/M3IntArray-make-BRANCH-1',out/'m2/matrix/branch-constants-1',out/'reference-exception-controls'],250),
        ('rsa-controls','checkpoint_controls.py',[out/'rsa/M3Checkpoint-byteMultiple-BRANCH-1',out/'rsa-controls'],800),
        ('wrapper-controls','checkpoint_controls.py',[out/'wrapper/M3WrapperMath-referenceTernary-BRANCH-1',out/'wrapper-controls'],800),
        ('cfg-controls','test_cfg_evidence.py',[out/'m2/matrix',out/'cfg-controls'],800),
        ('mcdc-controls','test_mcdc_evidence.py',[out/'m2/matrix',out/'mcdc-controls'],400),
        ('extractor-controls','test_experience_evidence.py',[out/'m2/matrix',out/'extractor-controls'],250),
        ('bounded-extractor','experience_bounded_gate.py',[build,out/'bounded-extractor'],400),
        ('wrapper-typed-controls','test_wrapper_replay_contract.py',[],120),
        ('bounded-source','checkpoint_bounded_oracle.py',[out/'bounded-source'],150),
        ('reference-array-codecs','checkpoint_graph_witness.py',[build,out/'reference-array-codecs'],200),
        ('wrapper-codecs','wrapper_graph_witness.py',[build,out/'wrapper-codecs'],200),
        ('reference-source-witness','checkpoint_reference_witness.py',[build,out/'reference-source-witness'],350),
        ('m2-source-witness','checkpoint_source_witness.py',[build,out/'m2-source-witness'],650),
        ('packet-controls','test_diagnostic_packet.py',[],120),
        ('witness-controls','test_goal_witness.py',[],120),
        ('diagnostic-controls','test_diagnostic_validator.py',[],120),
        ('replay-controls','test_replay_contract.py',[],120),
        ('counted-witness','nl_counted_witness.py',[build,out/'counted-witness'],400),
        ('counted-producer-validation','validate_producer_bundle.py',[out/'counted-witness',out/'counted-producer.json'],150),
        ('isolated-d110-repeat','nl_selected.py',['--build',build,'--manifest',h.ROOT/'acceptance/runs/experience-data-20261003-01/execution-manifest.json','--output',out/'isolated-d110-repeat','--ids','d110'],300),
        ('string-bound-controls','test_string_bound_evidence.py',[build/'raw-replays',out/'string-bound-controls'],180),
        ('scalar-parser-controls','test_nl_model_link_scalars.py',[],120),
    ]:script(label,name,argv,timeout)
    assert expected=={str(p.relative_to(h.ROOT/'finaltool')):h.sha(p) for p in (h.ROOT/'finaltool/src').rglob('*') if p.is_file()},'SOURCE_CHANGED_AFTER_FULL_BUILD'
    h.write(out/'summary.json',dict(status='SCOPED_PROFILE_GATES_PASS' if all(x['passed'] for x in checks) else 'BLOCKED',checks=checks,build=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),fullJUnitReceiptSha256=h.sha(build/'tests/receipt.json'),scopeLedgerSha256=h.sha(args.manifest.resolve()),campaign='NOT_STARTED_DGN_CONTEXT_BOUND_AND_D110_BLOCKERS',milestoneAcceptance='NOT_CLAIMED'))
    return int(not all(x['passed'] for x in checks))

if __name__=='__main__':sys.exit(main())
