"""Actual CLI String16 partial receipts and independent corruption controls."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
import validate_cfg_run as cfg
import validate_stage_reports as stages
import validate_producer_bundle as producer
import validate_diagnostic as diagnostic
source=Path(sys.argv[1]).resolve();out=Path(sys.argv[2]).resolve();out.mkdir()
roots=sorted(source.glob('string-bound-*/run'));assert len(roots)==2,'TWO_MODES_REQUIRED'
rows=[]
def check(root):
 cfg.validate(root);stages.validate(root/'run-status.json');producer.check(root)
 errors=diagnostic.validate(root);assert not errors,errors
for index,root in enumerate(roots):
 check(root);status=json.loads((root/'run-status.json').read_text());assert status['stages']['process']=='PASS'
 assert len(status['boundedPaths'])==1 and status['boundedPaths'][0]['reason']=='STRING_BOUND'
 assert all(status['boundedPaths'][0][stage]=='NOT_RUN' for stage in ['materialization','compile','replay','branchTrace','driver','oracle'])
 assert (root.parent/'independent-java-oracle.txt').read_text()=='length=17\nlastUtf16=0000\nexception=NONE\n'
 rows.append(dict(label='valid-mode-'+str(index),expectedValid=True,passed=True,root=str(root),oracleSha256=h.sha(root.parent/'independent-java-oracle.txt')))
def report_mutation(root,key,value):
 path=root/'run-status.json';r=json.loads(path.read_text());r['boundedPaths'][0][key]=value;path.write_text(json.dumps(r))
for label,mutate in [
 ('bounded-driver-pass',lambda r:report_mutation(r,'driver','PASS')),
 ('unknown-bound-reason',lambda r:report_mutation(r,'reason','ANY_BOUND')),
 ('wrong-string-budget',lambda r:(r/'bounded-0/bound.txt').write_text((r/'bounded-0/bound.txt').read_text().replace('stringBound=16','stringBound=17'))),
 ('wrong-container-receipt',lambda r:(r/'bounded-0/bound.txt').write_text((r/'bounded-0/bound.txt').read_text().replace('stringBound=16','containerBound=8'))),
 ('missing-bound',lambda r:(r/'bounded-0/bound.txt').unlink()),
 ('fabricated-outcome',lambda r:(r/'bounded-0/values.txt').write_text((r/'bounded-0/values.txt').read_text()+'outcome=VALUE\n')),
 ('fabricated-replay',lambda r:(r/'bounded-0/JcatReplay.java').write_text('fake replay\n')),
]:
 root=out/label;shutil.copytree(roots[0],root);mutate(root)
 errors=[]
 for name,fn in [('cfg',lambda:cfg.validate(root)),('stage',lambda:stages.validate(root/'run-status.json'))]:
  try:fn()
  except (AssertionError,OSError,ValueError,KeyError) as e:errors.append(name+':'+str(e))
 assert len(errors)==2,'BOUND_CONTROL_ACCEPTED: '+label
 rows.append(dict(label=label,expectedValid=False,passed=True,errors=errors,sourceRoot=str(roots[0])))
h.write(out/'summary.json',dict(status='STRING_BOUND_CONTROLS_PASS',checks=rows,bounds='STRING16_UNCHANGED',scope='PRODUCER_PARTIAL_NOT_JAVA_OUTCOME_CREDIT;CORRUPTED_COPIES_NOT_PRODUCT_INCIDENTS'))
print(json.dumps(dict(checks=len(rows),status='PASS')))
