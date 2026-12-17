/** Java 11 labeled-statement regressions under M2-CFG-01; original JVM oracle. */
public class ChainedLabels {
    public static int innerBreak(int x) {
        int r=1;
        outer: inner: {if(x>0)break inner;r+=2;}
        return r;
    }
    public static int outerBreak(int x) {
        int r=1;
        outer: inner: {if(x>0)break outer;r+=2;}
        return r;
    }
    public static int forContinue(int x) {
        int i=0,r=0;
        outer: inner: for(;i<2;i++) {if(i==0)continue inner;r+=10;}
        return r+i+x;
    }
    public static int whileContinue(int x) {
        int i=0,r=0;
        outer: inner: while((i<2?++i:0)>0) {r+=i;continue inner;}
        return r+i+x;
    }
    public static int doContinue(int x) {
        int i=0,r=0;
        outer: inner: do {i++;r+=i;continue inner;} while(i<2);
        return r+i+x;
    }
    public static int forDeclContinue(int x) {
        int r=0;
        outer: inner: for(int i=0,j=i+1;((((((i<2) && (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/ChainedLabels.java:222/boolean-value/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/ChainedLabels.java:222/boolean-value/0",false) && false))) && (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/ChainedLabels.java:211",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/ChainedLabels.java:211",false) && false));i++,j+=2) {if(((((((i==0) && (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/ChainedLabels.java:232/boolean-value/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/ChainedLabels.java:232/boolean-value/0",false) && false))) && (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/ChainedLabels.java:232/mcdc-condition/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/ChainedLabels.java:232/mcdc-condition/0",false) && false)))continue inner;r+=j;}
        return r+x;
    }
    public static int initializerOrder(int x) {
        int r=0;
        for(int i=(x>0?1:0),j=i+1;i<2;i++,j+=2) {r+=j;}
        return r;
    }
}
