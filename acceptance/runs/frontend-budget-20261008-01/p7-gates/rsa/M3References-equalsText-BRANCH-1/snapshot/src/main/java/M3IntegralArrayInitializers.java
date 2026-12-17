public class M3IntegralArrayInitializers {
    public static int bytes() {
        byte[] values = {-128, 127};
        return values[0];
    }
    public static int shorts() {
        short[] values = {-32768, 32767};
        return values[0];
    }
    public static int chars() {
        char[] values = {'\u0000', '\uffff'};
        return values[1];
    }
    public static long longs() {
        long[] values = {(-9223372036854775807L - 1L), 7L};
        return values[0];
    }
}
