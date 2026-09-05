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
eq(StringBasic.inspect(""),false);
eq(StringBasic.inspect("Bcd"),false);
eq(StringBasic.inspect("Abc"),true);
throwsType(NullPointerException.class,()->StringBasic.inspect(null));
System.out.println("CANDIDATE_ASSERTIONS_PASS");
}}
