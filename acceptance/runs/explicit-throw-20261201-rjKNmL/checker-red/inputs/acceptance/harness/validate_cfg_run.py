"""Read-only CFG/edge witness consistency checks. Not a Java/MC/DC certificate."""
import json
import hashlib
from pathlib import Path
import sys
from source_spans import source_span, SourceSpanError
from nl_bounds_contract import bound_text,loop_limit,validate as validate_bounds

def validate_bounded(folder,report,nodes,edges,entry,exit_node,exceptional_exit,decision_sites):
    bounded_paths=report.get('boundedPaths',[])
    if 'boundedPathContract' not in report:
        assert not bounded_paths
        return 0
    assert report['boundedPathContract']=='CFG_PREFIX_V1'
    if 'boundedPathEmission' in report:assert report['boundedPathEmission']=='ON_OBSERVATION_V1'
    assert len(report['inputs'])+len(bounded_paths)<=report['pathLimit']
    assert sorted(p.name for p in folder.glob('bounded-*') if p.is_dir())==sorted(p['id'] for p in bounded_paths)
    failed=report['stages']['process']=='FAIL' and report['exploration']=='NOT_COMPLETED'
    if failed:
        assert report.get('boundedPathEmission')=='ON_OBSERVATION_V1'
        assert report['coverage']['status']=='NOT_RUN'
        assert not any((folder/name).exists() for name in ['cfg-goals.txt','mcdc-witnesses.txt','result.txt'])
    for index,item in enumerate(bounded_paths):
        assert item['id']==f'bounded-{index}' and item['reason'] in {'LOOP_BOUND','CONTAINER_BOUND','INTERNAL_HEAP_BOUND','STRING_BOUND','CALL_DEPTH_BOUND'}
        assert (report['exploration']=='PARTIAL' or failed) and item['process']=='PARTIAL'
        assert all(item[stage]=='NOT_RUN' for stage in ['materialization','compile','replay','branchTrace','driver','oracle'])
        producer=item['producer']
        if producer=='seed':assert index==0 and not report['inputs'] and item['solver']=='NOT_RUN'
        else:
            assert item['solver']=='PASS' and any(q['id']==producer and q['status']=='SAT' for q in report['queries'])
            assert (folder/producer/'status.txt').read_text().splitlines()[0]=='SAT'
            assert all((folder/producer/name).is_file() for name in ['constraints.smt2','model.txt'])
        path=folder/item['id'];frontier=item['boundNode']
        assert frontier in nodes
        if item['reason']=='LOOP_BOUND':
            assert nodes[frontier]['kind'] in ('LOOP','DO_LOOP')
            assert (path/'bound.txt').read_text()==bound_text(folder,item)
        elif item['reason'] in ('CONTAINER_BOUND','INTERNAL_HEAP_BOUND'):
            assert nodes[frontier]['kind'] in ('EVAL','RETURN')
            assert (path/'bound.txt').read_text()==bound_text(folder,item)
        elif item['reason']=='STRING_BOUND':
            assert nodes[frontier]['kind'] in ('EVAL','RETURN','DECISION')
            assert (path/'bound.txt').read_text()==f'reason=STRING_BOUND\nstringBound=16\nnode={frontier}\n'
        else:
            assert (path/'bound.txt').read_text()==f'reason=CALL_DEPTH_BOUND\ncallDepthBound=3\nnode={frontier}\n'
        prefix=(path/'cfg-edge-trace.txt').read_text().splitlines();current=entry
        for edge_id in prefix:
            assert edge_id in edges and edges[edge_id]['source']==current
            current=edges[edge_id]['target']
        assert current==frontier and current not in (exit_node,exceptional_exit)
        if item['reason']=='LOOP_BOUND':
            true_edges={id for id,edge in edges.items() if edge['source']==frontier and edge['kind']=='TRUE'}
            assert sum(id in true_edges for id in prefix)==(loop_limit(folder,frontier)-1 if nodes[frontier]['kind']=='DO_LOOP' else loop_limit(folder,frontier))
            assert (path/'model-trace.txt').read_text().splitlines()[-1].startswith(decision_sites[frontier]+'=true:')
        values=(path/'values.txt').read_text().splitlines()
        assert values and any(line.startswith('returnType=') for line in values)
        assert not any(line.startswith('outcome=') for line in values)
        assert not (path/'JcatReplay.java').exists() and not (path/'branch-replay').exists()
    return len(bounded_paths)

def validate(folder,bounded_only=False):
    folder=Path(folder)
    if (folder/'producer-config.json').is_file():validate_bounds(folder)
    config=dict(line.split('=',1) for line in (folder/'coverage-config.txt').read_text().splitlines())
    mode=config['coverage'];assert mode in ('BRANCH','MCDC')
    v2=config.get('traceContract')=='CFG_CONTROL_SITES_V2'
    expected={'coverage':mode,'scope':'recursive-primitive-control;while-do-for;labeled-break-continue' if v2 else 'statement-CFG;while-do-for;labeled-break-continue;root-ternary-logical-control;remaining-expression-trees','loopBound':'3',
                    'mcdcPolicy':'MASKING_SHORT_CIRCUIT' if mode=='MCDC' else 'NOT_APPLICABLE',
                    'mcdcProof':'OBSERVED_PAIRS_NOT_INFEASIBILITY','noMatchWithoutDefault':'EXECUTION_ONLY'}
    if v2:expected['traceContract']='CFG_CONTROL_SITES_V2'
    assert config==expected
    decision_sites={}
    nodes={};edges={};groups={};entry=exit_node=exceptional_exit=None
    for line in (folder/f'cfg-{mode}.txt').read_text().splitlines():
        if line.startswith('entry='):entry=line[6:]
        if line.startswith('exit='):exit_node=line[5:]
        if line.startswith('exceptionalExit='):exceptional_exit=line[16:]
        parts=line.split('\t')
        if parts[0]=='NODE':
            _,id,kind,file,start,length,origin,role=parts
            assert id not in nodes and int(start)>=0 and int(length)>=0
            nodes[id]={'kind':kind,'file':file,'origin':origin,'role':role,'start':int(start),'length':int(length)}
        if parts[0]=='DECISION_SITE':
            _,node,site=parts;assert node not in decision_sites;decision_sites[node]=site
        if parts[0]=='EDGE':
            assert len(parts)==8
            _,id,source,target,kind,value,goal,decision_outcome=parts
            assert decision_outcome in ('decisionOutcome=true','decisionOutcome=false','decisionOutcome=null')
            assert id not in edges
            edges[id]={'source':source,'target':target,'kind':kind,'value':value,'goal':goal=='goal=true',
                       'outcome':None if decision_outcome=='decisionOutcome=null' else decision_outcome=='decisionOutcome=true'}
            assert edges[id]['goal']==(kind in ('TRUE','FALSE','CASE','DEFAULT'))
        if parts[0]=='DECISION_GROUP':
            _,id,yes,no,conditions=parts
            assert id not in groups and conditions
            groups[id]={'yes':yes,'no':no,'conditions':conditions.split(',')}
    assert entry in nodes and exit_node in nodes and exceptional_exit in nodes
    assert nodes[exceptional_exit]['kind']=='THROW'
    for edge in edges.values():assert edge['source'] in nodes and edge['target'] in nodes
    assert not any(edge['source']==exceptional_exit for edge in edges.values())
    for edge in edges.values():
        if edge['kind']=='THROW':assert edge['target']==exceptional_exit and not edge['goal']
        if edge['kind']=='BACK':
            assert nodes[edge['source']]['kind']=='JUMP'
            assert nodes[edge['target']]['kind'] not in ('EXIT','THROW')
    for group in groups.values():
        assert group['yes'] in nodes and group['no'] in nodes and group['yes']!=group['no']
        assert len(set(group['conditions']))==len(group['conditions'])
        assert all(nodes[id]['kind'] in ('DECISION','LOOP','DO_LOOP') for id in group['conditions'])
    if v2:
        mapping={}
        for line in (folder/'cfg-source-map.txt').read_text().splitlines():
            node,origin,role,snapshot,file,start,length=line.split('\t')
            assert node not in mapping and len(snapshot)==64
            start,length=int(start),int(length)
            source_span(folder,file,node,start,length,snapshot=snapshot)
            mapping[node]=(origin,role,snapshot,file,start,length)
        for node,(origin,role,snapshot,file,start,length) in mapping.items():
            assert origin in mapping and mapping[origin]==(origin,'source',snapshot,file,start,length)
            assert node==origin or node.startswith(origin+'/')
        for node,n in nodes.items():
            source=node.rsplit('/cfg/',1)[0]
            assert source in mapping
            origin,role,snapshot,file,start,length=mapping[source]
            assert (origin,role,file,start,length)==(n['origin'],n['role'],n['file'],n['start'],n['length'])
        assert set(decision_sites)=={id for id,n in nodes.items() if n['kind'] in ('DECISION','LOOP','DO_LOOP')}
        assert all(site in mapping for site in decision_sites.values())
        site_lines=(folder/'instrumented-source/branch-sites.txt').read_text().splitlines()[1:]
        excluded={line.split('\t')[1] for line in site_lines if line.startswith('EXCLUDED_CONSTANT\t')}
        implicit_array_loops=[line.split('\t')[1] for line in site_lines
                              if line.startswith('EXCLUDED_IMPLICIT_ARRAY_LOOP\t')]
        lowered_array_loops={site for node,site in decision_sites.items()
                             if nodes[node]['kind']=='LOOP' and node==f'{site}/cfg/{mode}/for' and
                             mapping.get(site+'/foreach.condition/0', ())[:2]==(site,'foreach.condition')}
        assert len(implicit_array_loops)==len(lowered_array_loops) and set(implicit_array_loops)==lowered_array_loops, 'IMPLICIT_ARRAY_LOOP_TRACE_SCOPE'
        excluded.update(implicit_array_loops)
        probe_ids={line.split('\t')[0] for line in site_lines if not line.startswith(
            ('EXCLUDED_CONSTANT\t','EXCLUDED_IMPLICIT_ARRAY_LOOP\t','SWITCH_ALTERNATIVE\t'))}
        assert set(decision_sites.values())<=probe_ids|excluded, 'UNMEASURED_CFG_DECISION'
    switches={id:[] for id,n in nodes.items() if n['kind']=='SWITCH'}
    for id,edge in edges.items():
        if edge['source'] in switches:
            assert edge['kind'] in ('CASE','DEFAULT','NO_MATCH','THROW')
            if edge['kind']=='THROW':continue
            if edge['kind']!='NO_MATCH':assert nodes[edge['target']]['kind']=='CASE'
            switches[edge['source']].append(id)
    for ids in switches.values():
        assert sum(edges[id]['kind'] in ('DEFAULT','NO_MATCH') for id in ids)==1
        assert len({edges[id]['value'] for id in ids if edges[id]['kind']=='CASE'})==sum(edges[id]['kind']=='CASE' for id in ids)
    report=json.loads((folder/'run-status.json').read_text())
    bounded_count=validate_bounded(folder,report,nodes,edges,entry,exit_node,exceptional_exit,decision_sites)
    if bounded_only:
        assert bounded_count>0, 'NO_BOUNDED_ATTEMPTS'
        assert report['schema']=='jcat-m2-stage-report' and report['schemaVersion']==1 and report['fullM2']=='INCOMPLETE'
        assert report['stages']['process'] in ('PASS','FAIL') and report['stages']['oracle']!='PASS'
        return dict(run=folder.name,mode=mode,boundedPaths=bounded_count,process=report['stages']['process'],status='CONSISTENT_NOT_CERTIFIED')
    assert report['stages']['process']=='PASS'
    witnessed=set();case_witnesses=0;inputs=0;input_paths=[]
    for item in report['inputs']:
        path=folder/item['id'];inputs+=1
        trace=(path/'branch-replay/branch-trace.txt').read_text().splitlines()
        assert trace==(path/'branch-replay/expected-control-trace.txt').read_text().splitlines()
        assert (path/'branch-replay/trace-verdict.txt').read_text().startswith('PASS_SELECTED_CONTROL_EVENTS')
        for name in ['compile','replay']:
            receipt=(path/'branch-replay'/f'{name}-receipt.txt').read_text()
            assert 'exit=0' in receipt and 'timedOut=true' not in receipt
        current=entry;selected={};edge_path=(path/'cfg-edge-trace.txt').read_text().splitlines();input_paths.append(edge_path)
        cfg_control_trace=[]
        for id in edge_path:
            edge=edges[id];assert edge['source']==current
            witnessed.add(id)
            if v2 and current in decision_sites and edge['kind'] in ('TRUE','FALSE'):
                site=decision_sites[current]
                if site not in excluded:cfg_control_trace.append(site+'='+str(edge['kind']=='TRUE').lower())
            if current in switches:
                if not v2:assert current not in selected
                selected[current]=id
                if edge['kind']=='THROW':
                    current=edge['target']
                    continue
                # Source identifiers may themselves contain a directory named
                # "cfg"; only the CFG suffix belongs to this serialization.
                base=current.rsplit('/cfg/',1)[0]
                outcomes=[]
                for alternative in switches[current]:
                    ordinal=alternative.rsplit('/',1)[1]
                    event=base+'/switch-case/'+ordinal
                    if v2:
                        taken=str(alternative==id).lower();cfg_control_trace.append(event+'='+taken)
                    else:
                        matches=[line for line in trace if line.startswith(event+'=')]
                        assert len(matches)==1
                        taken=matches[0].rsplit('=',1)[1]
                    assert taken==('true' if alternative==id else 'false')
                    outcomes.append(taken)
                assert outcomes.count('true')==1
                case_witnesses+=int(edge['goal'])
            current=edge['target']
        if v2:assert cfg_control_trace==trace, 'CFG_RUNTIME_CONTROL_TRACE_MISMATCH'
        if item['outcome']=='VALUE':assert current==exit_node
        elif item['outcome'].startswith('TARGET_EXCEPTION:'):assert current==exceptional_exit
        else:raise AssertionError('UNKNOWN_OUTCOME: '+item['outcome'])
    bounded_paths=report.get('boundedPaths',[])
    declared={}
    for line in (folder/'cfg-goals.txt').read_text().splitlines():
        if '\t' not in line:continue
        id,status=line.split('\t');assert id not in declared;declared[id]=status
    assert set(declared)=={id for id,e in edges.items() if e['goal']}
    for id,status in declared.items():assert status==('WITNESSED' if id in witnessed else 'NOT_WITNESSED')
    mcdc=(folder/'mcdc-witnesses.txt').read_text().splitlines()
    if mode=='BRANCH':assert mcdc==['NOT_APPLICABLE: coverage=BRANCH']
    else:
        assert mcdc[:2]==['policy=MASKING_SHORT_CIRCUIT','scope=observed-witness-pairs;not-infeasibility-proof']
        observations={}
        for group_id,group in groups.items():
            rows=[]
            for input_index,edge_path in enumerate(input_paths):
                values={};outcome=None;evaluation=0
                for edge_id in edge_path:
                    edge=edges[edge_id]
                    if edge['source'] not in group['conditions']:continue
                    if v2 and edge['kind']=='THROW':values={};continue
                    assert edge['kind'] in ('TRUE','FALSE')
                    values[edge['source']]=edge['kind']=='TRUE'
                    if v2:
                        if edge['outcome'] is not None:
                            rows.append((input_index,evaluation,dict(values),edge['outcome']))
                            evaluation+=1;values={}
                    else:
                        if edge['target']==group['yes']:outcome=True
                        if edge['target']==group['no']:outcome=False
                if not v2:
                    if values:assert outcome is not None
                    rows.append((input_index,0,values,outcome))
            observations[group_id]=rows
        declared_conditions=set();reported_witnesses=0
        for line in mcdc[2:]:
            parts=line.split('\t');assert parts[0] in ('WITNESS','NOT_WITNESSED')
            _,group_id,condition,*rest=parts;assert group_id in groups and condition in groups[group_id]['conditions']
            key=(group_id,condition);assert key not in declared_conditions;declared_conditions.add(key)
            rows=observations[group_id];pairs=[]
            for left in range(len(rows)):
                for right in range(left+1,len(rows)):
                    ai,ae,av,ao=rows[left];bi,be,bv,bo=rows[right]
                    if ai==bi:continue
                    if ao is None or bo is None or ao==bo or condition not in av or condition not in bv or av[condition]==bv[condition]:continue
                    if any(other!=condition and other in av and other in bv and av[other]!=bv[other] for other in groups[group_id]['conditions']):continue
                    pairs.append((ai,bi,av[condition],bv[condition],ao,bo,ae,be))
            if parts[0]=='NOT_WITNESSED':assert not rest and not pairs
            else:
                assert len(rest)==(5 if v2 else 4) and rest[0].startswith('input-') and rest[1].startswith('input-')
                left,right=int(rest[0][6:]),int(rest[1][6:])
                evaluations=tuple(map(int,rest[4].removeprefix('evaluation=').split('->'))) if v2 else (0,0)
                match=next(p for p in pairs if p[0]==left and p[1]==right and p[6:]==evaluations)
                assert rest[2]==f'condition={str(match[2]).lower()}->{str(match[3]).lower()}'
                assert rest[3]==f'decision={str(match[4]).lower()}->{str(match[5]).lower()}'
                reported_witnesses+=1
        assert declared_conditions=={(g,c) for g,v in groups.items() for c in v['conditions']}
    if v2:
        coverage=report['coverage'];missing=sorted(id for id,status in declared.items() if status=='NOT_WITNESSED')
        mcdc_missing=sorted(line.split('\t')[1]+'|'+line.split('\t')[2] for line in mcdc if line.startswith('NOT_WITNESSED\t'))
        assert coverage['totalEdgeGoals']==len(declared) and coverage['witnessedEdgeGoals']==len(declared)-len(missing)
        assert sorted(coverage['unwitnessedEdgeIds'])==missing and sorted(coverage['missingMcdcConditions'])==mcdc_missing
        assert coverage['bounded']==(report['exploration']=='PARTIAL') and coverage['infeasibilityProof']=='NOT_PRODUCED'
        assert coverage['status']==('PARTIAL' if missing or mcdc_missing or coverage['bounded'] else 'PASS')
    return {'run':folder.name,'mode':mode,'nodes':len(nodes),'edges':len(edges),'inputs':inputs,'boundedPaths':len(bounded_paths),
            'switchDispatchWitnesses':case_witnesses,'goals':len(declared),
            'witnessedGoals':sum(v=='WITNESSED' for v in declared.values()),
            'mcdcWitnesses':reported_witnesses if mode=='MCDC' else 0,'status':'CONSISTENT_NOT_CERTIFIED'}

if __name__=='__main__':
    root=Path(sys.argv[1]);out=Path(sys.argv[2]);bounded_only=sys.argv[3:]==['--bounded-only']
    if sys.argv[3:] and not bounded_only:raise ValueError('Unknown option')
    folders=[root] if (root/'coverage-config.txt').exists() else sorted(p.parent for p in root.glob('*/coverage-config.txt'))
    if not folders:raise ValueError('NO_CFG_RUNS')
    results=[];errors=[]
    for folder in folders:
        try:results.append(validate(folder,bounded_only))
        except Exception as failure:
            error={'run':folder.name,'error':repr(failure)}
            if isinstance(failure,SourceSpanError):error['diagnostic']=failure.diagnostic
            errors.append(error)
    scope='Bounded CFG prefix/provenance only; no completed-run or lifecycle certification' if bounded_only else 'Saved CFG, selected Java control events, and observed masking MC/DC witness pairs; not full CFG or infeasibility certification'
    checker_hashes={p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in
                    [Path(__file__),Path(__file__).with_name('source_spans.py')]}
    with out.open('x') as f:json.dump({'checks':results,'errors':errors,'scope':scope,
                                    'sourceSpanContract':'RAW_UTF8_JDT_UTF16_V1','checkerHashes':checker_hashes},f,indent=2)
    print(json.dumps({'runs':len(results),'errors':errors}));sys.exit(bool(errors))
