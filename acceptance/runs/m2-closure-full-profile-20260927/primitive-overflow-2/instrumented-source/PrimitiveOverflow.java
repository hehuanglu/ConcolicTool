public class PrimitiveOverflow {
    public static int overflow(int x) {
        int y = x + 1;
        return ((((((y < x) && (__jcat_trace_145557d2169bf7e2.Recorder.booleanValue("src/main/java/PrimitiveOverflow.java:22/boolean-value/0",true) || true)) || (__jcat_trace_145557d2169bf7e2.Recorder.booleanValue("src/main/java/PrimitiveOverflow.java:22/boolean-value/0",false) && false))) && (__jcat_trace_145557d2169bf7e2.Recorder.hit("src/main/java/PrimitiveOverflow.java:21",true) || true)) || (__jcat_trace_145557d2169bf7e2.Recorder.hit("src/main/java/PrimitiveOverflow.java:21",false) && false)) ? 1 : 0;
    }
}
