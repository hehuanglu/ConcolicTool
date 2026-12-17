"""Fresh unchanged bounded-source oracle and its wrong-oracle negative control."""
from pathlib import Path
import json,shutil,sys
import run_m0 as h
out=Path(sys.argv[1]).resolve();out.mkdir();old=h.ROOT/'acceptance/runs/m2-closure-20260927/bounded-source-oracle'
for name in ['BoundedQueue.java','Oracle.java','BadOracle.java','oracle-spec.json']:shutil.copyfile(old/name,out/name)
assert h.sha(out/'BoundedQueue.java')==h.sha(h.ROOT/'acceptance/fixtures/BoundedQueue.java'),'SOURCE_ORACLE_CHANGED'
r=h.command(['javac','--release','11','-proc:none','-d',out/'classes',out/'BoundedQueue.java',out/'Oracle.java',out/'BadOracle.java'],h.ROOT,out/'compile',60);assert r['exitCode']==0 and not r['timedOut']
r=h.command(['java','-cp',out/'classes','Oracle'],h.ROOT,out/'replay',60);assert r['exitCode']==0 and 'ORIGINAL_JAVA_BOUNDED_SOURCE_ASSERTIONS=10' in (out/'replay/stdout.txt').read_text()
bad=h.command(['java','-cp',out/'classes','BadOracle'],h.ROOT,out/'negative-replay',60);assert bad['exitCode']!=0 and not bad['timedOut'] and 'wrong oracle rejected' in (out/'negative-replay/stderr.txt').read_text()
h.write(out/'identity.json',dict(sourceSha256=h.sha(out/'BoundedQueue.java'),oracleSha256=h.sha(out/'Oracle.java'),negativeOracleSha256=h.sha(out/'BadOracle.java'),oracleSpecSha256=h.sha(out/'oracle-spec.json'),copiedFrom=str(old),policy='FRESH_ORIGINAL_SOURCE_ASSERTIONS;JCAT_LOOP_BOUND_REMAINS_THREE;NO_BOUNDED_COMPLETION_CLAIM'))
print('FRESH_BOUNDED_SOURCE_ORACLE_AND_NEGATIVE_CONTROL_PASS')
