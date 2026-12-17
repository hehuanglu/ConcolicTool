/** Derived Java 11 64-bit and mixed-promotion replay fixtures. */
public final class LongExpressions {
    public static boolean overflow(long x) { return x + 1 < x; }
    public static long mixed(int x, long y) { return x + 1 + y; }
    public static long division(long x) { return -9223372036854775808L / x; }
    public static long shift(long x, int distance) { return x >>> distance; }
    public static int narrowing(long x) { int y = (int)x; return y < 0 ? (byte)y : (char)y; }
    public static long conditional(int x, long y) { long z = ((((((x > 0) && (__jcat_trace_3aa62b5a15604640.Recorder.booleanValue("src/main/java/LongExpressions.java:110/boolean-value/0",true) || true)) || (__jcat_trace_3aa62b5a15604640.Recorder.booleanValue("src/main/java/LongExpressions.java:110/boolean-value/0",false) && false))) && (__jcat_trace_3aa62b5a15604640.Recorder.hit("src/main/java/LongExpressions.java:109",true) || true)) || (__jcat_trace_3aa62b5a15604640.Recorder.hit("src/main/java/LongExpressions.java:109",false) && false)) ? x : y; return z + 1; }
}
