public class NlContexts {
 public static int compound(int[] a,int i,int x){return a[i]+=x;}
 public static int oldBeforeRhs(int[] a){return a[0]+=(a[0]=7);}
 public static int rebind(int[] a,int[] b){return a[0]+=(a=b)[0];}
 public static int indexOnce(int[] a,int[] counter){return a[counter[0]++] += counter[0];}
 public static int baseOnce(int[] a,int[] b,int[] counter){return (counter[0]++==0?a:b)[0]++;}
 public static int controlled(int[] a,int[] side,boolean b){return a[0]+=(b?side[0]++:(a[0]=7));}
 public static int prefix(int[] a,int i){return ++a[i];}
 public static int postfix(int[] a,int i){return a[i]--;}
 public static int divide(int[] a,int[] side,int i,int x){return a[i]/=(side[0]++/x);}
 public static int simple(int[] a,int[] side,int i,int x){return a[i]=side[0]++/x;}
 public static int indexFault(int[] a,int x){return a[1/x]+=1;}
 public static int byteAdd(byte[] a,long x){return a[0]+=x;}
 public static int shortMul(short[] a,int x){return a[0]*=x;}
 public static int charPre(char[] a){return ++a[0];}
 public static long longPost(long[] a){return a[0]++;}
 public static int shifts(byte[] a,long x){a[0]<<=x;a[0]>>>=x;return a[0];}
 public static int operators(int[] a,int x){a[0]-=x;a[0]*=x;a[0]%=x;a[0]&=x;a[0]|=x;a[0]^=x;a[0]>>=x;return a[0];}
 public static boolean alias(int[] a,int[] b,int x){a[0]+=x;return b[0]==a[0];}
 public static String chars(String s,char c){return s+c;}
 public static String ints(String s,int x){return s+x;}
 public static String plusAssign(String s,char c,int x){s+=c;s+=x;return s;}
 public static String order(String s,int[] a){return s+a[0]+++a[0]++;}
 public static String controlledString(String s,boolean b){s+=(b?(s="z"):(s="q"));return s;}
 public static String compoundString(String s){s+=(s="z");return s;}
 public static String numericFirst(int a,int b,String s){return a+b+s;}
 public static String charArithmetic(char a,char b,String s){return a+b+s;}
 public static String nullLiteral(String s){return s+null;}
 public static boolean identity(String s,char c){String a=s+c;String b=s+c;return a==b;}
 public static boolean constant(){return ("a"+'b')=="ab";}
 public static boolean charGoal(char c){return ("x"+c).equals("xQ");}
 public static boolean intGoal(int x){return ("x"+x).equals("x-12");}
 public static boolean nullGoal(String s){return (s+'!').equals("null!");}
}
