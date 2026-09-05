public class PrimitiveOverflow {
    public static int overflow(int x) {
        int y = x + 1;
        return __jcat_trace_145557d2169bf7e2.Recorder.hit("src/main/java/PrimitiveOverflow.java:21",(y < x)) ? 1 : 0;
    }
}
