"""Sequential interleaved fresh processes; only authorized synthetic/local fixture copies."""
from pathlib import Path
from collections import Counter
import json, shutil, sys
ROOT=Path(__file__).resolve().parents[3];BASE=Path(__file__).resolve().parent
sys.path.insert(0,str(ROOT/'acceptance/harness'));import run_m0 as h

def metrics(folder, receipt):
    report=json.loads((folder/'run-status.json').read_text())
    config=json.loads((folder/'producer-config.json').read_text())
    events=[json.loads(line) for line in (folder/'exploration-telemetry.jsonl').read_text().splitlines()]
    mode=config['coverage'];groups=[line.split('\t') for line in (folder/('cfg-'+mode+'.txt')).read_text().splitlines() if line.startswith('DECISION_GROUP\t')]
    pair_total=sum(len(g[4].split(',')) for g in groups if g[4]) if mode=='MCDC' else 0
    total=report['coverage']['totalEdgeGoals']+pair_total
    previous_pairs=0;gain_by_query={};first=None;thresholds={str(t):None for t in [25,50,75,100]}
    for e in events:
        if e['event']!='VERIFIED':continue
        gain=e['newGoals']+e['witnessedPairs']-previous_pairs;previous_pairs=e['witnessedPairs']
        gain_by_query[str(e['producerQuery'])]=gain
        if gain and first is None:first=e['elapsedNanos']
        count=e['witnessedEdges']+e['witnessedPairs']
        for t in thresholds:
            if total and count*100>=int(t)*total and thresholds[t] is None:thresholds[t]=e['elapsedNanos']
    phases=json.loads((folder/'phase-times.json').read_text())['nanoseconds']
    replay_times=Counter()
    for input_folder in folder.glob('input-*'):
        for file in input_folder.rglob('*-receipt.txt'):
            if file.name not in ['compile-receipt.txt','replay-receipt.txt']:continue
            fields=dict(line.split('=',1) for line in file.read_text().splitlines() if '=' in line)
            if 'elapsedNanos' in fields:replay_times[file.name.removesuffix('-receipt.txt')]+=int(fields['elapsedNanos'])
    directed=json.loads((folder/'directed-goals.json').read_text()) if (folder/'directed-goals.json').exists() else None
    typed_inputs={json.dumps([json.loads((p/'input-parameters.json').read_text()),json.loads((p/'pre-input-graph.json').read_text())],sort_keys=True) for p in folder.glob('input-*') if p.is_dir()}
    return dict(algorithm=config['explorationAlgorithm'],queries=dict(Counter(q['status'] for q in report['queries'])),
        verifiedInputs=len(report['inputs']),uniqueTypedInputs=len(typed_inputs),totalEdgeGoals=report['coverage']['totalEdgeGoals'],
        totalPairGoals=pair_total,witnessedEdgeGoals=report['coverage']['witnessedEdgeGoals'],witnessedPairGoals=previous_pairs,
        missingEdgeGoals=report['coverage']['unwitnessedEdgeIds'],missingPairGoals=report['coverage']['missingMcdcConditions'],
        boundedAttempts=len(report['boundedPaths']),stages=report['stages'],exploration=report['exploration'],stop=report['explorationStopReason'],
        newGoalsByProducerQuery=gain_by_query,newGoalsPerSolverQuery=(sum(v for k,v in gain_by_query.items() if k!='-1')/len(report['queries']) if report['queries'] else None),
        firstGoalNanos=first,goalThresholdNanos=thresholds,phaseNanos=phases,compileReplayNanos=dict(replay_times),
        telemetryLastNanos=events[-1]['elapsedNanos'] if events else None,processReceipt=receipt,directedLedger=directed)

def main():
    build=BASE/'final-full-v2';out=BASE/'benchmark';out.mkdir()
    r=json.loads((build/'tests/receipt.json').read_text());assert r['exitCode']==0 and not r['timedOut'] and not r['interrupted'] and not any(str(x).startswith('-Dtest=') for x in r['command'])
    expected=json.loads((build/'source-hashes.json').read_text());assert expected=={str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
    cp=str(build/'build/target/classes')+':'+(build/'classpath.txt').read_text().strip();native=ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
    source=out/'project/src/main/java';source.mkdir(parents=True)
    (source/'DirectedBench.java').write_text('''public class DirectedBench {
 public static int nested(int x,int y){if(x>0){if(y>x)return 2;return 1;}if(y<0)return -1;return 0;}
 public static int reconvergent(int x){int n=0;if(x<0)n=1;if(x>0)n=2;return n;}
 public static int switchLoop(int x){int n=0;for(int i=0;i<2;i++){switch(x){case 0:n++;case 1:n+=2;break;default:n--;}}return n;}
 public static int guard(int x,int y){int v=x/y;if(v>0)return 1;return 0;}
 public static int mcdc(boolean a,boolean b,boolean c,boolean d){if((a&&b)||(c&&d))return 1;return 0;}
}''')
    for name in ['M3References.java','M3WrapperMath.java']:shutil.copyfile(ROOT/'acceptance/fixtures'/name,source/name)
    methods=[('nested','DirectedBench#nested(II)I'),('reconvergent','DirectedBench#reconvergent(I)I'),('switchLoop','DirectedBench#switchLoop(I)I'),('guard','DirectedBench#guard(II)I'),('mcdc','DirectedBench#mcdc(ZZZZ)I'),('references','M3References#basic(Ljava/lang/String;)Z'),('identity','M3WrapperMath#integerIdentity(Ljava/lang/Integer;Ljava/lang/Integer;)Z')]
    plans=[]
    for repeat in [1,2]:
        for name,method in methods:
            for mode in ['BRANCH','MCDC']:
                for algorithm in (['prefix-negation','legacy-coverage-directed'] if repeat==1 else ['legacy-coverage-directed','prefix-negation']):
                    case=name+'-'+mode+'-'+algorithm+'-'+str(repeat);dest=out/case
                    plans.append(dict(case=case,method=method,mode=mode,algorithm=algorithm,repeat=repeat,command=list(map(str,['java','-cp',cp,'jcat.cli.PrimitiveCheck',out/'project',source,method,dest,native,mode,'--exploration',algorithm]))))
    h.write(out/'plan.json',plans);h.write(out/'identity.json',dict(sourceInventorySha256=h.sha(build/'source-hashes.json'),fullJUnitReceiptSha256=h.sha(build/'tests/receipt.json'),fixtureHashes={str(p.relative_to(source)):h.sha(p) for p in source.glob('*.java')},conditions='SEQUENTIAL_INTERLEAVED_FRESH_PROCESSES_REVERSED_ORDER_SECOND_REPEAT;SEED0;IDENTICAL_BOUNDS_BUDGETS_NATIVE_TOOLCHAIN',scope='SCOPED_FIXTURES_NOT_POPULATION_PERFORMANCE_CLAIM'))
    records=[]
    for row in plans:
        receipt=h.command(row['command'],ROOT,out/('capture-'+row['case']),240)
        record=dict(case=row['case'],method=row['method'],mode=row['mode'],algorithm=row['algorithm'],repeat=row['repeat'],receipt=receipt)
        folder=out/row['case']
        if (folder/'run-status.json').exists():
            try:record['metrics']=metrics(folder,receipt)
            except Exception as error:record['metricFailure']=str(error)
        records.append(record);h.write(out/'results.json',records);print('BENCHMARK',len(records),len(plans),row['case'],receipt['exitCode'],flush=True)
    # Configuration and denominators must match each pair before comparison.
    comparisons=[]
    for repeat in [1,2]:
        for name,method in methods:
            for mode in ['BRANCH','MCDC']:
                pair=[x for x in records if x['method']==method and x['mode']==mode and x['repeat']==repeat]
                configs=[json.loads((out/x['case']/'producer-config.json').read_text()) for x in pair]
                comparable=[{k:v for k,v in conf.items() if k not in ['algorithmRevision','explorationAlgorithm','explorationArtifact','explorationPolicySha256']} for conf in configs]
                assert comparable[0]==comparable[1],'BENCHMARK_CONFIG_DIFFERENT'
                toolchains=[json.loads((out/x['case']/'producer-toolchain.json').read_text()) for x in pair];assert toolchains[0]==toolchains[1],'BENCHMARK_TOOLCHAIN_DIFFERENT'
                bounds=[json.loads((out/x['case']/'producer-execution-bounds.json').read_text()) for x in pair];assert bounds[0]==bounds[1],'BENCHMARK_ACTUAL_BOUNDS_DIFFERENT'
                denominators=[(x['metrics']['totalEdgeGoals'],x['metrics']['totalPairGoals']) for x in pair];assert denominators[0]==denominators[1]
                snapshots=[{str(p.relative_to(out/x['case']/'snapshot')):h.sha(p) for p in (out/x['case']/'snapshot').rglob('*.java')} for x in pair];assert snapshots[0]==snapshots[1]
                comparisons.append(dict(method=method,mode=mode,repeat=repeat,cases=[x['case'] for x in pair],configurationEqual=True,denominatorEqual=True,sourceEqual=True,toolchainEqual=True,actualBoundsEqual=True))
    h.write(out/'comparison-conditions.json',comparisons)
    assert expected=={str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
    return int(any(x['receipt']['exitCode'] or x['receipt']['timedOut'] or x.get('metricFailure') for x in records))
if __name__=='__main__':sys.exit(main())
