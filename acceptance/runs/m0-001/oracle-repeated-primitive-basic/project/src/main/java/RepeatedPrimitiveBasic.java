public class RepeatedPrimitiveBasic {
    public static int classify(int x, boolean enabled) {
        if (!enabled) return 0;
        return x > 10 ? 1 : -1;
    }
}
