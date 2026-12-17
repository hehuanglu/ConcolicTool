/** Derived D01/JLS 5.1.3 fixtures; original Java is the replay reference. */
public final class NarrowingExpressions {
    public static int byteBranch(int x) { return (((((((byte)x < 0) && (__jcat_trace_f666ead022d8feef.Recorder.booleanValue("src/main/java/NarrowingExpressions.java:16/boolean-value/0",true) || true)) || (__jcat_trace_f666ead022d8feef.Recorder.booleanValue("src/main/java/NarrowingExpressions.java:16/boolean-value/0",false) && false))) && (__jcat_trace_f666ead022d8feef.Recorder.hit("src/main/java/NarrowingExpressions.java:15",true) || true)) || (__jcat_trace_f666ead022d8feef.Recorder.hit("src/main/java/NarrowingExpressions.java:15",false) && false)) ? 1 : 0; }
    public static int shortBranch(int x) { return (short)x < 0 ? 1 : 0; }
    public static int charBranch(int x) { return (char)x > 32767 ? 1 : 0; }
    public static int effects(int x) {
        int result = (int)(char)(byte)x++;
        return result > 32767 ? result + x : result - x;
    }
}
