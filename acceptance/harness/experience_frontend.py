"""Local frontend on a requested free port without mutating an existing build."""
from pathlib import Path
import json,os,sys
import run_m0 as h
from experience_session import BASE,ROOT,NATIVE
sys.path.insert(0,str(ROOT/'finaltool/tools'))
import serve_frontend as f

build=Path(sys.argv[1]).resolve();port=int(sys.argv[2]);session=BASE/('frontend-port-'+str(port));session.mkdir()
receipt=json.loads((build/'tests/receipt.json').read_text())
assert receipt['exitCode']==0 and not receipt['timedOut'] and not receipt['interrupted']
cp=str(build/'build/target/classes')+os.pathsep+(build/'classpath.txt').read_text().strip()
classes=session/'adapter-classes';classes.mkdir()
r=h.command(['javac','--release','11','-proc:none','-cp',cp,'-d',classes,ROOT/'finaltool/tools/java/jcat/frontend/UploadMethods.java'],ROOT,session/'adapter-compile',60)
assert r['exitCode']==0 and not r['timedOut']
cp=str(classes)+os.pathsep+cp
server=f.ThreadingHTTPServer(('127.0.0.1',port),f.Handler)
server.frontend=f.Frontend(session,cp,NATIVE)
h.write(session/'identity.json',dict(pid=os.getpid(),port=port,build=str(build),classPath=cp,
    sourceInventorySha256=h.sha(build/'source-hashes.json'),scope='DEVELOPMENT_FRONTEND_NOT_FROZEN_DATA_EVALUATION'))
print('FRONTEND=http://127.0.0.1:'+str(port),flush=True)
try:server.serve_forever()
finally:
    server.server_close();server.frontend.executor.shutdown(wait=True)
