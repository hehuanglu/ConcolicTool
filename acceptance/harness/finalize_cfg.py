"""Capture post-run checks and scoped counts for a finished fresh M2 CFG run."""
import json
from pathlib import Path
import sys
import run_m0 as h

run=(h.ROOT/sys.argv[1]).resolve();out=(h.ROOT/sys.argv[2]).resolve()
if run.parent!=h.ROOT/'acceptance/runs' or out.parent!=h.ROOT/'acceptance/runs':raise ValueError('Direct run children required')
out.mkdir();checks=[]
h.write(out/'tool-hashes.json',{str(p.relative_to(h.ROOT)):h.sha(p) for p in [
    Path(__file__),h.ROOT/'acceptance/harness/run_m0.py',h.ROOT/'acceptance/harness/run_m2.py',
    h.ROOT/'acceptance/harness/summarize_m2.py',h.ROOT/'acceptance/harness/validate_stage_reports.py',
    h.ROOT/'acceptance/harness/validate_cfg_run.py',h.ROOT/'acceptance/harness/check_cfg_run.py',h.EVIDENCE,
    h.ROOT/'skills/jcat-semantic-change/scripts/check_boundaries.py',
    h.ROOT/'acceptance/harness/test_trace_evidence.py',h.ROOT/'acceptance/harness/test_cfg_evidence.py',
    h.ROOT/'acceptance/harness/test_mcdc_evidence.py']})
def command(name,args,expected=0):
    receipt=h.command(args,h.ROOT,out/name,120)
    checks.append({'check':name,'exitCode':receipt['exitCode'],'expected':expected})

summary=json.loads((run/'summary.json').read_text())
if any(c['exitCode']!=0 for c in summary['checks']):raise ValueError('RUN_HAS_FAILURES; inspect it, do not certify')
pairs=sorted(p.parent.name[:-2] for p in run.glob('*-1/coverage-config.txt'))
base=['primitive-basic','primitive-overflow','ternary-return','logical-assignment']
command('repeat-check',[sys.executable,'-B',h.ROOT/'acceptance/harness/summarize_m2.py',run,out/'repeat.json',*[c for c in pairs if c not in base]])
repeat=json.loads((out/'repeat.json').read_text())
if any(c['differences'] for c in repeat['comparisons']):raise ValueError('CANONICAL_DIFFERENCES')
command('stage-check',[sys.executable,'-B',h.ROOT/'acceptance/harness/validate_stage_reports.py',run,out/'stages.json'])
command('cfg-check',[sys.executable,'-B',h.ROOT/'acceptance/harness/validate_cfg_run.py',run,out/'cfg.json'])
command('source-matches-build',['diff','-qr',h.ROOT/'finaltool/src',run/'build/src'])
command('pom-matches-build',['cmp',h.ROOT/'finaltool/pom.xml',run/'build/pom.xml'])
command('lexical-boundary',[sys.executable,'-B',h.ROOT/'skills/jcat-semantic-change/scripts/check_boundaries.py',h.ROOT/'finaltool/src/main/java/jcat/domain'])
for name,target in [('corpus','corpus'),('spike','spike-results'),('manifest','CORPUS_MANIFEST.md'),('legacy','original-tool/core-engine/cfg/src')]:
    command('preserve-'+name,[sys.executable,'-B',h.EVIDENCE,'verify',h.ROOT/target,h.ROOT/f'acceptance/runs/m2-cfg-before-{name}.json'])
command('seal-run',[sys.executable,'-B',h.EVIDENCE,'snapshot',run,'--output',out/'run-seal.json'])
command('verify-seal',[sys.executable,'-B',h.EVIDENCE,'verify',run,out/'run-seal.json'])
for name in ['m2-cfg-red','m2-cfg-green-1','m2-cfg-green-2','m2-cfg-solver-red','m2-cfg-solver-green','m2-cfg-regression-1','m2-cfg-reference-controls','m2-cfg-stage-checker-red','m2-cfg-stage-checker-green','m2-cfg-trace-controls','m2-cfg-edge-controls','m2-mcdc-red','m2-mcdc-green-1','m2-mcdc-green-2','m2-mcdc-regression-1','m2-mcdc-metadata-diagnostic','m2-mcdc-metadata-red','m2-mcdc-merged-red','m2-mcdc-merged-green','m2-mcdc-green-3','m2-mcdc-controls']:
    command('seal-'+name,[sys.executable,'-B',h.EVIDENCE,'snapshot',h.ROOT/'acceptance/runs'/name,'--output',out/(name+'-seal.json')])
    command('verify-'+name,[sys.executable,'-B',h.EVIDENCE,'verify',h.ROOT/'acceptance/runs'/name,out/(name+'-seal.json')])
reports=[json.loads(p.read_text()) for p in run.glob('*/run-status.json')]
inputs=[i for r in reports for i in r['inputs']]
events=sum(len(p.read_text().splitlines()) for p in run.glob('*/input-*/branch-replay/branch-trace.txt'))
h.write(out/'summary.json',{'checks':checks,'junit':repeat['junit'],'cliRuns':len(reports),'pairs':len(pairs),
    'originalReplays':sum(i['replay']=='PASS' for i in inputs),'instrumentedReplays':sum(i['branchTrace']=='PASS' for i in inputs),
    'selectedControlEvents':events,'canonicalFilePairs':sum(c['filesCompared'] for c in repeat['comparisons']),
    'sourceSha256':h.sha(run/'source-hashes.json'),'harnessSha256':h.sha(Path(__file__)),
    'oracle':'PARTIAL; new fixtures derived, not separately user-reviewed','fullM2':'INCOMPLETE'})
print((out/'summary.json').read_text());sys.exit(any(c['exitCode']!=c['expected'] for c in checks))
