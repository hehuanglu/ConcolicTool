public class JcatReplay {public static void main(String[] args) {if (ConditionConsumers.whileCondition(0) != (5)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
