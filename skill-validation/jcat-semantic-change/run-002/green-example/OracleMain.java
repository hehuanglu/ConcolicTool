public class OracleMain {
    public static void main(String[] args) {
        int[] inputs = {0, -1, 1, Integer.MIN_VALUE, Integer.MAX_VALUE};
        for (int x : inputs) {
            int expected = (int) ((long) x + 1L);
            final int actual;
            try { actual = Candidate.next(x); }
            catch (ArithmeticException e) {
                throw new AssertionError("SEMANTIC_MISMATCH: checked instead of wrapping addition", e);
            }
            if (actual != expected) throw new AssertionError("SEMANTIC_MISMATCH at " + x);
        }
        System.out.println("ORACLE_PASS cases=" + inputs.length);
    }
}
