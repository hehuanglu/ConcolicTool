public class JcatReplay {public static void main(String[] args) {if (LongExpressions.overflow(0L) != (false)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
