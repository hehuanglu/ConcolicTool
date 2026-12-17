public class JcatReplay {public static void main(String[] args) {if (CfgControls.nested(-2) != (7)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
