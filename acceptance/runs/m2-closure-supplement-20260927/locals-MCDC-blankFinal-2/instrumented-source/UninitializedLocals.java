public class UninitializedLocals {
    public static int branch(int x) {int y;if(x>0)y=7;else y=9;return y;}
    public static int fragments(int x) {int a,b=x+1,c;a=b+2;c=a+b;return c;}
    public static int forBlank(int x) {int r=0;for(int i,j=0;(i=j)<2;j++){r+=i;}return r+x;}
    public static int narrow(int x) {byte b;short s;char c;boolean flag;b=(byte)x;s=(short)x;c=(char)x;flag=x>0;return b+s+c+(flag?1:0);}
    public static int scopes(int x) {int r=0;{int y;y=1;r+=y;}{int y;y=2;r+=y;}return r+x;}
    public static int loopBlank(int x) {int r=0;for(int i=0;i<2;i++){int y;y=x+i;r+=y;}return r;}
    public static int blankFinal(int x) {final int y;if(((((((x>0) && (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/UninitializedLocals.java:264/boolean-value/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/UninitializedLocals.java:264/boolean-value/0",false) && false))) && (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/UninitializedLocals.java:264/mcdc-condition/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/UninitializedLocals.java:264/mcdc-condition/0",false) && false)))y=7;else y=9;return y;}
}
