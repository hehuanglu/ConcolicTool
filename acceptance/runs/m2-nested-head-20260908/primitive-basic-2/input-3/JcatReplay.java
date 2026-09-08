public class JcatReplay {public static void main(String[] args) {if (PrimitiveBasic.classify(10,true) != (-1)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
