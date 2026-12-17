public class M3IntArrayOracle {
    private static void check(boolean value) { if (!value) throw new AssertionError(); }
    private static void throwsExactly(Class<? extends Throwable> type, Runnable task) {
        try { task.run(); throw new AssertionError("NO_EXCEPTION"); }
        catch (RuntimeException actual) { check(actual.getClass() == type); }
    }
    public static void main(String[] args) {
        check(M3IntArray.defaults(0)==0); check(M3IntArray.defaults(3)==0);
        throwsExactly(NegativeArraySizeException.class, () -> M3IntArray.defaults(-1));
        int[] a = {1,2}; check(M3IntArray.aliasWrite(a,1,9)==9); check(a[1]==9);
        check(M3IntArray.symbolicWrite(new int[]{3,5},0,0,8)==8);
        check(M3IntArray.symbolicWrite(new int[]{3,5},0,1,8)==5);
        check(M3IntArray.branchAfterWrite(new int[]{3,5},0,0,8)==1);
        check(M3IntArray.branchAfterWrite(new int[]{3,5},0,1,8)==0);
        int[] same = {2}; check(M3IntArray.dualAliasWrite(same,same,0,8)==8);
        check(M3IntArray.dualAliasWrite(new int[]{2},new int[]{3},0,8)==3);
        check(M3IntArray.allocationOrder(2)==5);
        check(M3IntArray.readOrder(new int[]{7},0)==8);
        check(M3IntArray.writeOrder(new int[]{0},0)==1);
        check(M3IntArray.initializer()==-7);
        check(java.util.Arrays.equals(new int[0],M3IntArray.make(0)));
        check(java.util.Arrays.equals(new int[]{7,0},M3IntArray.make(2)));
        throwsExactly(NegativeArraySizeException.class, () -> M3IntArray.make(-1));
        throwsExactly(NullPointerException.class, () -> M3IntArray.nullBeforeBounds(null,-1));
        throwsExactly(ArrayIndexOutOfBoundsException.class, () -> M3IntArray.nullBeforeBounds(new int[0],-1));
        throwsExactly(ArithmeticException.class, () -> M3IntArray.rhsBeforeNull(null,0,0));
        throwsExactly(NullPointerException.class, () -> M3IntArray.rhsBeforeNull(null,0,1));
        System.out.println("M3_INT_ARRAY_ORACLE_PASS");
    }
}
