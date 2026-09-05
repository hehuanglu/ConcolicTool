public class JcatReplay {public static void main(String[] args) {if (CfgControls.mcdcPair(12) != (0)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
