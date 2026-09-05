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
eq(TernaryReturn.choose(2),2);
eq(TernaryReturn.choose(-2),2);
eq(TernaryReturn.choose(Integer.MIN_VALUE),Integer.MIN_VALUE);
System.out.println("CANDIDATE_ASSERTIONS_PASS");
}}
