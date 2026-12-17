public class JcatReplay {public static void main(String[] args) {if (ChainedLabels.innerBreak(1) != (1)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
