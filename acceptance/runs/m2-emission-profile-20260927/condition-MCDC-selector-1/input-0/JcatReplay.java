public class JcatReplay {public static void main(String[] args) {if (ConditionConsumers.selector(0) != (9)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
