"""Attach hash-checked historical same-input diagnostic Java evidence only.

Never executes a saved command, caches a replay result for a new invocation, or
upgrades the failed run. An internal first-divergence probe stays missing.
"""
from pathlib import Path
import hashlib
from nl_model_link import LinkError
from validate_replay_contract import read,check

ROOT=Path(__file__).resolve().parents[2]
def local(name):
    p=Path(name)
    if p.is_absolute() or '..' in p.parts or '\\' in name: raise LinkError('Java sidecar path')
    p=ROOT/p
    if not p.is_file() or any(x.is_symlink() for x in [p,*p.parents] if x.is_relative_to(ROOT)): raise LinkError('missing Java sidecar artifact: '+name)
    return p
def attach(root,packet,sidecar_path):
    sidecar_path=Path(sidecar_path).resolve();sidecar=read(sidecar_path)
    if sidecar.get('schemaVersion')!=1 or sidecar.get('scope')!='DIAGNOSTIC_ONLY_NO_COVERAGE_CREDIT': raise LinkError('Java sidecar schema/scope')
    if sidecar.get('runId')!=packet['runId'] or sidecar.get('queryId')!=packet['queryId']: raise LinkError('Java sidecar run/query disagreement')
    if sidecar.get('typedGraphSha256')!=packet['evidenceHashes'].get('prefix-input-graph.json'): raise LinkError('Java sidecar exact input disagreement')
    source=read(root/'producer-source.json')['files']
    if not sidecar.get('source') or any(source.get(name)!=digest for name,digest in sidecar['source'].items()): raise LinkError('Java sidecar source disagreement')
    artifacts=sidecar.get('artifacts')
    if not isinstance(artifacts,dict) or not artifacts: raise LinkError('Java sidecar missing artifacts')
    for name,digest in artifacts.items():
        if hashlib.sha256(local(name).read_bytes()).hexdigest()!=digest: raise LinkError('Java sidecar artifact hash disagreement: '+name)
    originals=[local(name).parent for name in artifacts if name.endswith('/java-original/pre-input-graph.json')]
    instrumented=[local(name).parent for name in artifacts if name.endswith('/java-instrumented/pre-input-graph.json')]
    if len(originals)!=1 or len(instrumented)!=1: raise LinkError('Java sidecar invocation ownership')
    pre=packet['inputGraph'];original=originals[0];instrument=instrumented[0]
    for folder in (original,instrument):
        consumed=['pre-input-graph.json','expected-post-graph.json','replay-contract.json','actual-post-state.json','post-state-verdict.txt',
            'pre-input-contract.json','actual-pre-state.json','JcatReplay.java','compile-stdout.txt','compile-stderr.txt','replay-stdout.txt','replay-stderr.txt']
        if folder==instrument:
            consumed+=['branch-trace.txt','expected-control-trace.txt','arithmetic-trace.txt','expected-arithmetic-trace.txt',
                'boolean-value-trace.txt','expected-boolean-value-trace.txt','evaluation-trace.txt','expected-evaluation-trace.txt','trace-verdict.txt']
        if any(str((folder/name).relative_to(ROOT)) not in artifacts for name in consumed):raise LinkError('unsealed Java observation/trace')
        if read(folder/'pre-input-graph.json')!=pre: raise LinkError('Java invocation input disagreement')
        check(folder,required_schema=3)
        for stage in ('compile','replay'):
            receipt=local(str((folder/(stage+'-receipt.txt')).relative_to(ROOT)))
            if str(receipt.relative_to(ROOT)) not in artifacts: raise LinkError('unsealed Java invocation receipt')
            data=dict(line.split('=',1) for line in receipt.read_text().splitlines() if '=' in line)
            if data.get('exit')!='0' or data.get('finished')!='true' or data.get('failureKind')!='NONE': raise LinkError('incomplete Java invocation')
    if read(original/'actual-post-state.json')!=read(instrument/'actual-post-state.json'): raise LinkError('original/instrumented outcome disagreement')
    for kind,expected in [('branch','control'),('arithmetic','arithmetic'),('boolean-value','boolean-value'),('evaluation','evaluation')]:
        if (instrument/(kind+'-trace.txt')).read_text()!=(instrument/('expected-'+expected+'-trace.txt')).read_text():raise LinkError('Java selected trace disagreement')
    if not (instrument/'trace-verdict.txt').read_text().startswith('PASS_SELECTED_CONTROL_EVENTS'):raise LinkError('Java trace verdict')
    packet['java']={'JAVA_ORIGINAL':dict(status='SAVED_MATCHING_INVOCATION_LINKED',path=str(original.relative_to(ROOT))),
                    'JAVA_INSTRUMENTED':dict(status='SAVED_SELECTED_TRACES_LINKED',path=str(instrument.relative_to(ROOT)))}
    packet['missing']=[m for m in packet['missing'] if m not in ('candidate/JAVA_ORIGINAL','candidate/JAVA_INSTRUMENTED')]
    packet['missing'].append('candidate/internal-first-divergence-Java-probe')
    packet['savedJavaLink']={'path':str(sidecar_path.relative_to(ROOT)) if sidecar_path.is_relative_to(ROOT) else str(sidecar_path),'sha256':hashlib.sha256(sidecar_path.read_bytes()).hexdigest(),
        'scope':'HISTORICAL_SAME_SOURCE_SAME_INPUT_DIAGNOSTIC_EVIDENCE;NO_CURRENT_BUILD_EXECUTION_OR_COVERAGE_CREDIT',
        'internalFirstDivergenceJavaProbe':'NOT_PRODUCED','artifactsChecked':len(artifacts)}
    packet['diagnosis']='DIA-002'
    packet['nextProbe']='Add an independently observed probe at the exact internal first-divergence node/occurrence; saved same-input Java evidence already covers the enclosing selected control.'
    return packet
