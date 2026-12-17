"""New synthetic API profile from the exact unfiltered tested build, two repeats."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import os,json,shutil,sys
import run_m0 as h
from experience_session import ROOT,BASE,NATIVE

build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();profile=ROOT/'acceptance/profiles/experience-small-v1.json'
data=json.loads(profile.read_text());receipt=json.loads((build/'tests/receipt.json').read_text())
eligible=receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted'] and not any(str(x).startswith('-Dtest=') for x in receipt['command'])
assert eligible,'FULL_JUNIT_REQUIRED'
expected=json.loads((build/'source-hashes.json').read_text());assert expected=={str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
out.mkdir();source=out/'project/src/main/java';source.mkdir(parents=True)
for row in data['cases']:
    original=ROOT/row['fixture'];assert h.sha(original)==row['fixtureSha256']
    if not (source/original.name).exists():shutil.copyfile(original,source/original.name)
cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
h.write(out/'identity.json',dict(profileSha256=h.sha(profile),build=str(build),eligibleForFinalGate=True,
    sourceInventorySha256=h.sha(build/'source-hashes.json'),fullTestReceiptSha256=h.sha(build/'tests/receipt.json'),executionScope='SYNTHETIC_NEW_API_GATE_NOT_DATA_RUN'))
def run(item):
    row,repeat=item;name=row['id']+'-'+str(repeat)
    r=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',out/'project',source,row['method'],out/name,NATIVE,row['mode']],ROOT,out/('capture-'+name),240)
    result=dict(id=name,exitCode=r['exitCode'],timedOut=r['timedOut'],interrupted=r['interrupted'])
    print(json.dumps(result),flush=True);return result
with ThreadPoolExecutor(max_workers=2) as pool:checks=list(pool.map(run,[(row,repeat) for repeat in [1,2] for row in data['cases']]))
h.write(out/'summary.json',dict(checks=checks,eligibleForFinalGate=True,profileSha256=h.sha(profile)))
sys.exit(any(c['exitCode'] or c['timedOut'] or c['interrupted'] for c in checks))
