public class JcatReplay {public static void main(String[] args) {if (BoundedQueue.exception(0) != (10)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
