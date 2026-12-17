public class NumericCompositions {
    public static long mixed(int x,long y,int distance) {
        byte b=(byte)x;
        short s=(short)(y>>>distance);
        char c=(char)(x+y);
        long r=((long)b+s+c)^(y>>distance);
        r+=x/__jcat_trace_bcabd9f484945f1d.Recorder.divisor("src/main/java/NumericCompositions.java:65/operator/1/divisor-nonzero/0",((((((((distance==0) && (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/NumericCompositions.java:69/boolean-value/0",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.booleanValue("src/main/java/NumericCompositions.java:69/boolean-value/0",false) && false))) && (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/NumericCompositions.java:68",true) || true)) || (__jcat_trace_bcabd9f484945f1d.Recorder.hit("src/main/java/NumericCompositions.java:68",false) && false))?1:distance)));
        return r;
    }
}
