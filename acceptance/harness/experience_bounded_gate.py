"""Fresh bounded-only synthetic attempts and corrupt-prefix controls; never data."""
from pathlib import Path
import json,os,shutil,sys
import run_m0 as h
from experience_session import ROOT,BASE,NATIVE

build=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
assert json.loads((build/'tests/receipt.json').read_text())['exitCode']==0
expected=json.loads((build/'source-hashes.json').read_text())
assert expected=={str(p.relative_to(ROOT/'finaltool')):h.sha(p) for p in (ROOT/'finaltool/src').rglob('*') if p.is_file()}
source=out/'project/src/main/java';source.mkdir(parents=True)
original=BASE/'bounded-extractor-feedback/project/src/main/java/ExperienceBounded.java'
shutil.copyfile(original,source/original.name)
cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
for mode in ['BRANCH','MCDC']:
    receipt=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',out/'project',source,
        'ExperienceBounded#f(I)I',out/mode,NATIVE,mode],ROOT,out/('process-'+mode),240)
    assert not receipt['exitCode'] and not receipt['timedOut'] and not receipt['interrupted']
controls=h.command([sys.executable,'-B',ROOT/'acceptance/harness/test_experience_bounded.py',out,out/'controls'],ROOT,out/'control-command',180)
h.write(out/'identity.json',dict(build=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),
    fullTestReceiptSha256=h.sha(build/'tests/receipt.json'),fixtureSha256=h.sha(original),
    scope='ISOLATED_SYNTHETIC_BOUND_ONLY_GATE_NOT_DATA;NO_INFEASIBILITY_OR_ORACLE_PASS_CLAIM'))
sys.exit(controls['exitCode'] or int(controls['timedOut']))
