"""Consolidated reviewed checkpoint profile; ineligible builds stay explicitly diagnostic."""
import argparse,concurrent.futures,json,shutil,sys
from pathlib import Path
import run_m0 as h
p=argparse.ArgumentParser();p.add_argument('build_phase',type=Path);p.add_argument('output',type=Path);p.add_argument('--diagnostic-ineligible',action='store_true');a=p.parse_args()
build=a.build_phase.resolve();out=a.output.resolve();root=h.ROOT
profile=root/'acceptance/profiles/reference-string-array-v1.json';data=json.loads(profile.read_text())
receipt=json.loads((build/'tests/receipt.json').read_text());eligible=receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted'] and not any(str(x).startswith('-Dtest=') for x in receipt['command'])
if not eligible and not a.diagnostic_ineligible:raise ValueError('FULL_JUNIT_GATE_NOT_ELIGIBLE')
assert json.loads((build/'source-hashes.json').read_text())=={str(x.relative_to(build/'build')):h.sha(x) for x in (build/'build/src').rglob('*') if x.is_file()},'BUILD_SOURCE_CHANGED'
assert {str(x.relative_to(root/'finaltool')):h.sha(x) for x in (root/'finaltool/src').rglob('*') if x.is_file()}==json.loads((build/'source-hashes.json').read_text()),'CURRENT_SOURCE_DIFFERS'
out.mkdir(parents=True);source=out/'project/src/main/java';source.mkdir(parents=True)
for row in data['cases']:
 original=root/row['fixture'];assert h.sha(original)==row['fixtureSha256'],'PROFILE_FIXTURE_CHANGED'
 if not (source/original.name).exists():shutil.copyfile(original,source/original.name)
cp=str(build/'build/target/classes')+':'+(build/'classpath.txt').read_text().strip();native=root/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
h.write(out/'identity.json',dict(profileSha256=h.sha(profile),build=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),fullTestReceiptSha256=h.sha(build/'tests/receipt.json'),eligibleForFinalGate=eligible,executionScope='REVIEWED_FULL_CHECKPOINT_PROFILE' if eligible else 'COMPLETE_CHECKPOINT_DIAGNOSTIC_ON_INELIGIBLE_BUILD',fixtureHashes={r['fixture']:r['fixtureSha256'] for r in data['cases']}))
jobs=[(row,repeat) for repeat in [1,2] for row in data['cases']]
def run(item):
 row,repeat=item;name=row['id']+'-'+str(repeat)
 r=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',out/'project',source,row['method'],out/name,native,row['mode']],root,out/('capture-'+name),240)
 return dict(id=name,exitCode=r['exitCode'],timedOut=r['timedOut'],interrupted=r['interrupted'])
with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
 checks=[]
 for i,r in enumerate(pool.map(run,jobs)):
  checks.append(r)
  if i%10==0:print(json.dumps(dict(completed=len(checks),total=len(jobs),latest=r)),flush=True)
h.write(out/'summary.json',dict(checks=checks,eligibleForFinalGate=eligible,checkpointClosure='PENDING_MANDATORY_GATES',profileSha256=h.sha(profile)))
print(json.dumps(dict(runs=len(checks),failed=[x for x in checks if x['exitCode'] or x['timedOut'] or x['interrupted']])));sys.exit(any(x['exitCode'] or x['timedOut'] or x['interrupted'] for x in checks))
