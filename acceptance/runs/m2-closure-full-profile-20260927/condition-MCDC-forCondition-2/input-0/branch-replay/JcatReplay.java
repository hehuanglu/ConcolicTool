public class JcatReplay {public static void main(String[] args) {if (ConditionConsumers.forCondition(0) != (3)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
