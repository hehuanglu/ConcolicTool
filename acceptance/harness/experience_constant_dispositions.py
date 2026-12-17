"""Add exact reviewed Java-source arguments; keep raw profile red and goals intact."""
from pathlib import Path
import argparse,copy,json,os,sys
import run_m0 as h
from experience_session import ROOT,BASE

def classify(proof,rows,source_hash,expected_hash,oracle_pass,query_counts):
    assert oracle_pass and source_hash==expected_hash,'SOURCE_OR_INDEPENDENT_ORACLE_IDENTITY'
    assert not query_counts['UNKNOWN'] and not query_counts['ERROR'],'UNKNOWN_ERROR_NOT_SOURCE_PROOF'
    assert proof['selector']=='ExperienceSmall#constantKinds()J' and proof['resolved'] and proof['staticFinal']
    assert proof['constantOwner']=='ConstantValues' and proof['constantName']=='FLAG' and proof['constantType']=='boolean'
    assert proof['constantValue'] is True and proof['qualification']=='TYPE' and proof['constantBindingId'],'EXACT_TRUE_BINDING'
    node=proof['expressionNodeId'];allowed={
        ('ExperienceSmall-constantKinds-BRANCH','EDGE',node+'/cfg/BRANCH/ternary-condition/edge/FALSE/1'),
        ('ExperienceSmall-constantKinds-MCDC','EDGE',node+'/cfg/MCDC/ternary-condition/edge/FALSE/1'),
        ('ExperienceSmall-constantKinds-MCDC','MCDC',node+'/expression-decision|'+node+'/cfg/MCDC/ternary-condition')}
    unresolved=[r for r in rows if r['disposition']=='UNRESOLVED_MISSING_WITNESS']
    assert len(unresolved)==3 and {(r['case'],r['kind'],r['goal']) for r in unresolved}==allowed,'EXACT_SOURCE_GOALS_ONLY'
    return [dict(r,disposition='REVIEWED_JAVA11_EXACT_CONSTANT_TRUE_SOURCE_ARGUMENT',
        authority='JLS11_4.12.4_15.25_15.28_12.4.1',bindingId=proof['constantBindingId'],
        policy='RAW_PARTIAL_AND_NOT_WITNESSED_GOALS_RETAINED;NOT_ENGINE_INFEASIBILITY_PROOF') for r in unresolved]

def main():
    parser=argparse.ArgumentParser()
    for name in ['build','phase','validation','output']:parser.add_argument(name,type=Path)
    parser.add_argument('--oracle',type=Path,default=BASE/'independent-oracle')
    args=parser.parse_args()
    build,phase,validation,out=[p.resolve() for p in [args.build,args.phase,args.validation,args.output]];out.mkdir()
    oracle_folder=args.oracle.resolve()
    summary=json.loads((validation/'summary.json').read_text())
    assert all(c['exitCode']==(1 if c['label']=='profile' else 0) and not c.get('timedOut') for c in summary['checks'])
    assert summary['validatorHashes']=={name:h.sha(ROOT/'acceptance/harness'/name) for name in summary['validatorHashes']}
    profile=ROOT/'acceptance/profiles/experience-small-v1.json';data=json.loads(profile.read_text())
    report=json.loads((validation/'profile.json').read_text());identity=json.loads((phase/'identity.json').read_text())
    assert report['profileSha256']==identity['profileSha256']==h.sha(profile) and report['runs']==32 and identity['eligibleForFinalGate']
    assert identity['build']==str(build) and identity['sourceInventorySha256']==h.sha(build/'source-hashes.json')
    cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip();classes=out/'classes'
    receipt=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,
        ROOT/'acceptance/harness/ExperienceInventory.java',ROOT/'acceptance/harness/ExperienceConstantGoalProof.java'],ROOT,out/'compile',60)
    assert not receipt['exitCode'] and not receipt['timedOut']
    receipt=h.command(['java','-cp',str(classes)+os.pathsep+cp,'jcat.frontend.ExperienceConstantGoalProof',
        phase/'project',phase/'project/src/main/java',out/'binding-proof'],ROOT,out/'bindings',60)
    assert not receipt['exitCode'] and not receipt['timedOut']
    proof=json.loads((out/'binding-proof/proof.json').read_text());source_hash=h.sha(phase/'project'/proof['file'])
    expected_hash=data['cases'][0]['fixtureSha256'];assert source_hash==h.sha(ROOT/data['cases'][0]['fixture'])
    oracle=json.loads((oracle_folder/'runtime/receipt.json').read_text());oracle_pass=not oracle['exitCode'] and not oracle['timedOut'] and not oracle['interrupted']
    assert (oracle_folder/'runtime/stdout.txt').read_text().strip()=='INDEPENDENT_JAVA11_CONSTANT_EMPTY_SUBSTRING_ORDER_IDENTITY_ORACLE_PASS'
    rows=classify(proof,report['goalDispositions'],source_hash,expected_hash,oracle_pass,report['queryStatuses'])
    controls=[]
    mutations=[('false-constant','constantValue',False),('wrong-owner','constantOwner','Fake'),('unresolved','resolved',False),('expression-qualifier','qualification','EXPRESSION')]
    for name,key,value in mutations:
        altered=copy.deepcopy(proof);altered[key]=value
        try:classify(altered,report['goalDispositions'],source_hash,expected_hash,oracle_pass,report['queryStatuses'])
        except AssertionError:controls.append(dict(control=name,rejected=True))
        else:raise AssertionError('CORRUPTION_ACCEPTED: '+name)
    for name,changed_rows,sha,opass,counts in [
        ('wrong-source-hash',report['goalDispositions'],'0'*64,oracle_pass,report['queryStatuses']),
        ('missing-oracle',report['goalDispositions'],source_hash,False,report['queryStatuses']),
        ('unknown-solver',report['goalDispositions'],source_hash,oracle_pass,dict(report['queryStatuses'],UNKNOWN=1)),
        ('missing-goal',report['goalDispositions'][:-1],source_hash,oracle_pass,report['queryStatuses'])]:
        try:classify(proof,changed_rows,sha,expected_hash,opass,counts)
        except AssertionError:controls.append(dict(control=name,rejected=True))
        else:raise AssertionError('CORRUPTION_ACCEPTED: '+name)
    h.write(out/'summary.json',dict(status='SCOPED_GATE_PASS_WITH_REVIEWED_SOURCE_ARGUMENTS',
        rawProfileValidationExitCode=1,rawProfileReportSha256=h.sha(validation/'profile.json'),
        sourceSha256=source_hash,profileSha256=h.sha(profile),resolvedSourceArguments=rows,controls=controls,
        originalGoalInventoryAndRawPartialPreserved=True,engineInfeasibilityProof='NOT_PRODUCED',
        independentOracleReceiptSha256=h.sha(oracle_folder/'runtime/receipt.json'),
        proofCheckerSha256=h.sha(Path(__file__)),bindingCheckerSha256=h.sha(ROOT/'acceptance/harness/ExperienceConstantGoalProof.java')))
    print('EXACT_CONSTANT_SOURCE_ARGUMENTS',len(rows),'NEGATIVE_CONTROLS',len(controls))

if __name__=='__main__':main()
