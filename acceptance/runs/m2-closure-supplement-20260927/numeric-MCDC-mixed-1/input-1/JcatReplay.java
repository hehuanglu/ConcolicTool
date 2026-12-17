public class JcatReplay {public static void main(String[] args) {if (NumericCompositions.mixed(0,0L,-1) != (0L)) throw new AssertionError("REPLAY_MISMATCH");System.out.println("JAVA_REPLAY_PASS");}}
