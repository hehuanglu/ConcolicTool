/** Derived Java 11 CFG fixtures; not an amendment to the pinned M0 catalog. */
public class CfgControls {
    public static int defaults(int x) {
        int r=0;
        switch(x) {case 1:r=1;break;default:r=4;case 2:r+=2;}
        return r;
    }
    public static int fallThrough(int x) {
        int r=0;
        switch(x) {case 1:r++;case 2:r+=2;break;default:r=9;}
        return r;
    }
    public static int grouped(int x) {
        int r=0;
        switch(x++) {case 1:case 2:r=10;break;default:r=20;}
        return r+x;
    }
    public static int noDefault(int x) {
        int r=4;
        switch(x) {case 1:r=8;}
        return r;
    }
    public static int shortCircuit(int x) {
        int r=0;
        if(((((((!(((((((x>0) && (__jcat_trace_f1efc503b14dad32.Recorder.booleanValue("src/main/java/CfgControls.java:153/boolean-value/0",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.booleanValue("src/main/java/CfgControls.java:153/boolean-value/0",false) && false))) && (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:152/short-circuit/1",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:152/short-circuit/1",false) && false)) && ((((((++r>0) && (__jcat_trace_f1efc503b14dad32.Recorder.booleanValue("src/main/java/CfgControls.java:156/boolean-value/0",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.booleanValue("src/main/java/CfgControls.java:156/boolean-value/0",false) && false))) && (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:156/mcdc-condition/0",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:156/mcdc-condition/0",false) && false)))) && (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:149/short-circuit/1",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:149/short-circuit/1",false) && false)) || ((((((++r>1) && (__jcat_trace_f1efc503b14dad32.Recorder.booleanValue("src/main/java/CfgControls.java:160/boolean-value/0",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.booleanValue("src/main/java/CfgControls.java:160/boolean-value/0",false) && false))) && (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:160/mcdc-condition/0",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:160/mcdc-condition/0",false) && false))) && (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:148",true) || true)) || (__jcat_trace_f1efc503b14dad32.Recorder.hit("src/main/java/CfgControls.java:148",false) && false)))return r+10;
        return r;
    }
    public static int sameOutput(int x) {
        switch(x) {case 1:return 1;default:return 1;}
    }
    public static int mcdcPair(int x) {
        if (x > 0 && x < 10) return 1;
        return 0;
    }
    public static int nested(int x) {
        int r=0;
        switch(x) {
            case 1:switch(x+1) {case 2:r=4;break;default:return 99;}
                r++;break;
            default:return 7;
        }
        return r;
    }
    public static int selectorException(int x) {
        switch(10/x) {case 1:return 1;default:return 2;}
    }
    public static int whileFlow(int x) {
        int r=0;
        while(r<3) {r++;if(r==2)continue;if(r==3)break;}
        return r+x;
    }
    public static int doFlow(int x) {
        int r=0;
        do {r++;} while(r<3);
        return r+x;
    }
    public static int forFlow(int x) {
        int i=0;int r=0;
        for(;i<3;i++) {if(i==1)continue;r+=i;}
        return r+x;
    }
    public static int labeledLoop(int x) {
        int r=0;int i=0;
        outer: while(i<2) {
            i++;int j=0;
            while(j<2) {j++;if(j==1)continue outer;r+=10;}
            r++;
        }
        return r+i+x;
    }
    public static int labeledBlock(int x) {
        block: {if(x>0)break block;x+=3;}
        return x;
    }
}
