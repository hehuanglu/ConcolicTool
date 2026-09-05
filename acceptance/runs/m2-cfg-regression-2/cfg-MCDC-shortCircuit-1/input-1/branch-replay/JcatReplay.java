public class JcatReplay {public static void main(String[] args) {if (CfgControls.shortCircuit(1) != (12)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
