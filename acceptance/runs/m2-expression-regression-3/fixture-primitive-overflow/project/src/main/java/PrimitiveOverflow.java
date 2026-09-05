public class PrimitiveOverflow {
    public static int overflow(int x) {
        int y = x + 1;
        return y < x ? 1 : 0;
    }
}
