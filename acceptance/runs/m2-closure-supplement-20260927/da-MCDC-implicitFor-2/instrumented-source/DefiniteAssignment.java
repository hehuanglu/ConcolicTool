public class DefiniteAssignment {
    public static int guardedAnd(int x) {int y;if(x>0 && (y=x+1)>1)return y;return 0;}
    public static int guardedOrElse(int x) {int y;if(x>0 || (y=x-1)>0)return 1;return y;}
    public static int ternaryAssigned(int x) {int y;return x>0 && (y=x+1)>1 ? y : 0;}
    public static int negation(int x) {int y;if(!(x>0 || (y=x-1)>0))return y;return 1;}
    public static int falseAssignment(int x) {boolean b;if(x>0 || (b=x<0))return 1;return b?2:0;}
    public static int implicitFor(int x) {for(;;){if(((((((x>0) && (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/DefiniteAssignment.java:168/boolean-value/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/DefiniteAssignment.java:168/boolean-value/0",false) && false))) && (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/DefiniteAssignment.java:168/mcdc-condition/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/DefiniteAssignment.java:168/mcdc-condition/0",false) && false)))break;return 0;}return x;}
}
