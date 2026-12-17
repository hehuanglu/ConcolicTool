public final class BranchControls {
    public static int effects(int x) {
        int a=0;
        if(x!=0 && ++a>0 && a++>0)return a;
        return a;
    }
    public static int sameOutput(int x) {if(((((((x>0) && (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:47/boolean-value/0",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.booleanValue("src/main/java/BranchControls.java:47/boolean-value/0",false) && false))) && (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:46",true) || true)) || (__jcat_trace_3a361107473b7219.Recorder.hit("src/main/java/BranchControls.java:46",false) && false)))return 1;else return 1;}
    public static int constants(int x) {
        final boolean flag=true;
        byte b=flag?1:2;
        if(flag)return b;
        return 0;
    }
    public static int nested(int x) {int a=0;return (x>0 || ++a>0 || ++a>5) ? (a==0?7:a):9;}
}
