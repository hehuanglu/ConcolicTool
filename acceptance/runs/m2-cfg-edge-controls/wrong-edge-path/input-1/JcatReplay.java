public class JcatReplay {public static void main(String[] args) {if (CfgControls.fallThrough(1) != (3)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
