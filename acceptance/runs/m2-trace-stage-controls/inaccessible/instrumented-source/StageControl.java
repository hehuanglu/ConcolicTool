/** Deliberate failure controls, not successful semantic acceptance cases. */
public final class StageControl {
    private static int inaccessible(int x) { return x + 1; }
    public static int unsupported(int x) { return (int)(double)x; }
}
