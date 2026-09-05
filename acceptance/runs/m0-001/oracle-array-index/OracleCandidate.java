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
eq(ArrayIndex.read(new int[]{7},0),7);
throwsType(ArrayIndexOutOfBoundsException.class,()->ArrayIndex.read(new int[]{7},-1));
throwsType(ArrayIndexOutOfBoundsException.class,()->ArrayIndex.read(new int[]{},0));
throwsType(NullPointerException.class,()->ArrayIndex.read(null,0));
System.out.println("CANDIDATE_ASSERTIONS_PASS");
}}
