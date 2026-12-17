/** Independent source witnesses for reference bindings and argument exception order. */
public class M3ReferenceSupplement {
    public static int shadow(int[] a,int[] b) {
        int r=0;
        {int[] local=a;local[0]=local[0]+1;r=local[0];}
        {int[] local=b;local[0]=local[0]+2;r=r+local[0];}
        return r;
    }
    public static int[] choose(int[] a,int[] b,boolean first) {return first?a:b;}
    public static String chooseText(String a,String b,boolean first) {return first?a:b;}
    public static char argumentOrder(String s,int d) {return s.charAt(1/d);}
}
