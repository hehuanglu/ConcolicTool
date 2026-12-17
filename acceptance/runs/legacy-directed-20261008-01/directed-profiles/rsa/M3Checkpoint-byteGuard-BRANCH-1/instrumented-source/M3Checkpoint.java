/** Reviewed checkpoint fixtures; no List/boxed implementation. */
public class M3Checkpoint {
    public static int stringLength(String s) {return s.length();}
    public static boolean stringIdentity(String a,String b) {return a==b;}
    public static String stringRebind(String a,String b) {String c=a;c=b;return c;}
    public static char nestedSlice(String s,int begin,int end,int i) {return s.substring(begin,end).charAt(i);}
    public static String substringOrder(String s,int begin,int end) {return s.substring(begin++,end+begin);}
    public static boolean palindrome(String s) {
        if(s.length()==0)return true;
        for(int i=0;i<s.length()/2;i++) {
            if(s.charAt(i)!=s.charAt(s.length()-i-1))return false;
        }
        return true;
    }
    public static int[] repeated(int n) {int[] a=new int[1];for(int i=0;i<n;i++){a=new int[1];a[0]=i;}return a;}
    public static boolean repeatedDistinct(int n) {int[] a=new int[1];int[] b=a;for(int i=0;i<n;i++){a=new int[1];}return a==b;}
    public static byte[] byteMultiple(byte[] a,byte[] b,int i,int j,byte x) {a[i]=(byte)(a[i]+x);b[j]=(byte)(b[j]+1);return a;}
    public static boolean byteGuard(byte[] a,int i) {return ((((((((((((a!=null) && (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:344/boolean-value/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:344/boolean-value/0",false) && false))) && (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:343/short-circuit/1",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:343/short-circuit/1",false) && false)) && ((((((i>=0) && (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:347/boolean-value/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:347/boolean-value/0",false) && false))) && (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:347/mcdc-condition/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:347/mcdc-condition/0",false) && false))) && (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:342/short-circuit/1",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:342/short-circuit/1",false) && false)) && ((((((i<a.length) && (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:350/boolean-value/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:350/boolean-value/0",false) && false))) && (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:350/mcdc-condition/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:350/mcdc-condition/0",false) && false))) && (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:341/short-circuit/1",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:341/short-circuit/1",false) && false)) && ((((((a[i]!=0) && (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:355/boolean-value/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.booleanValue("src/main/java/M3Checkpoint.java:355/boolean-value/0",false) && false))) && (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:355/mcdc-condition/0",true) || true)) || (__jcat_trace_5c759ec78492259c.Recorder.hit("src/main/java/M3Checkpoint.java:355/mcdc-condition/0",false) && false));}
    public static short[] shortMultiple(short[] a,short[] b,int i,int j,short x) {a[i]=(short)(a[i]+x);b[j]=(short)(b[j]+1);return a;}
    public static boolean shortGuard(short[] a,int i) {return a!=null && i>=0 && i<a.length && a[i]!=0;}
    public static char[] charMultiple(char[] a,char[] b,int i,int j,char x) {a[i]=(char)(a[i]+x);b[j]=(char)(b[j]+1);return a;}
    public static boolean charGuard(char[] a,int i) {return a!=null && i>=0 && i<a.length && a[i]!=0;}
    public static int[] intMultiple(int[] a,int[] b,int i,int j,int x) {a[i]=(a[i]+x);b[j]=(b[j]+1);return a;}
    public static boolean intGuard(int[] a,int i) {return a!=null && i>=0 && i<a.length && a[i]!=0;}
    public static long[] longMultiple(long[] a,long[] b,int i,int j,long x) {a[i]=(a[i]+x);b[j]=(b[j]+1);return a;}
    public static boolean longGuard(long[] a,int i) {return a!=null && i>=0 && i<a.length && a[i]!=0;}
}
