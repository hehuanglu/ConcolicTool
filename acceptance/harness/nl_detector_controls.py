"""Inventory actual exact-build DGN receipts and collect evidence-removal controls.

These are validator control candidates, not independently reviewed detector
triples. Missing positive receipts stay missing; never invent a fault by text.
"""
import argparse,collections,json,shutil
from pathlib import Path
import run_m0 as h
import validate_diagnostic as v
p=argparse.ArgumentParser();p.add_argument('--build',type=Path,required=True);p.add_argument('--output',type=Path,required=True);a=p.parse_args();out=a.output.resolve();out.mkdir()
build=a.build.resolve();accepted=[];events_by_code=collections.defaultdict(list);invalid=[]
for ledger in sorted((build/'raw-replays').rglob('failure-events.jsonl')):
 root=ledger.parent
 if not (root/'run-status.json').is_file():continue
 errors=v.validate(root)
 events=[json.loads(line) for line in ledger.read_text().splitlines() if line]
 if errors:invalid.append(dict(path=str(root),errors=errors,codes=[e['code'] for e in events]));continue
 accepted.append((root,events))
 for e in events:events_by_code[e['code']].append((root,e))
def source_java_hashes(root):
 path=root/'producer-source.json'
 if not path.is_file():return {}
 value=json.loads(path.read_text()).get('files',{})
 return {k:x for k,x in value.items() if k.endswith('.java')}

rows=[]
for code in sorted(v.P1):
 pairs=events_by_code.get(code,[]);row=dict(code=code,status='MISSING_POSITIVE_RECEIPT',positive=None,adjacent=None,missingEvidence=None,independentFaultReview='PENDING')
 if pairs:
  root,event=pairs[0];row['positive']=dict(path=str(root),event=event,eventLedgerSha256=h.sha(root/'failure-events.jsonl'),sourceIdentity=h.sha(root/'producer-source.json') if (root/'producer-source.json').is_file() else None)
  candidates=[(r,e) for r,e in accepted if code not in {x['code'] for x in e} and json.loads((r/'run-status.json').read_text())['stages']['process']=='PASS']
  hashes=source_java_hashes(root)
  matched=next(((r,e) for r,e in candidates if hashes and hashes==source_java_hashes(r)),None)
  neighbor=matched or next(iter(candidates),None)
  if neighbor:row['adjacent']=dict(path=str(neighbor[0]),codes=[e['code'] for e in neighbor[1]],validatorAccepted=True,processPass=True,sameOriginalJavaBytes=matched is not None,detectorAdjacencyReview='PENDING')
  paths=event['evidence']['artifactPaths'];required=next((name for name in paths if (root/name).is_file() and name!='failure-events.jsonl'),None)
  if required:
   control=out/(code+'-missing');shutil.copytree(root,control);(control/required).unlink()
   bundle=control/'producer-bundle.json'
   if bundle.is_file():
    seal=json.loads(bundle.read_text());seal['artifacts'].pop(required,None);bundle.write_text(json.dumps(seal)+'\n')
   errors=v.validate(control);assert errors,'MISSING_EVIDENCE_FALSE_PASS'
   row['missingEvidence']=dict(path=str(control),removed=required,errors=errors,validatorRejected=True)
  row['status']='ACTUAL_RECEIPT_AND_VALIDATOR_CONTROL_CANDIDATES;INDEPENDENT_TRIPLE_REVIEW_PENDING'
 rows.append(row)
h.write(out/'summary.json',dict(schemaVersion=1,build=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),rows=rows,invalidActualReceipts=invalid,observedCodes=len(events_by_code),DGN_1='PARTIAL',policy='NO_MISSING_ARTIFACT_FABRICATION;NO_SYNTHETIC_SIGNAL_AS_REAL_PRODUCT_FAULT;NO_LABEL_UPGRADE'))
print('DETECTOR_RECEIPTS',len(events_by_code),'invalid',len(invalid),flush=True)
