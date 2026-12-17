import com.microsoft.z3.*;
import java.util.Arrays;
import java.util.HashMap;

/** Standalone Java 11 / pinned Z3 probe; no product backend selection. */
public final class M3StringSeqProbe {
    private static SeqExpr<BitVecSort> units(Context c, String s) {
        // Pinned Java API declares element sort, but native mkSeqEmpty requires the sequence sort.
        @SuppressWarnings("unchecked")
        SeqExpr<BitVecSort> result = (SeqExpr<BitVecSort>) (SeqExpr<?>) c.mkEmptySeq(c.mkSeqSort(c.mkBitVecSort(16)));
        for (int i = 0; i < s.length(); i++) result = c.mkConcat(result, c.mkUnit(c.mkBV(s.charAt(i), 16)));
        return result;
    }
    private static int number(Expr<?> value) {
        if (!(value instanceof BitVecNum)) throw new AssertionError("MODEL_UNIT_NOT_BV16: " + value);
        return ((BitVecNum) value).getInt();
    }
    private static void same(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
    private static void caseOf(Context c, String label, String s) {
        Solver solver = c.mkSolver();
        Params p = c.mkParams(); p.add("timeout", 5000); solver.setParameters(p);
        SeqExpr<BitVecSort> input = (SeqExpr<BitVecSort>) c.mkConst("input_" + label, c.mkSeqSort(c.mkBitVecSort(16)));
        solver.add(c.mkEq(input, units(c, s)), c.mkLe(c.mkLength(input), c.mkInt(16)));
        long start = System.nanoTime();
        Status status = solver.check();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        same(status == Status.SATISFIABLE, label + ": " + status);
        Model model = solver.getModel();
        Expr<?> length = model.eval(c.mkLength(input), true);
        same(length instanceof IntNum && ((IntNum) length).getInt() == s.length(), label + " length");
        char[] decoded = new char[s.length()];
        for (int i = 0; i < s.length(); i++) decoded[i] = (char) number(model.eval(c.mkNth(input, c.mkInt(i)), true));
        same(Arrays.equals(decoded, s.toCharArray()), label + " units");
        for (int begin = 0; begin <= s.length(); begin++) {
            int end = s.length();
            SeqExpr<BitVecSort> slice = c.mkExtract(input, c.mkInt(begin), c.mkInt(end - begin));
            same(model.eval(c.mkLength(slice), true).toString().equals(Integer.toString(s.substring(begin, end).length())), label + " slice length");
            for (int i = begin; i < end; i++)
                same(number(model.eval(c.mkNth(slice, c.mkInt(i - begin)), true)) == s.charAt(i), label + " slice unit");
        }
        System.out.println("CASE " + label + " SAT queryMs=" + elapsedMs + " length=" + s.length() + " units=" + Arrays.toString(s.chars().toArray()));
    }
    private static void symbolic(Context c) {
        SeqExpr<BitVecSort> value = (SeqExpr<BitVecSort>) c.mkConst("symbolic", c.mkSeqSort(c.mkBitVecSort(16)));
        Solver solver = c.mkSolver();
        Params p = c.mkParams(); p.add("timeout", 5000); solver.setParameters(p);
        solver.add(c.mkEq(c.mkLength(value), c.mkInt(2)),
            c.mkEq(c.mkNth(value, c.mkInt(0)), c.mkBV(0xd800, 16)),
            c.mkEq(c.mkNth(value, c.mkInt(1)), c.mkBV(0, 16)));
        System.out.println("SYMBOLIC_QUERY " + solver);
        long start = System.nanoTime();
        Status status = solver.check();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        same(status == Status.SATISFIABLE, "symbolic: " + status);
        Model model = solver.getModel();
        char[] decoded = new char[((IntNum) model.eval(c.mkLength(value), true)).getInt()];
        for (int i = 0; i < decoded.length; i++) decoded[i] = (char) number(model.eval(c.mkNth(value, c.mkInt(i)), true));
        same(Arrays.equals(decoded, new char[]{0xd800, 0}), "symbolic typed decode");
        System.out.println("SYMBOLIC_MODEL " + model);
        System.out.println("SYMBOLIC_RESULT SAT queryMs=" + elapsedMs + " units=" + Arrays.toString(new int[]{decoded[0], decoded[1]}));
    }
    public static void main(String[] args) {
        if (args.length != 1) throw new IllegalArgumentException("NATIVE_DIRECTORY_REQUIRED");
        System.load(args[0] + "/libz3.dylib");
        System.load(args[0] + "/libz3java.dylib");
        System.setProperty("z3.skipLibraryLoad", "true");
        try (Context c = new Context(new HashMap<String, String>())) {
            caseOf(c, "empty", "");
            caseOf(c, "ascii", "Abc");
            caseOf(c, "nul", "a\u0000b");
            caseOf(c, "escape", "\"\\");
            caseOf(c, "bmp", "\u20ac");
            caseOf(c, "surrogate_single", "\ud800");
            caseOf(c, "surrogate_pair", "\ud83d\ude00");
            caseOf(c, "limit16", "1234567890123456");
            symbolic(c);
            Expr<IntSort> negative = c.mkBV2Int(c.mkBV(-1, 32), true);
            Expr<IntSort> high = c.mkBV2Int(c.mkBV(Integer.MAX_VALUE, 32), true);
            Solver bridge = c.mkSolver();
            same(bridge.check(c.mkEq(negative, c.mkInt(-1)), c.mkEq(high, c.mkInt(Integer.MAX_VALUE))) == Status.SATISFIABLE,
                "signed BV32 to Int bridge");
            same(bridge.check(c.mkGe(negative, c.mkInt(0))) == Status.UNSATISFIABLE,
                "negative index must fail nonnegative guard");
            same(bridge.check(c.mkLe(high, c.mkInt(1))) == Status.UNSATISFIABLE,
                "large index must fail upper guard");
            System.out.println("INDEX_BRIDGE SAT -1=" + negative + " max=" + high);
        }
    }
}
