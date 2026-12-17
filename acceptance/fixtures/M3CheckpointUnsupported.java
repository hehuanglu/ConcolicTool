public class M3CheckpointUnsupported {
    public static int compound(int[] a,int i) {return a[i]+=1;}
    public static int prefix(int[] a,int i) {return ++a[i];}
    public static int postfix(int[] a,int i) {return a[i]++;}
    public static boolean isEmpty(String s) {return s.isEmpty();}
    public static String overload(String s,int i) {return s.substring(i);}
    public static int multidimensional(int[][] a) {return a[0][0];}
    public static Object objects(Object[] a) {return a[0];}
    public static boolean booleans(boolean[] a) {return a[0];}
    public static int enhanced(int[] a) {int n=0;for(int x:a)n+=x;return n;}
    public static boolean derivedIdentity(String s) {return s.substring(0,s.length())==s;}
    public static boolean literalIdentity(String s) {return s=="x";}
}
