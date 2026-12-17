import java.util.List;
public class M3References {
    public static boolean basic(String s) {return s.length()>2 && s.charAt(0)=='A';}
    public static boolean substring(String s) {return s.length()>=3 && s.substring(1,3).equals("bc");}
    public static int array(int[] a,int i) {return a[i];}
    public static int length(int[] a) {return a.length;}
    public static long longArray(long[] a,int i) {return a[i];}
    public static char charArray(char[] a,int i) {return a[i];}
    public static int first(List<Integer> a) {return a.size()==0?-1:a.get(0);}
    public static int dual(List<Integer> a,List<Integer> b) {return a.size()*10+b.size();}
    public static boolean alias(List<Integer> a,List<Integer> b) {return a==b;}
    public static int localAlias(List<Integer> a) {List<Integer> b=a;return b.size();}
    public static char charAt(String s,int i) {return s.charAt(i);}
    public static String slice(String s,int begin,int end) {return s.substring(begin,end);}
    public static boolean equalsText(String a,String b) {return a.equals(b);}
    public static int order(int[] a,int i) {return a[i++]+i;}
    public static char nested(String s,int x) {return s.charAt(x==0?0:1);}
    public static int get(List<Integer> a,int i) {return a.get(i);}
}
