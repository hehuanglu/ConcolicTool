public class M3IntegralArrays {
    public static int byteWrite(byte[] a, int index, byte value) {
        byte[] alias = a;
        alias[index] = value;
        return a[index];
    }
    public static int shortWrite(short[] a, int index, short value) {
        short[] alias = a;
        alias[index] = value;
        return a[index];
    }
    public static int charWrite(char[] a, int index, char value) {
        char[] alias = a;
        alias[index] = value;
        return a[index];
    }
    public static long longWrite(long[] a, int index, long value) {
        long[] alias = a;
        alias[index] = value;
        return a[index];
    }
    public static byte[] newBytes(int length) {
        byte[] a = new byte[length];
        if (length > 0) a[0] = -128;
        return a;
    }
    public static short[] newShorts(int length) {
        short[] a = new short[length];
        if (length > 0) a[0] = -32768;
        return a;
    }
    public static char[] newChars(int length) {
        char[] a = new char[length];
        if (length > 0) a[0] = '\uffff';
        return a;
    }
    public static long[] newLongs(int length) {
        long[] a = new long[length];
        if (length > 0) a[0] = (-9223372036854775807L - 1L);
        return a;
    }
    public static boolean longBranch(long[] a,int index) {
        return a[index] == (-9223372036854775807L - 1L);
    }
    public static boolean longAfterWrite(long[] a,int index,long value) {
        a[index] = value;
        return a[index] == (-9223372036854775807L - 1L);
    }
}
