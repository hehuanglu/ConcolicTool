public final class BranchControls {
    public static int effects(int x) {
        int a=0;
        if(((((((((((((x!=0) && (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:22/boolean-value/0",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:22/boolean-value/0",false) && false))) && (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:21/short-circuit/1",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:21/short-circuit/1",false) && false)) && ((((((++a>0) && (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:25/boolean-value/0",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:25/boolean-value/0",false) && false))) && (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:25/mcdc-condition/0",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:25/mcdc-condition/0",false) && false))) && (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:20/short-circuit/1",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:20/short-circuit/1",false) && false)) && ((((((a++>0) && (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:29/boolean-value/0",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:29/boolean-value/0",false) && false))) && (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:29/mcdc-condition/0",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:29/mcdc-condition/0",false) && false))) && (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:19",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:19",false) && false)))return a;
        return a;
    }
    public static int sameOutput(int x) {if(x>0)return 1;else return 1;}
    public static int constants(int x) {
        final boolean flag=true;
        byte b=flag?1:2;
        if(flag)return b;
        return 0;
    }
    public static int nested(int x) {int a=0;return (x>0 || ++a>0 || ++a>5) ? (a==0?7:a):9;}
}
