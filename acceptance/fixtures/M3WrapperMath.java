import static java.lang.Math.addExact;
public class M3WrapperMath {
 public static int integerRead(Integer a){return a;}
 public static boolean booleanRead(Boolean a){return a;}
 public static int characterRead(Character a){return a+1;}
 public static Integer integerReturn(Integer a){return a;}
 public static Boolean booleanReturn(Boolean a){return a;}
 public static Character characterReturn(Character a){return a;}
 public static boolean integerIdentity(Integer a,Integer b){return a==b;}
 public static boolean booleanIdentity(Boolean a,Boolean b){return a==b;}
 public static boolean characterIdentity(Character a,Character b){return a==b;}
 public static boolean integerEquals(Integer a,Integer b){return a.equals(b);}
 public static boolean booleanEquals(Boolean a,Boolean b){return a.equals(b);}
 public static boolean characterEquals(Character a,Character b){return a.equals(b);}
 public static boolean wrongType(Integer a,Boolean b){return a.equals(b);}
 public static boolean wrongChar(Character a,String b){return a.equals(b);}
 public static boolean wrongBool(Boolean a,int[] b){return a.equals(b);}
 public static Integer rebind(Integer a,Integer b){Integer c=a;c=b;return c;}
 public static int integerContext(int v){Integer a=v; a=v+1;return a;}
 public static boolean booleanContext(boolean v){Boolean a=v;a=!v;return a;}
 public static int characterContext(char v){Character a=v; a=v;return +a;}
 public static int integerTernary(boolean q,Integer a){return q?0:a;}
 public static boolean booleanTernary(boolean q,Boolean a){return q?true:a;}
 public static int characterTernary(boolean q,Character a){return q?'A':a;}
 public static Integer referenceTernary(boolean q,Integer a,Integer b){return q?a:b;}
 public static Integer boxedReturn(int v){return v;}
 public static Boolean boxedBooleanReturn(boolean v){return v;}
 public static Character boxedCharacterReturn(char v){return v;}
 public static int factoryI(int v){return Integer.valueOf(v).intValue();}
 public static boolean factoryB(boolean v){return Boolean.valueOf(v).booleanValue();}
 public static char factoryC(char v){return Character.valueOf(v).charValue();}
 public static byte byteValue(Integer a){return a.byteValue();}
 public static short shortValue(Integer a){return a.shortValue();}
 public static long longValue(Integer a){return a.longValue();}
 public static int compareI(int a,int b){return Integer.compare(a,b);}
 public static int compareB(boolean a,boolean b){return Boolean.compare(a,b);}
 public static int compareC(char a,char b){return Character.compare(a,b);}
 public static boolean cacheI(int v){return Integer.valueOf(v)==Integer.valueOf(v);}
 public static boolean cacheB(boolean v){return Boolean.valueOf(v)==Boolean.valueOf(v);}
 public static boolean cacheC(char v){return Character.valueOf(v)==Character.valueOf(v);}
 public static int argumentOrder(Integer a,int[] state){return Math.addExact(a,state[0]=1);}
 public static int receiverOrder(Integer a,int[] state){return a.compare(a.intValue(),state[0]=1);}
 public static int instanceOrder(Integer a,int[] state){return a.equals(state[0]=1)?1:0;}
 public static int mixedOrder(Integer a,int[] state){return a+(state[0]=1);}
 public static int ternaryOrder(Integer a,int[] state,boolean q){return Math.addExact(q?0:a,state[0]=1);}
 public static int qualified(int a,int b){return java.lang.Math.max(a,b);}
 public static int imported(int a,int b){return addExact(a,b);}
 public static int absI(int a){return Math.abs(a);}
 public static long absL(long a){return Math.abs(a);}
 public static int minI(int a,int b){return Math.min(a,b);}
 public static long minL(long a,long b){return Math.min(a,b);}
 public static int maxI(int a,int b){return Math.max(a,b);}
 public static long maxL(long a,long b){return Math.max(a,b);}
 public static int addI(int a,int b){return Math.addExact(a,b);}
 public static long addL(long a,long b){return Math.addExact(a,b);}
 public static int subI(int a,int b){return Math.subtractExact(a,b);}
 public static long subL(long a,long b){return Math.subtractExact(a,b);}
 public static int mulI(int a,int b){return Math.multiplyExact(a,b);}
 public static long mulL(long a,long b){return Math.multiplyExact(a,b);}
 public static int ordinary(int a,int b){return a+b;}
 public static long ordinaryL(long a,long b){return a*b;}
 public static boolean branch(Integer a,Boolean b,Character c){return a!=null && b!=null && c!=null && b && a<c;}
 public static int unboxCast(Integer a){return (byte)(int)a;}
 public static int arrayContext(Integer a,Character c,int[] out){int[] t={a,c};out[a]=c;return t[0]+t[1]+out[a];}
 public static int narrowConstant(){Character a=65;return a;}
 public static int widened(Integer a,Character b){long v=a;return (int)(v+b);}
 public static int boolControls(Boolean a){if(a)return 1;return 0;}
 public static int boolCondition(Boolean q,Integer a){return q?0:a;}
 public static int bothArgumentOrder(int[] out){return Math.subtractExact(out[0]=2,out[0]=3);}
 public static int wrapperArgumentOrder(Integer a,int[] out){return Integer.compare(a,out[0]=1);}
 public static int unsupportedCustom(int a){return AppInteger.valueOf(a);}
 public static Integer unsupportedCompound(Integer a){a+=1;return a;}
 public static int unsupportedParse(String a){return Integer.parseInt(a);}
 public static Integer unsupportedString(String a){return Integer.valueOf(a);}
 public static Character unsupportedConstructor(char a){return new Character(a);}
 public static int unsupportedQualifier(Integer a,int b){return a.compare(0,b);}
 public static double unsupportedDouble(double a){return Math.abs(a);}
 public static long unsupportedMixed(long a,int b){return Math.multiplyExact(a,b);}
 public static int unsupportedIncrement(Integer a){return ++a;}
 public static int unsupportedObject(Object a){return 0;}
}

class AppInteger { public static int valueOf(int x){return x;} }
