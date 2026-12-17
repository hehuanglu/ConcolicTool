public class JcatReplay {public static void main(String[] args) {if (CfgControls.defaults(-3) != (6)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
