"""Read-only producer-bundle integrity; never upgrades oracle PARTIAL to PASS."""
import hashlib
import json
from pathlib import Path
import re
import sys

SHA=re.compile(r'^[0-9a-f]{64}$')
def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def unique(pairs):
    value={}
    for key,item in pairs:
        if key in value:raise ValueError('DUPLICATE_JSON_KEY')
        value[key]=item
    return value
def read(path):return json.loads(path.read_text(),object_pairs_hook=unique,parse_constant=lambda value:(_ for _ in ()).throw(ValueError('NONFINITE_JSON')))
def inventory(root):
    files={}
    for path in sorted(root.rglob('*')):
        if path.is_symlink():raise ValueError('SYMLINK_BUNDLE_ARTIFACT')
        if path.is_file():files[str(path.relative_to(root))]=sha(path)
    return files
def semantic(name,diagnostic=False):
    if name in {'producer-exploration.json','directed-events.jsonl','directed-goals.json'}:return True
    if name in {'producer-execution-bounds.json','producer-config.json','producer-oracle.json','producer-source.json','prefix-input-graph.json'}:return True
    if name==('run-status-canonical.json' if diagnostic else 'run-status.json'):return True
    if diagnostic and name in {'exploration-receipt.txt','system-receipt.txt','prefix-replay.json'}:return True
    if name.startswith(('snapshot/','instrumented-source/')):return name.endswith(('.java','branch-sites.txt'))
    if name in {'structured-ir.txt','queries.txt','result.txt','method.txt','coverage-config.txt','mcdc-witnesses.txt'} or name.startswith('cfg-'):return True
    if name.startswith('query-'):return name.endswith(('constraints.smt2','constraints-requested.txt','model.txt','status.txt'))
    if name.startswith(('input-','bounded-')):
        return name.rsplit('/',1)[-1] in {'values.txt','typed-values.jsonl','pre-input-graph.json','expected-post-graph.json','replay-contract.json','pre-input-contract.json','actual-pre-state.json','actual-post-state.json','post-state-verdict.txt','model-trace.txt','cfg-edge-trace.txt','bound.txt','bound-details.json','JcatReplay.java',
            'branch-trace.txt','expected-control-trace.txt','selected-control-sites.txt','trace-verdict.txt','arithmetic-trace.txt',
            'expected-arithmetic-trace.txt','selected-arithmetic-sites.txt','arithmetic-evaluations.txt','control-evaluations.txt',
            'boolean-value-trace.txt','expected-boolean-value-trace.txt','selected-boolean-value-sites.txt',
            'evaluation-trace.txt','expected-evaluation-trace.txt','evaluation-ordinals.txt'}
    return False
def check(folder):
    data=read(folder/'producer-bundle.json')
    assert data['schema']=='jcat-m2-producer-bundle' and data['schemaVersion'] in [1,2],'PRODUCER_SCHEMA'
    run=data['runId'];assert isinstance(run,str) and run,'MISSING_RUN_OWNERSHIP'
    actual=inventory(folder);actual.pop('producer-bundle.json')
    artifacts=data['artifacts'];assert set(artifacts)==set(actual),'UNSEALED_OR_MISSING_ARTIFACT'
    for name,entry in artifacts.items():
        assert name==entry['path'] and not name.startswith('/') and '\\' not in name and '..' not in Path(name).parts,'INVALID_ARTIFACT_PATH'
        assert entry['runId']==run,'WRONG_RUN_OWNERSHIP'
        assert SHA.fullmatch(entry['sha256']) and entry['sha256']==actual[name],'ARTIFACT_HASH_MISMATCH'
    required={'producer-source.json','producer-config.json','producer-toolchain.json','producer-oracle.json','producer-semantic.json','run-status.json'}
    assert required<=set(artifacts),'MISSING_PRODUCER_ROLES'
    report=read(folder/'run-status.json');assert report==data['stageReport'],'STAGE_REPORT_MISMATCH'
    if report.get('diagnosticSchemaVersion')==1:
        assert {'failure-events.jsonl','run-status-canonical.json'}<=set(artifacts),'MISSING_DIAGNOSTIC_ROLES'
        from validate_diagnostic import DiagnosticValidator
        issues=DiagnosticValidator(folder).validate()
        assert not issues,'DIAGNOSTIC_CONTRADICTION: '+str(issues)
    assert set(report['stages'])=={'process','solver','materialization','driver','oracle'},'STAGE_CONTRACT'
    assert all(v in {'PASS','FAIL','PARTIAL','UNSUPPORTED','NOT_RUN'} for v in report['stages'].values()),'INVALID_STAGE_VERDICT'
    config=read(folder/'producer-config.json')
    if data['schemaVersion']==2:assert config.get('explorationSchemaVersion')==1,'MISSING_NEW_BUNDLE_ALGORITHM_METADATA'
    from exploration_contract import validate as validate_exploration
    validate_exploration(folder,read,sha)
    from nl_bounds_contract import validate as bounds_validate
    if config.get('graphValidationVersion')==2 and read(folder/'producer-source.json')['status']=='HASHED':
        if (folder/'producer-execution-bounds.json').is_file():bounds_validate(folder)
        else:
            assert report['stages']['process'] in {'FAIL','UNSUPPORTED'} and report['stages']['solver']=='NOT_RUN' and not (folder/'structured-ir.txt').exists(),'MISSING_LOWERED_BOUNDS'
    if config.get('replayObservationSchema')==3:
        from validate_stage_reports import validate as validate_stages
        validate_stages(folder/'run-status.json')
    assert config['schemaVersion']==1 and config['javaRelease']==11 and config['loopBound']==3,'PRODUCT_BOUNDS'
    assert config['queryMillis']==5000 and (config['jobMillis']==60000 and 'budgetPolicy' not in config or config['jobMillis']==120000 and config.get('budgetPolicy')=='EXPLORATION_120S_REPLAY_60S_V1' and config.get('replayMillis')==60000) and config['seed']==0 and 1<=config['maxPaths']<=100,'PRODUCT_LIMITS'
    assert config['method']==report['method'],'METHOD_OWNERSHIP'
    if config.get('budgetPolicy'):
        assert report.get('jobBudgetMillis')==config['jobMillis'] and report.get('budgetPolicy')==config['budgetPolicy'],'BUDGET_REPORT_OWNERSHIP'
    source=read(folder/'producer-source.json')
    assert source['schemaVersion']==1 and source['root']=='snapshot','SOURCE_INVENTORY_SCHEMA'
    sources=inventory(folder/'snapshot') if (folder/'snapshot').is_dir() else {}
    assert sources==source['files'] and source['status']==('HASHED' if sources else 'NOT_PRODUCED'),'SOURCE_IDENTITY'
    tools=read(folder/'producer-toolchain.json')
    assert tools['schemaVersion']==1 and tools['jdkBinaries'] and tools['classpath'],'MISSING_TOOL_IDENTITY'
    assert all(SHA.fullmatch(s) for s in tools['jdkBinaries'].values()),'INVALID_JDK_HASH'
    if report['stages']['solver'] in {'PASS','PARTIAL'}:
        assert tools['nativeStatus']=='HASHED' and len(tools['native'])==2,'MISSING_NATIVE_IDENTITY'
    oracle=read(folder/'producer-oracle.json')
    assert oracle['schemaVersion']==1 and oracle['independentGoldenReview']=='NOT_ATTACHED' and oracle['semanticCertification']=='NOT_CLAIMED','UNREVIEWED_ORACLE_CLAIM'
    assert report['stages']['oracle']!='PASS','MODEL_REPLAY_IS_NOT_GOLDEN_CERTIFICATION'
    canonical=read(folder/'producer-semantic.json')
    assert canonical['schemaVersion']==1 and canonical['files']=={name:s for name,s in actual.items()
        if semantic(name,report.get('diagnosticSchemaVersion')==1)},'SEMANTIC_INVENTORY_MISMATCH'
    for item in report['inputs']:
        path=folder/item['id']
        strict_observation=config.get('replayObservationSchema')==3
        if strict_observation and item['replay']=='PASS':
            from validate_replay_contract import check as replay_check
            replay_check(path,required_schema=3)
            if item.get('branchTrace')=='PASS':replay_check(path/'branch-replay',required_schema=3)
            lines=(path/'values.txt').read_text().splitlines()
            contract=read(path/'replay-contract.json')
            return_type=next(line.split('=',1)[1] for line in lines if line.startswith('returnType='))
            outcome=next(line.split('=',1)[1] for line in lines if line.startswith('outcome='))
            assert contract['returnType']==return_type,'DECLARED_RETURN_TYPE_JOIN'
            if outcome.startswith('java.'):assert contract['exception']==outcome,'EXACT_EXCEPTION_JOIN'
            elif outcome=='void':assert contract['outcomeKind']=='VOID','VOID_OUTCOME_JOIN'
            elif return_type in {'boolean','byte','short','char','int','long'}:
                assert not contract['exception'] and contract['roots']['$outcome']['bits']==outcome,'PRIMITIVE_OUTCOME_JOIN'
        if (path/'pre-input-graph.json').exists():
            from validate_replay_contract import check as replay_check,graph
            pre=graph(read(path/'pre-input-graph.json'));post=graph(read(path/'expected-post-graph.json'),"post")
            # Transport follows the declared method types even when a
            # reference-return invocation throws before producing $outcome.
            declared_return=next(line.split('=',1)[1] for line in (path/'values.txt').read_text().splitlines() if line.startswith('returnType='))
            if declared_return not in {'boolean','byte','short','char','int','long','void'} or any(v['kind']!='PRIMITIVE' for v in pre['roots'].values()) or any(v['kind']!='PRIMITIVE' for v in post['roots'].values()):
                assert read(path/'typed-values.jsonl')==post,'POST_GRAPH_TYPED_VALUES_JOIN'
            else:
                wanted=[(v['type'],v['bits']) for k,v in pre['roots'].items()]
                # Legacy primitive transport orders parameters by declaration, not ID.
                lines=(path/'values.txt').read_text().splitlines()
                wanted=[(line.split(':')[1].split('/')[0],line.rsplit('=',1)[1]) for line in lines if '/' in line and not line.startswith('outcome=')]
                if '$outcome' in post['roots']:
                    v=post['roots']['$outcome'];wanted.append((v['type'],v['bits']))
                assert read_values(path/'typed-values.jsonl')==wanted,'TYPED_VALUES_JOIN'
            lines=(path/'values.txt').read_text().splitlines()
            for line in lines:
                if ':' not in line or '/' not in line:continue
                name,rest=line.split(':',1);type_sort,bits=rest.rsplit('=',1);kind=type_sort.split('/')[0]
                matching=[v for id,v in pre['roots'].items() if '#'+name+'#' in id]
                assert len(matching)==1 and matching[0]['type']==kind,'PRE_GRAPH_PARAMETER_JOIN'
                value=matching[0]
                if value['kind']=='PRIMITIVE':assert value['bits']==bits,'PRE_GRAPH_PRIMITIVE_BITS'
                elif bits=='0':assert value['kind']=='NULL','PRE_GRAPH_NULL'
                else:assert value['kind']=='REFERENCE' and value['id']=='pool:'+bits,'PRE_GRAPH_INPUT_ID'
            if item['replay']=='PASS':
                replay_check(path)
                if item.get('branchTrace')=='PASS':replay_check(path/'branch-replay')
            continue
        typed=read_values(path/'typed-values.jsonl')
        lines=(path/'values.txt').read_text().splitlines();parameters=[line for line in lines if '/' in line and not line.startswith('outcome=')]
        expected=[(line.split(':')[1].split('/')[0],line.rsplit('=',1)[1]) for line in parameters]
        outcomes=[line.split('=',1)[1] for line in lines if line.startswith('outcome=')]
        if outcomes and not outcomes[0].startswith('java.'):
            return_type=next(line.split('=',1)[1] for line in lines if line.startswith('returnType='))
            expected.append((return_type,outcomes[0]))
        assert typed==expected,'TYPED_VALUES_JOIN'
    return dict(run=folder.name,artifacts=len(artifacts),semanticFiles=len(canonical['files']),
                stages=report['stages'],verdict='INTEGRITY_CONSISTENT_SEMANTICS_NOT_CERTIFIED')
def read_values(path):
    result=[];limits={'boolean':(0,1),'byte':(-128,127),'short':(-32768,32767),'char':(0,65535),
                     'int':(-2147483648,2147483647),'long':(-9223372036854775808,9223372036854775807)}
    for line in path.read_text().splitlines():
        value=json.loads(line,object_pairs_hook=unique)
        assert set(value)=={'schemaVersion','type','bits'} and value['schemaVersion']==1 and value['type'] in limits,'TYPED_VALUE_SCHEMA'
        bits=value['bits'];assert isinstance(bits,str) and re.fullmatch(r'-?(0|[1-9][0-9]*)',bits) and str(int(bits))==bits,'NONCANONICAL_BITS'
        low,high=limits[value['type']];assert low<=int(bits)<=high,'TYPED_VALUE_RANGE'
        result.append((value['type'],bits))
    return result
def validate(run):
    records=[check(path.parent) for path in sorted(run.glob('*/producer-bundle.json'))]
    assert records and len(records)==len(list(run.glob('*/run-status.json'))),'MISSING_PRODUCER_BUNDLE'
    return dict(schemaVersion=1,records=records,runs=len(records),verdict='INTEGRITY_CONSISTENT_SEMANTICS_NOT_CERTIFIED')
if __name__=='__main__':
    try:result=validate(Path(sys.argv[1]));code=0
    except (ValueError,AssertionError,KeyError,OSError,TypeError) as failure:result=dict(verdict='INVALID',error=str(failure));code=1
    with Path(sys.argv[2]).open('x') as stream:json.dump(result,stream,indent=2);stream.write('\n')
    print(json.dumps({k:v for k,v in result.items() if k!='records'}));sys.exit(code)
