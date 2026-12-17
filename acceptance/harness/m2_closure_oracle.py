"""Original Java 11 oracle for source-owned uninitialized-local fixtures."""
from pathlib import Path
import shutil
import sys
import run_m0 as h
import change_session as capture

ROOT=Path(__file__).resolve().parents[2]
BASE=ROOT/'acceptance/runs/m2-closure-20260927'
if len(sys.argv)==1:
    report,code=capture.run(ROOT,str((BASE/'original-oracle-capture').relative_to(ROOT)),
        ['acceptance/harness/m2_closure_oracle.py','acceptance/fixtures/UninitializedLocals.java',
         'acceptance/M2_CLOSURE_CHANGE.md',*capture.TOOLS],
        [sys.executable,'-B','acceptance/harness/m2_closure_oracle.py','child'],120)
    print(report['status'],code)
    sys.exit(code)
out=BASE/'original-oracle';out.mkdir()
shutil.copyfile(ROOT/'acceptance/fixtures/UninitializedLocals.java',out/'UninitializedLocals.java')
java='''public class Oracle {
    static int assertions;
    static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);assertions++;}
    public static void main(String[] args){
        for(int x:new int[]{-1,0,1,128,Integer.MIN_VALUE,Integer.MAX_VALUE}){
            eq(x>0?7:9,UninitializedLocals.branch(x));
            eq((x+1)+2+(x+1),UninitializedLocals.fragments(x));
            eq(1+x,UninitializedLocals.forBlank(x));
            eq((byte)x+(short)x+(char)x+(x>0?1:0),UninitializedLocals.narrow(x));
            eq(3+x,UninitializedLocals.scopes(x));
            eq(x+(x+1),UninitializedLocals.loopBlank(x));
            eq(x>0?7:9,UninitializedLocals.blankFinal(x));
        }
        System.out.println("ORIGINAL_JAVA_ORACLE_ASSERTIONS="+assertions);
    }
}
'''
(out/'Oracle.java').write_text(java)
for label,args in [('compile',['javac','--release','11','-proc:none','-d',out/'classes',out/'UninitializedLocals.java',out/'Oracle.java']),
                   ('replay',['java','-cp',out/'classes','Oracle'])]:
    r=h.command(args,ROOT,out/label,30)
    assert r['exitCode']==0 and not r['timedOut']
invalid=out/'invalid';invalid.mkdir()
(invalid/'Invalid.java').write_text('public class Invalid {static int f(int x){int y;if(x>0)y=1;return y;}}')
r=h.command(['javac','--release','11','-proc:none','-d',invalid/'classes',invalid/'Invalid.java'],ROOT,invalid/'compile',30)
assert r['exitCode']!=0 and 'might not have been initialized' in (invalid/'compile/stderr.txt').read_text()
print('42_ORIGINAL_JAVA_ASSERTIONS_AND_INVALID_READ_CONTROL')
