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
eq(LoopEnhancedFor.sum(new int[]{}),0);
eq(LoopEnhancedFor.sum(new int[]{1,2,3}),6);
eq(LoopEnhancedFor.sum(new int[]{Integer.MAX_VALUE,1}),Integer.MIN_VALUE);
throwsType(NullPointerException.class,()->LoopEnhancedFor.sum(null));
System.out.println("CANDIDATE_ASSERTIONS_PASS");
}}
