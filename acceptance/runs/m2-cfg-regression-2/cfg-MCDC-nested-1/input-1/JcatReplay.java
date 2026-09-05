public class JcatReplay {public static void main(String[] args) {if (CfgControls.nested(1) != (5)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
