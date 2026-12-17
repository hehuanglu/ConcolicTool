"""Validate independent Boolean/divisor/control event joins and evaluation order."""
import json
from pathlib import Path
import re
import sys
import run_m0 as h

EVENT=re.compile(r'^(.*?/divisor-nonzero/0)=(true|false):')

def check(folder):
    status=json.loads((folder/'run-status.json').read_text())
    sites=set();booleans=set();static_controls=set()
    source_ids={line.split('\t')[0] for line in (folder/'cfg-source-map.txt').read_text().splitlines()}
    mode=dict(line.split('=',1) for line in (folder/'coverage-config.txt').read_text().splitlines())['coverage']
    node_ids={line.split('\t')[1] for line in (folder/('cfg-'+mode+'.txt')).read_text().splitlines() if line.startswith('NODE\t')}
    for line in (folder/'instrumented-source/branch-sites.txt').read_text().splitlines()[1:]:
        parts=line.split('\t')
        if len(parts)==4 and '/divisor-nonzero/' in parts[0]:sites.add(parts[0])
        elif len(parts)==4 and '/boolean-value/' in parts[0]:booleans.add(parts[0])
        elif len(parts)==4:static_controls.add(parts[0])
        elif parts[0]=='SWITCH_ALTERNATIVE':static_controls.add(parts[1])
    assert sites|booleans <= source_ids,'EVENT_SOURCE_IDENTITY'
    count=0;boolean_count=0;evaluation_count=0
    for item in status['inputs']:
        path=folder/item['id'];trace=path/'branch-replay'
        declared=set((trace/'selected-arithmetic-sites.txt').read_text().splitlines())
        assert declared==sites,'ARITHMETIC_SITE_OWNERSHIP'
        selected_boolean=set((trace/'selected-boolean-value-sites.txt').read_text().splitlines())
        controls=set((trace/'selected-control-sites.txt').read_text().splitlines())
        assert selected_boolean==booleans,'BOOLEAN_SITE_OWNERSHIP'
        assert controls<=static_controls and controls<=source_ids,'CONTROL_SITE_OWNERSHIP'
        expected=[]
        for line in (path/'model-trace.txt').read_text().splitlines():
            match=EVENT.match(line)
            if match and match[1] in sites:expected.append(match[1]+'='+match[2])
        actual=(trace/'arithmetic-trace.txt').read_text().splitlines()
        assert actual==expected,'ARITHMETIC_MODEL_TRACE_JOIN'
        assert actual==(trace/'expected-arithmetic-trace.txt').read_text().splitlines(),'ARITHMETIC_EXPECTATION'
        assert [str(i)+'\t'+line for i,line in enumerate(actual)]==(
            trace/'arithmetic-evaluations.txt').read_text().splitlines(),'ARITHMETIC_EVALUATION_ORDINAL'
        assert (trace/'trace-verdict.txt').read_text().startswith('PASS_SELECTED_CONTROL_EVENTS'),'ARITHMETIC_REPLAY_VERDICT'
        channels={'CONTROL':controls,'ARITHMETIC':sites,'BOOLEAN_VALUE':booleans}
        assert sum(map(len,channels.values()))==len(set().union(*channels.values())),'AMBIGUOUS_EVENT_CHANNEL'
        expected_merged=[];expected_boolean=[]
        for line in (path/'model-trace.txt').read_text().splitlines():
            match=re.match(r'^(.*?)=(true|false):',line)
            if not match:
                assert line in source_ids|node_ids,'INVALID_MODEL_EVENT_OR_EXECUTED_NODE'
                continue
            event=match[1]+'='+match[2]
            for channel,ids in channels.items():
                if match[1] in ids:
                    expected_merged.append(channel+'\t'+event)
                    if channel=='BOOLEAN_VALUE':expected_boolean.append(event)
        actual_boolean=(trace/'boolean-value-trace.txt').read_text().splitlines()
        assert actual_boolean==expected_boolean==(trace/'expected-boolean-value-trace.txt').read_text().splitlines(),'BOOLEAN_MODEL_TRACE_JOIN'
        merged=(trace/'evaluation-trace.txt').read_text().splitlines()
        assert merged==expected_merged==(trace/'expected-evaluation-trace.txt').read_text().splitlines(),'MERGED_MODEL_EVALUATION_ORDER'
        assert [str(i)+'\t'+line for i,line in enumerate(merged)]==(trace/'evaluation-ordinals.txt').read_text().splitlines(),'MERGED_EVALUATION_ORDINAL'
        for channel,filename in [('CONTROL','branch-trace.txt'),('ARITHMETIC','arithmetic-trace.txt'),('BOOLEAN_VALUE','boolean-value-trace.txt')]:
            projected=[line.split('\t',1)[1] for line in merged if line.startswith(channel+'\t')]
            assert projected==(trace/filename).read_text().splitlines(),'CHANNEL_PROJECTION'
        control=(trace/'branch-trace.txt').read_text().splitlines()
        assert [str(i)+'\t'+line for i,line in enumerate(control)]==(trace/'control-evaluations.txt').read_text().splitlines(),'CONTROL_EVALUATION_ORDINAL'
        count+=len(actual)
        boolean_count+=len(actual_boolean);evaluation_count+=len(merged)
    return dict(run=folder.name,inputs=len(status['inputs']),arithmeticEvents=count,
                booleanEvents=boolean_count,evaluationEvents=evaluation_count,
                verdict='CONSISTENT_NOT_CERTIFIED')

def validate(run):
    records=[check(path.parent) for path in sorted(run.glob('*/run-status.json'))]
    assert records,'MISSING_ARITHMETIC_PROFILE'
    return dict(schemaVersion=1,records=records,runs=len(records),
                arithmeticEvents=sum(r['arithmeticEvents'] for r in records),
                booleanEvents=sum(r['booleanEvents'] for r in records),
                evaluationEvents=sum(r['evaluationEvents'] for r in records),
                checkerSha256=h.sha(Path(__file__)),verdict='CONSISTENT_NOT_CERTIFIED')

if __name__=='__main__':
    h.write(Path(sys.argv[2]),validate(Path(sys.argv[1])))
    print('ARITHMETIC_TRACE_JOIN_AND_ORDINALS_VALIDATED')
