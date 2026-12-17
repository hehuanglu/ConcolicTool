"""Run the pinned CLI matrix in isolated fresh processes from a tested build."""
import argparse
import concurrent.futures
import fnmatch
import json
from pathlib import Path
import shutil
import sys
import run_m0 as h

parser=argparse.ArgumentParser()
parser.add_argument('build_run',type=Path)
parser.add_argument('matrix_run',type=Path)
parser.add_argument('output',type=Path)
parser.add_argument('--workers',type=int,choices=[1,2],default=2)
parser.add_argument('--select',action='append',default=[],metavar='CASE_GLOB',
                    help='Select case names from the pinned matrix; repeat for a union (feedback, not full regression)')
parser.add_argument('--first-repeat',action='store_true',help='Only repeat 1 for feedback; no determinism claim')
parser.add_argument('--plan-only',action='store_true',help='Capture a validated plan without launching Java')
args=parser.parse_args()
build=args.build_run.resolve();matrix=args.matrix_run.resolve();out=args.output.resolve()
if any(p.parent!=h.ROOT/'acceptance/runs' for p in [build,matrix,out]):raise ValueError('Direct run children required')
receipt=json.loads((build/'tests/receipt.json').read_text())
if receipt['exitCode'] or receipt['timedOut'] or receipt['interrupted']:raise ValueError('Successful full test build required')
expected=json.loads((build/'source-hashes.json').read_text())
current={str(p.relative_to(build/'build')):h.sha(p) for p in (build/'build/src').rglob('*') if p.is_file()}
if expected!=current:raise ValueError('Build source changed')
out.mkdir()
cp=str(build/'build/target/classes')+':'+(build/'classpath.txt').read_text().strip()
native=h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
trusted={h.sha(p) for p in (h.ROOT/'acceptance/fixtures').glob('*.java')}|{h.sha(p) for p in (h.ROOT/'corpus').glob('*/*/input.java')}
projects={};jobs=[];fixture_hashes={}
for command_receipt in sorted(matrix.glob('cli-*/receipt.json')):
    previous=json.loads(command_receipt.read_text())
    if previous['exitCode'] or previous['timedOut'] or previous['interrupted']:raise ValueError('Matrix has a failed case')
    old=previous['command']
    if old[:1]!=['java'] or old[3]!='jcat.cli.PrimitiveCheck' or len(old) not in [9,10]:raise ValueError('Unexpected CLI command')
    project=Path(old[4]);source=Path(old[5]);target=Path(old[7])
    if project not in projects:
        fresh=out/project.relative_to(matrix)
        inventory={str(p.relative_to(project)):h.sha(p) for p in project.rglob('*.java')}
        if not inventory or not set(inventory.values())<=trusted:raise ValueError('Matrix fixture differs from repository sources')
        shutil.copytree(project,fresh);projects[project]=fresh;fixture_hashes[str(fresh.relative_to(out))]=inventory
    project_new=projects[project];source_new=project_new/source.relative_to(project);target_new=out/target.relative_to(matrix)
    command=['java','-cp',cp,'jcat.cli.PrimitiveCheck',str(project_new),str(source_new),old[6],str(target_new),str(native),*old[9:]]
    jobs.append((target_new.name,command))
if len(jobs)!=176 or len({n for n,_ in jobs})!=176:raise ValueError('Expected pinned 176-run matrix')
for pattern in args.select:
    if not any(fnmatch.fnmatchcase(name,pattern) for name,_ in jobs):
        raise ValueError('Selection matches no matrix case: '+pattern)
jobs=[job for job in jobs if (not args.select or any(fnmatch.fnmatchcase(job[0],p) for p in args.select))
      and (not args.first_repeat or job[0].endswith('-1'))]
if not jobs:raise ValueError('Empty selection')
selection='FULL_PROFILE' if len(jobs)==176 else 'SELECTED_FEEDBACK'
h.write(out/'producer.json',dict(buildRun=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),
    testReceiptSha256=h.sha(build/'tests/receipt.json'),matrixRun=str(matrix),workers=args.workers,
    selectedRuns=len(jobs),selection=selection,planOnly=args.plan_only,
    scope='Isolated validation orchestration, not M6 worker isolation or performance certification'))
h.write(out/'fixture-hashes.json',fixture_hashes);h.write(out/'plan.json',[dict(name=n,command=c) for n,c in jobs])
if args.plan_only:
    h.write(out/'summary.json',dict(checks=[],plannedRuns=len(jobs),executedRuns=0,
        executionScope=selection,verdict='PLAN_ONLY_NOT_EXECUTED',fullM2='INCOMPLETE'))
    print(json.dumps(dict(plannedRuns=len(jobs),executedRuns=0,verdict='PLAN_ONLY_NOT_EXECUTED')))
    sys.exit(0)
def run(job):
    name,command=job;r=h.command(command,h.ROOT,out/('cli-'+name),240)
    return dict(label='cli-'+name,exitCode=r['exitCode'],timedOut=r['timedOut'],interrupted=r['interrupted'])
with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:checks=list(pool.map(run,jobs))
h.write(out/'summary.json',dict(checks=checks,harnessSha256=h.sha(Path(__file__)),
    executionScope=selection,plannedRuns=len(jobs),executedRuns=len(checks),fullM2='INCOMPLETE'))
print(json.dumps(dict(cliRuns=len(checks),failed=[c for c in checks if c['exitCode'] or c['timedOut'] or c['interrupted']])))
sys.exit(any(c['exitCode'] or c['timedOut'] or c['interrupted'] for c in checks))
