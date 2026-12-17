public class NumericCompositions {
    public static long mixed(int x,long y,int distance) {
        byte b=(byte)x;
        short s=(short)(y>>>distance);
        char c=(char)(x+y);
        long r=((long)b+s+c)^(y>>distance);
        r+=x/(distance==0?1:distance);
        return r;
    }
}
