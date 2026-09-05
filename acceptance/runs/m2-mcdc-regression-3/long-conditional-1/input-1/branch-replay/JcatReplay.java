public class JcatReplay {public static void main(String[] args) {if (LongExpressions.conditional(1,0L) != (2L)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
