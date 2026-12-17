"""Check emitted stage/artifact consistency, not Java truth or full evidence certification."""
import json
from pathlib import Path
import sys

def require(condition,message):
    if not condition: raise ValueError(message)

def validate(path):
    report=json.loads(path.read_text());root=path.parent
    config=json.loads((root/'producer-config.json').read_text()) if (root/'producer-config.json').exists() else {}
    required_schema=3 if config.get('replayObservationSchema')==3 else None
    require(report['schema']=='jcat-m2-stage-report' and report['schemaVersion']==1,'schema')
    require(report['fullM2']=='INCOMPLETE' and report['originalBranchTrace'] in {'NOT_PRODUCED','PARTIAL_CONTROL_DECISIONS'},'unearned milestone claim')
    stages=report['stages'];allowed={'PASS','FAIL','PARTIAL','UNSUPPORTED','NOT_RUN'}
    require(set(stages)=={'process','solver','materialization','driver','oracle'},'stage keys')
    require(set(stages.values())<=allowed and stages['oracle']!='PASS','stage values/coverage claim')
    queries={q['id']:q for q in report['queries']}
    require(len(queries)==len(report['queries']),'duplicate query')
    for index,q in enumerate(report['queries']):
        require(q['id']==f'query-{index}','query sequence')
        require(q['status'] in {'SAT','UNSAT','UNKNOWN','ERROR'},'solver status')
        require((root/q['id']/'status.txt').read_text().splitlines()[0]==q['status'],'solver receipt mismatch')
        for name in ['constraints.smt2','model.txt']:
            require((root/q['id']/name).is_file(),'missing query artifact')
    if not queries: require(stages['solver'] in {'NOT_RUN','FAIL'},'no query mislabeled PASS')
    for index,item in enumerate(report['inputs']):
        require(item['id']==f'input-{index}','input sequence')
        producer=item['producer']
        if producer=='seed': require(index==0 and item['solver']=='NOT_RUN','seed status')
        else: require(producer in queries and queries[producer]['status']=='SAT' and item['solver']=='PASS','input without SAT')
        folder=root/item['id']
        if item['materialization']=='PASS': require((folder/'JcatReplay.java').is_file(),'missing materialization artifact')
        for stage in ['compile','replay']:
            if item[stage]=='PASS':
                receipt=dict(line.split('=',1) for line in (folder/(stage+'-receipt.txt')).read_text().splitlines())
                require(receipt['exit']=='0' and receipt['finished']=='true','stage receipt not successful')
                require((folder/(stage+'-stdout.txt')).is_file() and (folder/(stage+'-stderr.txt')).is_file(),'missing logs')
        if item['driver']=='PASS': require(item['compile']==item['replay']=='PASS','driver without replay')
        if item['replay']=='PASS' and (required_schema or (folder/'pre-input-graph.json').exists()):
            from validate_replay_contract import check as replay_check
            replay_check(folder,required_schema=required_schema)
            if item.get('branchTrace')=='PASS':replay_check(folder/'branch-replay',required_schema=required_schema)
        if item['replay']=='PASS': require(item['oracle']==('FAIL' if item.get('branchTrace')=='FAIL' else 'PARTIAL'),'replay is not coverage')
        if item['compile']=='FAIL': require(item['replay']=='NOT_RUN' and item['oracle']=='NOT_RUN','downstream after compile failure')
        if item['replay']=='FAIL': require(item['oracle']=='FAIL','replay failure hidden')
        if item.get('branchTrace')=='PASS':
            require(item['replay']=='PASS','trace without original replay')
            traced=folder/'branch-replay'
            require((traced/'trace-verdict.txt').read_text()=='PASS_SELECTED_CONTROL_EVENTS\n','trace verdict')
            require((traced/'branch-trace.txt').read_bytes()==(traced/'expected-control-trace.txt').read_bytes(),'trace mismatch')
            sites=(root/'instrumented-source/branch-sites.txt').read_text().splitlines()
            ids={line.split('\t')[0] for line in sites[1:]
                 if not line.startswith(('EXCLUDED_CONSTANT\t','EXCLUDED_IMPLICIT_ARRAY_LOOP\t','SWITCH_ALTERNATIVE\t'))}
            alternatives=[]
            for line in sites[1:]:
                if not line.startswith('SWITCH_ALTERNATIVE\t'):continue
                parts=line.split('\t');require(len(parts)==2,'switch event mapping')
                base,separator,ordinal=parts[1].rpartition('/switch-case/')
                require(separator and ordinal.isdigit() and base in ids,'switch event origin')
                require(parts[1] not in alternatives and parts[1] not in ids,'duplicate switch event')
                alternatives.append(parts[1])
            ids.update(alternatives)
            for event in (traced/'branch-trace.txt').read_text().splitlines():
                node,taken=event.rsplit('=',1)
                require(node in ids and taken in {'true','false'},'unknown runtime event')
            for stage in ['compile','replay']:
                receipt=dict(line.split('=',1) for line in (traced/(stage+'-receipt.txt')).read_text().splitlines())
                require(receipt['exit']=='0' and receipt['finished']=='true','trace stage receipt')
                require((traced/(stage+'-stdout.txt')).is_file() and (traced/(stage+'-stderr.txt')).is_file(),'trace stage logs')
    if 'boundedPathContract' in report:
        require(report['boundedPathContract']=='CFG_PREFIX_V1','bounded path contract')
        if 'boundedPathEmission' in report:
            require(report['boundedPathEmission']=='ON_OBSERVATION_V1','bounded emission contract')
        require(len(report['inputs'])+len(report['boundedPaths'])<=report['pathLimit'],'path budget exceeded')
        require(sorted(p.name for p in root.glob('bounded-*') if p.is_dir())==sorted(p['id'] for p in report['boundedPaths']),'orphan bounded path evidence')
        for index,item in enumerate(report['boundedPaths']):
            require(item['id']==f'bounded-{index}','bounded path sequence')
            require(item['reason'] in {'LOOP_BOUND','CONTAINER_BOUND','INTERNAL_HEAP_BOUND','STRING_BOUND'} and item['boundNode'],'bounded path reason')
            failed=stages['process']=='FAIL' and report['exploration']=='NOT_COMPLETED'
            require(item['process']=='PARTIAL' and (report['exploration']=='PARTIAL' or failed),'bounded path mislabeled complete')
            if failed:
                require(report.get('boundedPathEmission')=='ON_OBSERVATION_V1','failure without producer-time emission contract')
                require(report['coverage']['status']=='NOT_RUN','fabricated coverage after failure')
            producer=item['producer']
            if producer=='seed':require(index==0 and not report['inputs'] and item['solver']=='NOT_RUN','bounded seed status')
            else:require(producer in queries and queries[producer]['status']=='SAT' and item['solver']=='PASS','bounded input without SAT')
            for stage in ['materialization','compile','replay','branchTrace','driver','oracle']:
                require(item[stage]=='NOT_RUN','bounded path downstream pass')
            folder=root/item['id']
            for name in ['values.txt','model-trace.txt','cfg-edge-trace.txt','bound.txt']:
                require((folder/name).is_file(),'missing bounded path artifact')
            from nl_bounds_contract import bound_text
            bound=bound_text(root,item)
            require((folder/'bound.txt').read_text()==bound,'bounded path receipt mismatch')
            require(not any(line.startswith('outcome=') for line in (folder/'values.txt').read_text().splitlines()),'fabricated bounded outcome')
            require(not (folder/'JcatReplay.java').exists() and not (folder/'branch-replay').exists(),'bounded path credited replay')
    else:require('boundedPaths' not in report,'unversioned bounded paths')
    require((report['originalBranchTrace']=='PARTIAL_CONTROL_DECISIONS')==any(i.get('branchTrace')=='PASS' for i in report['inputs']),'trace summary mismatch')
    return dict(path=str(path),process=stages['process'],inputs=len(report['inputs']),queries=len(queries),verdict='CONSISTENT_NOT_CERTIFIED')

if __name__=="__main__":
    paths=sorted(Path(sys.argv[1]).resolve().rglob('run-status.json'))
    require(bool(paths),'no reports')
    results=[validate(path) for path in paths]
    with Path(sys.argv[2]).open('x') as output:
        json.dump(dict(reports=results,scope='Stage/artifact consistency only; full M2 incomplete'),output,indent=2);output.write('\n')
    print(json.dumps(dict(reports=len(results),inputs=sum(r['inputs'] for r in results),verdict='CONSISTENT_NOT_CERTIFIED')))
