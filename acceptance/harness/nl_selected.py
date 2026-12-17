"""Serial selected diagnostic attempts from an explicit build and local manifest."""
import argparse
import json
import os
from pathlib import Path
import shutil
import sys
import run_m0 as h
import validate_producer_bundle as producer
import validate_stage_reports as stages
import validate_cfg_run as cfg

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--build',type=Path,required=True)
    p.add_argument('--manifest',type=Path,required=True)
    p.add_argument('--output',type=Path,required=True)
    p.add_argument('--ids',nargs='+',required=True)
    args=p.parse_args();build=args.build.resolve();out=args.output.resolve()
    assert out.is_relative_to(h.ROOT/'acceptance/runs')
    manifest=json.loads(args.manifest.read_text());out.mkdir()
    cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
    records=[]
    for ident in args.ids:
        row=next(r for r in manifest['declarations'] if r.get('id')==ident)
        target=out/ident;target.mkdir();project=target/'project';shutil.copytree(row['project'],project)
        source=project/Path(row['sourceRoot']).relative_to(row['project'])
        h.write(target/'source-hashes.json',{str(p.relative_to(project)):h.sha(p) for p in project.rglob('*.java')})
        for mode in ['BRANCH','MCDC']:
            case=target/mode;case.mkdir();output=case/'output'
            r=h.command(['java','-cp',cp,'jcat.cli.PrimitiveCheck',project,source,row['selector'],output,
                h.ROOT/'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin',mode],h.ROOT,case/'process',240)
            errors=[];checks={}
            for name,fn in [('producer',producer.check),('stage',lambda f:stages.validate(f/'run-status.json')),('cfg',cfg.validate)]:
                try:checks[name]=fn(output)
                except (AssertionError,ValueError,KeyError,OSError,TypeError) as error:errors.append(name+': '+str(error))
            if r['exitCode'] or r['timedOut'] or r['interrupted']:errors.append('PROCESS_FAILED')
            records.append(dict(id=ident,mode=mode,receipt=r,checks=checks,errors=errors));print(ident,mode,errors,flush=True)
    h.write(out/'summary.json',dict(status='DIAGNOSTIC_FEEDBACK_ONLY_NOT_CAMPAIGN',records=records,build=str(build),sourceInventorySha256=h.sha(build/'source-hashes.json'),manifestSha256=h.sha(args.manifest),load=os.getloadavg()))
    return 0  # Complete attempt inventory is saved even when the product fails.

if __name__=='__main__':sys.exit(main())
