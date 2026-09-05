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
eq(ListGetSize.first(java.util.Collections.emptyList()),-1);
eq(ListGetSize.first(java.util.Arrays.asList(7,9)),7);
throwsType(NullPointerException.class,()->ListGetSize.first(null));
throwsType(NullPointerException.class,()->ListGetSize.first(java.util.Arrays.asList((Integer)null)));
System.out.println("CANDIDATE_ASSERTIONS_PASS");
}}
