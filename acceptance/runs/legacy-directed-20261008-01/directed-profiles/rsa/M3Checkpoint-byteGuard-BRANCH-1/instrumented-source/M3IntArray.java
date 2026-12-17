public class M3IntArray {
    public static int defaults(int n) { int[] a = new int[n]; return a.length == 0 ? 0 : a[0]; }
    public static int aliasWrite(int[] a, int i, int v) { int[] b = a; b[i] = v; return a[i]; }
    public static int symbolicWrite(int[] a, int i, int j, int v) { a[i] = v; return a[j]; }
    public static int branchAfterWrite(int[] a, int i, int j, int v) { a[i] = v; return a[j] == v ? 1 : 0; }
    public static int dualAliasWrite(int[] a, int[] b, int i, int v) { a[i] = v; return b[i]; }
    public static int allocationOrder(int n) { return new int[n++].length + n; }
    public static int readOrder(int[] a, int i) { return a[i++]+i; }
    public static int writeOrder(int[] a, int i) { a[i++] = i; return a[0]; }
    public static int nullBeforeBounds(int[] a, int i) { return a[i]; }
    public static int rhsBeforeNull(int[] a, int i, int d) { a[i] = 10 / d; return 1; }
    public static int initializer() { int[] a = new int[]{4, 0, -7}; return a[2]; }
    public static int[] make(int n) { int[] a = new int[n]; if (n > 0) a[0] = 7; return a; }
}
