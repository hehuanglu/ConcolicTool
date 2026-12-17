import static java.lang.Integer.MIN_VALUE;

/** Synthetic Java 11 oracle fixture; no benchmark algorithm is modified. */
public class ExperienceSmall {
    public static int constantInt(int x) {
        int limit = Integer.MAX_VALUE;
        return x > limit / 10 ? MIN_VALUE : limit + x;
    }
    public static long constantKinds() {
        return ConstantValues.FLAG ? ConstantValues.LONG + ConstantValues.CHAR
                + ConstantValues.BYTE + ConstantValues.SHORT : 0L;
    }
    public static int shadow(int MAX_VALUE) { return MAX_VALUE + Integer.MAX_VALUE; }
    public static boolean empty(String s) { return s.isEmpty(); }
    public static int emptyBranch(String s) { if (s.isEmpty()) return 1; return s.charAt(0) == 0 ? 2 : 3; }
    public static String tail(String s, int begin) { return s.substring(begin); }
    public static boolean tailContent(String s, int begin, String other) { return s.substring(begin).equals(other); }
    public static int tailOrder(String s, int[] state) { return s.substring(state[0] = state[0] + 1).length(); }
    public static boolean tailIdentity(String s, int begin) { return s.substring(begin) == s; }
    public static int expressionConstant(Integer qualifier) { return qualifier.MAX_VALUE; }
    public static int mutable() { return Nonconstant.VALUE; }
    public static boolean wrongOwner(Fake receiver) { return receiver.isEmpty(); }
}
class ConstantValues {
    static final boolean FLAG = true;
    static final long LONG = Long.MIN_VALUE;
    static final char CHAR = '\uffff';
    static final byte BYTE = -128;
    static final short SHORT = -32768;
    static { if (true) throw new AssertionError("CONSTANT_OWNER_MUST_NOT_INITIALIZE"); }
}
class Nonconstant { static int VALUE = 7; }
class Fake { boolean isEmpty() { return false; } }
