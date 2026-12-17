/** Derived M2 Java 11 oracle fixtures; not a replacement for the pinned corpus. */
public class ConditionConsumers {
    public static int ifLeaf(int x) {
        int r=0;
        if((x>0?++r:--r)>0 && (x<2?++r:--r)>0)return r;
        return r+10;
    }
    public static int whileCondition(int x) {
        int i=0, r=0;
        while((i<2?++i:0)>0) {r+=i;continue;}
        return r+i+x;
    }
    public static int doCondition(int x) {
        int i=0;
        do {i++;continue;} while((i<2?1:0)>0);
        return i+x;
    }
    public static int forCondition(int x) {
        int i=0,r=0;
        outer: for(;(i<2?1:0)>0;i++) {r+=i;continue outer;}
        return r+i+x;
    }
    public static int selector(int x) {
        switch((x>0?++x:--x)+1) {case 3:return x;default:return x+10;}
    }
    public static int conditionException(int x) {
        if(10/x/(x>0?1:2)>0)return 7;
        return 9;
    }
    public static int incompleteDecision(int x) {
        if(x>0 && 10/(x-1)>0)return 7;
        return 9;
    }
    public static int ternaryCondition(int x) {
        return ((x>0?1:0)>0?7:9);
    }
    public static int logicalNegation(int x) {
        if(!(x>0) && (x<2?true:false))return 7;
        return 9;
    }
    public static int nestedLogical(int x) {
        return (((((((((((((x>0) && (__jcat_trace_cdb6b094e9e6030f.Recorder.booleanValue("src/main/java/ConditionConsumers.java:309/boolean-value/0",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.booleanValue("src/main/java/ConditionConsumers.java:309/boolean-value/0",false) && false))) && (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:308/short-circuit/1",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:308/short-circuit/1",false) && false)) && ((((((x<3) && (__jcat_trace_cdb6b094e9e6030f.Recorder.booleanValue("src/main/java/ConditionConsumers.java:312/boolean-value/0",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.booleanValue("src/main/java/ConditionConsumers.java:312/boolean-value/0",false) && false))) && (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:312/mcdc-condition/0",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:312/mcdc-condition/0",false) && false))) && (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:307/short-circuit/1",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:307/short-circuit/1",false) && false)) && ((((((((((x==1) && (__jcat_trace_cdb6b094e9e6030f.Recorder.booleanValue("src/main/java/ConditionConsumers.java:317/boolean-value/0",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.booleanValue("src/main/java/ConditionConsumers.java:317/boolean-value/0",false) && false))) && (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:316",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:316",false) && false))?true:false) && (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:316/mcdc-condition/0",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:316/mcdc-condition/0",false) && false))))) && (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:305",true) || true)) || (__jcat_trace_cdb6b094e9e6030f.Recorder.hit("src/main/java/ConditionConsumers.java:305",false) && false))?7:9;
    }
}
