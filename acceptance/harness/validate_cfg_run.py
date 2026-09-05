"""Read-only CFG/edge witness consistency checks. Not a Java/MC/DC certificate."""
import json
from pathlib import Path
import sys

def validate(folder):
    folder=Path(folder)
    config=dict(line.split('=',1) for line in (folder/'coverage-config.txt').read_text().splitlines())
    mode=config['coverage'];assert mode in ('BRANCH','MCDC')
    assert config=={'coverage':mode,'scope':'statement-CFG;while-do-for;labeled-break-continue;root-ternary-logical-control;remaining-expression-trees','loopBound':'3',
                    'mcdcPolicy':'MASKING_SHORT_CIRCUIT' if mode=='MCDC' else 'NOT_APPLICABLE',
                    'mcdcProof':'OBSERVED_PAIRS_NOT_INFEASIBILITY','noMatchWithoutDefault':'EXECUTION_ONLY'}
    nodes={};edges={};groups={};entry=exit_node=exceptional_exit=None
    for line in (folder/f'cfg-{mode}.txt').read_text().splitlines():
        if line.startswith('entry='):entry=line[6:]
        if line.startswith('exit='):exit_node=line[5:]
        if line.startswith('exceptionalExit='):exceptional_exit=line[16:]
        parts=line.split('\t')
        if parts[0]=='NODE':
            _,id,kind,file,start,length,origin,role=parts
            assert id not in nodes and int(start)>=0 and int(length)>=0
            nodes[id]={'kind':kind,'file':file,'origin':origin,'role':role}
        if parts[0]=='EDGE':
            assert len(parts)==8
            _,id,source,target,kind,value,goal,decision_outcome=parts
            assert decision_outcome in ('decisionOutcome=true','decisionOutcome=false','decisionOutcome=null')
            assert id not in edges
            edges[id]={'source':source,'target':target,'kind':kind,'value':value,'goal':goal=='goal=true'}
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
        for id in edge_path:
            edge=edges[id];assert edge['source']==current
            witnessed.add(id)
            if current in switches:
                assert current not in selected # This slice excludes loops.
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
                    matches=[line for line in trace if line.startswith(event+'=')]
                    assert len(matches)==1
                    taken=matches[0].rsplit('=',1)[1]
                    assert taken==('true' if alternative==id else 'false')
                    outcomes.append(taken)
                assert outcomes.count('true')==1
                case_witnesses+=int(edge['goal'])
            current=edge['target']
        if item['outcome']=='VALUE':assert current==exit_node
        elif item['outcome'].startswith('TARGET_EXCEPTION:'):assert current==exceptional_exit
        else:raise AssertionError('UNKNOWN_OUTCOME: '+item['outcome'])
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
            for edge_path in input_paths:
                values={};outcome=None
                for edge_id in edge_path:
                    edge=edges[edge_id]
                    if edge['source'] not in group['conditions']:continue
                    assert edge['kind'] in ('TRUE','FALSE')
                    values[edge['source']]=edge['kind']=='TRUE'
                    if edge['target']==group['yes']:outcome=True
                    if edge['target']==group['no']:outcome=False
                if values:assert outcome is not None
                rows.append((values,outcome))
            observations[group_id]=rows
        declared_conditions=set();reported_witnesses=0
        for line in mcdc[2:]:
            parts=line.split('\t');assert parts[0] in ('WITNESS','NOT_WITNESSED')
            _,group_id,condition,*rest=parts;assert group_id in groups and condition in groups[group_id]['conditions']
            key=(group_id,condition);assert key not in declared_conditions;declared_conditions.add(key)
            rows=observations[group_id];pairs=[]
            for left in range(len(rows)):
                for right in range(left+1,len(rows)):
                    av,ao=rows[left];bv,bo=rows[right]
                    if ao is None or bo is None or ao==bo or condition not in av or condition not in bv or av[condition]==bv[condition]:continue
                    if any(other!=condition and other in av and other in bv and av[other]!=bv[other] for other in groups[group_id]['conditions']):continue
                    pairs.append((left,right,av[condition],bv[condition],ao,bo))
            if parts[0]=='NOT_WITNESSED':assert not rest and not pairs
            else:
                assert len(rest)==4 and rest[0].startswith('input-') and rest[1].startswith('input-')
                left,right=int(rest[0][6:]),int(rest[1][6:]);match=next(p for p in pairs if p[0]==left and p[1]==right)
                assert rest[2]==f'condition={str(match[2]).lower()}->{str(match[3]).lower()}'
                assert rest[3]==f'decision={str(match[4]).lower()}->{str(match[5]).lower()}'
                reported_witnesses+=1
        assert declared_conditions=={(g,c) for g,v in groups.items() for c in v['conditions']}
    return {'run':folder.name,'mode':mode,'nodes':len(nodes),'edges':len(edges),'inputs':inputs,
            'switchDispatchWitnesses':case_witnesses,'goals':len(declared),
            'witnessedGoals':sum(v=='WITNESSED' for v in declared.values()),
            'mcdcWitnesses':reported_witnesses if mode=='MCDC' else 0,'status':'CONSISTENT_NOT_CERTIFIED'}

if __name__=='__main__':
    root=Path(sys.argv[1]);out=Path(sys.argv[2])
    folders=[root] if (root/'coverage-config.txt').exists() else sorted(p.parent for p in root.glob('*/coverage-config.txt'))
    if not folders:raise ValueError('NO_CFG_RUNS')
    results=[];errors=[]
    for folder in folders:
        try:results.append(validate(folder))
        except Exception as failure:errors.append({'run':folder.name,'error':repr(failure)})
    with out.open('x') as f:json.dump({'checks':results,'errors':errors,'scope':'Saved CFG, selected Java control events, and observed masking MC/DC witness pairs; not full CFG or infeasibility certification'},f,indent=2)
    print(json.dumps({'runs':len(results),'errors':errors}));sys.exit(bool(errors))
