public class JcatReplay {public static void main(String[] args) {if (ConditionConsumers.ifLeaf(1) != (2)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
