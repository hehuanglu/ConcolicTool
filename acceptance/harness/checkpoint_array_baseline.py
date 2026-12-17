"""Reproduce root-length red on the preserved pre-repair implementation, fresh build."""
import json,shutil,sys
import checkpoint_session as s
import run_m0 as h
import change_session as c
label='array-root-red-v2';old=s.BASE/'array-root-red/build/src/main/java/jcat/domain/PrimitiveExecution.java'
if len(sys.argv)==1:
 inputs=s.inputs()+[str(old.relative_to(s.ROOT))]
 report,code=c.run(s.ROOT,str((s.BASE/(label+'-capture')).relative_to(s.ROOT)),inputs,[sys.executable,'-B',__file__,'child'],660)
 print(report['status'],code);sys.exit(code)
out=s.BASE/label;out.mkdir();build=out/'build';shutil.copytree(s.ROOT/'finaltool/src',build/'src');shutil.copyfile(s.ROOT/'finaltool/pom.xml',build/'pom.xml')
shutil.copyfile(old,build/'src/main/java/jcat/domain/PrimitiveExecution.java');(out/'raw-replays').mkdir()
h.write(out/'baseline-substitution.json',dict(source=str(old),sha256=h.sha(old),reason='Preserved source before root-length repair; corrected test starts from nonnull aliased seed; never mutate original evidence'))
r=h.command(['mvn','-o','-f',build/'pom.xml','-Dmaven.repo.local='+str(s.BASE/'dependency-cache'),'-Djcat.corpus='+str(s.ROOT/'corpus'),'-Djcat.native='+str(s.NATIVE),'-Djcat.checkpoint.evidence='+str(out/'raw-replays'),'-Dtest=ArrayRootLengthTest','test'],s.ROOT,out/'tests',600)
sys.exit(r['exitCode'] or int(r['timedOut']))
