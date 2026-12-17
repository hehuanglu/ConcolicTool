/** Java 11 oracle fixtures: each target is invoked exactly once by replay. */
public class M3ReplayState {
    public static int mutate(int[] a) {int old=a[0];a[0]=old+1;return old;}
    public static int alias(int[] a,int[] b) {a[0]=a[0]+1;return b[0];}
    public static int mutationOnly(int[] a) {a[0]=a[0]+1;return 0;}
    public static int exception(int[] a) {a[0]=a[0]+1;return 1/0;}
    public static int[] identity(int[] a) {return a;}
    public static int[] copy(int[] a) {return new int[]{a[0]};}
    public static void voidMutation(int[] a) {a[0]=a[0]+1;}
    public static int[] rebind(int[] a) {a=new int[]{7};return a;}
}
