/** Derived Java 11 64-bit and mixed-promotion replay fixtures. */
public final class LongExpressions {
    public static boolean overflow(long x) { return x + 1 < x; }
    public static long mixed(int x, long y) { return x + 1 + y; }
    public static long division(long x) { return -9223372036854775808L / __jcat_trace_3aa62b5a15604640.Recorder.divisor("src/main/java/LongExpressions.java:47/operator/1/divisor-nonzero/0",(x)); }
    public static long shift(long x, int distance) { return x >>> distance; }
    public static int narrowing(long x) { int y = (int)x; return y < 0 ? (byte)y : (char)y; }
    public static long conditional(int x, long y) { long z = x > 0 ? x : y; return z + 1; }
}
