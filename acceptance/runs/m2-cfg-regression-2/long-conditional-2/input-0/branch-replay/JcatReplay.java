public class JcatReplay {public static void main(String[] args) {if (LongExpressions.conditional(0,0L) != (1L)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
