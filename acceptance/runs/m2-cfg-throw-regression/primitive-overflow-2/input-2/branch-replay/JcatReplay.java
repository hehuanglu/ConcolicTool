public class JcatReplay {public static void main(String[] args) {if (PrimitiveOverflow.overflow(269311) != (0)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
