/** Derived Java 11 storage fixtures; original sources remain the replay oracle. */
public final class NarrowStorage {
    public static byte byteStep(byte x) { return ++x; }
    public static int byteStep(int x) { return 999; } // Wrong overload must not be selected by replay.
    public static int byteBranch(byte x) { if (x > 127) return 9; return ++x < 0 ? 1 : 0; }
    public static short shortStep(short x) { x += 1; return x; }
    public static char charStep(char x) { x--; return x; }
    public static int locals(int x) {
        byte b = (byte)x;
        int before = b++;
        b += (b = 3);
        return b < 0 ? before + b : before - b;
    }
    public static char guarded(short x, char c) {
        boolean take = __jcat_trace_ccbbe5799ee1cd5e.Recorder.hit("src/main/java/NarrowStorage.java:137/mcdc-condition/0",(x != 0)) && __jcat_trace_ccbbe5799ee1cd5e.Recorder.hit("src/main/java/NarrowStorage.java:140/mcdc-condition/0",(++c > 0));
        if (__jcat_trace_ccbbe5799ee1cd5e.Recorder.hit("src/main/java/NarrowStorage.java:144",(take))) c += x;
        return c;
    }
}
