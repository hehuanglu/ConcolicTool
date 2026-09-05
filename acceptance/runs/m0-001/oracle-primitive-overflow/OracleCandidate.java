public class OracleCandidate {
  static void eq(Object actual, Object expected) {
    if (!java.util.Objects.equals(actual, expected)) throw new AssertionError("expected="+expected+", actual="+actual);
  }
  interface Action { void run(); }
  static void throwsType(Class<? extends Throwable> type, Action action) {
    try { action.run(); } catch (Throwable t) {
      if (t.getClass().equals(type)) return;
      throw new AssertionError("wrong exception",t);
    }
    throw new AssertionError("expected exception: "+type);
  }
  public static void main(String[] args) {
eq(PrimitiveOverflow.overflow(Integer.MAX_VALUE),1);
eq(PrimitiveOverflow.overflow(0),0);
eq(PrimitiveOverflow.overflow(Integer.MIN_VALUE),0);
System.out.println("CANDIDATE_ASSERTIONS_PASS");
}}
