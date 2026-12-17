public class JcatReplay {public static void main(String[] args) {if (DefiniteAssignment.guardedAnd(10) != (11)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
