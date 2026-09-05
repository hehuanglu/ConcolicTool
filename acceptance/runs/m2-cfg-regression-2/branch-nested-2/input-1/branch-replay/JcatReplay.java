public class JcatReplay {public static void main(String[] args) {if (BranchControls.nested(1) != (7)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
