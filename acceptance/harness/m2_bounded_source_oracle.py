"""Original Java proof witness for paths intentionally beyond the M2 loop bound."""
from pathlib import Path
import shutil
import sys
import run_m0 as h
import change_session as capture

ROOT=h.ROOT;BASE=ROOT/'acceptance/runs/m2-closure-20260927'
if len(sys.argv)==1:
    result,code=capture.run(ROOT,str((BASE/'bounded-source-oracle-capture').relative_to(ROOT)),
        ['acceptance/harness/m2_bounded_source_oracle.py','acceptance/fixtures/BoundedQueue.java',*capture.TOOLS],
        [sys.executable,'-B','acceptance/harness/m2_bounded_source_oracle.py','child'],90)
    print(result['status'],code);sys.exit(code)
out=BASE/'bounded-source-oracle';out.mkdir()
shutil.copyfile(ROOT/'acceptance/fixtures/BoundedQueue.java',out/'BoundedQueue.java')
h.write(out/'oracle-spec.json',dict(inputs=[-2147483648,-1,0,1,2147483647],negative='-1 for both methods',
    zero={'value':0,'exception':10},positive={'value':1,'exception':'java.lang.ArithmeticException'},
    loop='FOUR_BODY_ITERATIONS_FOR_NEGATIVE_INPUT;NOT_A_COMPLETED_M2_BOUND_THREE_WITNESS',
    review='SOURCE_AND_JAVA11_UNDER_TECHNICAL_DELEGATION'))
source='''public class Oracle {
 static int count;static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError();count++;}
 public static void main(String[] args){
  for(int x:new int[]{Integer.MIN_VALUE,-1,0,1,Integer.MAX_VALUE}){
   eq(x<0?-1:x==0?0:1,BoundedQueue.value(x));
   if(x<=0)eq(x<0?-1:10,BoundedQueue.exception(x));
   else {try{BoundedQueue.exception(x);throw new AssertionError("missing target exception");}
    catch(ArithmeticException target){count++;}}
  }System.out.println("ORIGINAL_JAVA_BOUNDED_SOURCE_ASSERTIONS="+count);
 }}'''
(out/'Oracle.java').write_text(source)
r=h.command(['javac','--release','11','-proc:none','-d',out/'classes',out/'BoundedQueue.java',out/'Oracle.java'],ROOT,out/'compile',30)
assert r['exitCode']==0 and not r['timedOut']
r=h.command(['java','-cp',out/'classes','Oracle'],ROOT,out/'replay',30)
assert r['exitCode']==0 and not r['timedOut']
(out/'BadOracle.java').write_text('public class BadOracle {public static void main(String[] args){if(BoundedQueue.value(-1)!=0)throw new AssertionError("wrong oracle rejected");}}')
r=h.command(['javac','--release','11','-proc:none','-cp',out/'classes','-d',out/'bad-classes',out/'BadOracle.java'],ROOT,out/'bad-compile',30)
assert r['exitCode']==0 and not r['timedOut']
r=h.command(['java','-cp',str(out/'bad-classes')+':'+str(out/'classes'),'BadOracle'],ROOT,out/'bad-replay',30)
assert r['exitCode']!=0 and not r['timedOut'] and 'wrong oracle rejected' in (out/'bad-replay/stderr.txt').read_text()
print('10_ORIGINAL_SOURCE_ASSERTIONS_AND_NEGATIVE_CONTROL;NO_BOUNDED_COVERAGE_UPGRADE')
