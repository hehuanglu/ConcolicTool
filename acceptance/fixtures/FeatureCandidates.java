import java.util.*;

/** Candidate oracle fixtures, pending user review; no JCAT implementation. */
public final class FeatureCandidates {
    static final class PretendList {
        int size() { return 99; }
        int get(int index) { return index + 20; }
    }
    static void check(boolean value) { if (!value) throw new AssertionError(); }
    public static void main(String[] args) {
        List<Integer> first = new ArrayList<>(Arrays.asList(1, 2));
        List<Integer> second = new ArrayList<>(Arrays.asList(8));
        List<Integer> alias = first;
        check(first != second && alias == first);
        check(first.size() == 2 && second.size() == 1 && first.get(0) == 1 && second.get(0) == 8);
        check(new PretendList().size() == 99 && new PretendList().get(0) == 20);
        int x = Integer.MAX_VALUE;
        check(x + 1 == Integer.MIN_VALUE);
        byte b = 127;
        check(b + 1 == 128 && (byte)(b + 1) == -128);
        int sideEffect = 0;
        boolean skipped = false && ++sideEffect > 0;
        check(!skipped && sideEffect == 0);
        check("\uD83D\uDE00".length() == 2 && "\uD83D\uDE00".charAt(0) == '\uD83D');
        check(Collections.emptyList().size() == 0);
        System.out.println("FEATURE_CANDIDATES_PASS");
    }
}
