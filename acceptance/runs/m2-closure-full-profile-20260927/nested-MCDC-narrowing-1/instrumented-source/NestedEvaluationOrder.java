/** Derived D01/A03/A04 primitive regressions; the original JVM is the oracle. */
public class NestedEvaluationOrder {
    public static int returnedAssignment(int x) {
        return x = (x > 0 ? 7 : 9);
    }
    public static int compoundAssignment(int x) {
        int y = 3;
        y += (x > 0 ? (y = 5) : 2);
        return y;
    }
    public static int promotion(int x) {
        return (int) ((x > 0 ? -2 : 0L) >>> 1);
    }
    public static int divisionOrder(int x) {
        return 10 / x / (x > 0 ? 1 : 2);
    }
    public static int narrowing(int x) {
        byte y = 127;
        y += (((((((x > 0) && (__jcat_trace_c38904ac27ee5a79.Recorder.booleanValue("src/main/java/NestedEvaluationOrder.java:114/boolean-value/0",true) || true)) || (__jcat_trace_c38904ac27ee5a79.Recorder.booleanValue("src/main/java/NestedEvaluationOrder.java:114/boolean-value/0",false) && false))) && (__jcat_trace_c38904ac27ee5a79.Recorder.hit("src/main/java/NestedEvaluationOrder.java:113",true) || true)) || (__jcat_trace_c38904ac27ee5a79.Recorder.hit("src/main/java/NestedEvaluationOrder.java:113",false) && false)) ? (y = 2) : 0);
        return y;
    }
    public static int returnedCompound(int x) {
        int y = 3;
        return y += (x > 0 ? (y = 5) : 2);
    }
}
