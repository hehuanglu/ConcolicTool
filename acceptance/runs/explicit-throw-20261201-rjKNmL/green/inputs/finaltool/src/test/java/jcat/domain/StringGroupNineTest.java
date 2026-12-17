package jcat.domain;

import jcat.codec.ValueGraphCodec;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveIr.Parameter;
import jcat.domain.SolverContract.ModelValue;
import jcat.domain.SolverContract.Sort;
import jcat.domain.SolverContract.Status;
import jcat.domain.SolverContract.Term;
import jcat.driver.JavaReplay;
import jcat.frontend.JdtFrontend;
import jcat.frontend.PrimitiveLowerer;
import jcat.frontend.ProjectEnvironment;
import jcat.solver.Z3Solver;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeNotNull;

public class StringGroupNineTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private Path source;
    private JdtFrontend.Result frontend;

    @Before public void prepare() throws Exception {
        Path project = temp.newFolder().toPath();
        source = Files.createDirectories(project.resolve("src/main/java"));
        Files.writeString(source.resolve("TextOps.java"), String.join("\n",
            "public class TextOps {",
            "  public static String concat(String s, String t) { return s.concat(t); }",
            "  public static CharSequence sub(String s, int a, int b) { CharSequence x = s.subSequence(a,b); return x; }",
            "  public static int compare(String s, String t) { return s.compareTo(t); }",
            "  public static int hash(String s) { return s.hashCode(); }",
            "  public static String replace(String s, char a, char b) { return s.replace(a,b); }",
            "  public static String repeat(String s, int n) { return s.repeat(n); }",
            "  public static String string(String s) { return s.toString(); }",
            "  public static int last(String s, String t) { return s.lastIndexOf(t); }",
            "  public static int lastAt(String s, String t, int i) { return s.lastIndexOf(t,i); }",
            "  public static boolean emptyIdentity(String s) { return s.repeat(0) == \"\"; }",
            "}"
        ));
        frontend = new JdtFrontend().parse(new ProjectEnvironment(project, List.of(source), List.of()),
            project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }

    @Test public void methodResultsAndReferenceIdentityReplayOnJava11() throws Exception {
        String text = new String(new char[]{0, 0xd83d, 0xde00, 0xd800});
        assertEquals(text + "x", replay("concat", text, "x").value.reference.node.text);
        replay("concat", text, "");
        assertEquals(text, replay("sub", text, 0, 4).value.reference.node.text);
        assertEquals(new String(new char[]{0xde00, 0xd800}), replay("sub", text, 2, 4).value.reference.node.text);
        assertEquals("java.lang.StringIndexOutOfBoundsException", replay("sub", text, 0, 5).exception);
        assertEquals(65535, replay("compare", "\uffff", "\u0000").value.bits);
        assertEquals("aaaaaaaaaaaaaaaa".hashCode(), replay("hash", "aaaaaaaaaaaaaaaa").value.bits);
        assertEquals("b\u0000b", replay("replace", "a\u0000a", 'a', 'b').value.reference.node.text);
        replay("replace", text, 'a', 'b');
        replay("replace", "a", 'a', 'a');
        assertEquals("xyxy", replay("repeat", "xy", 2).value.reference.node.text);
        replay("repeat", text, 1);
        replay("repeat", "", Integer.MAX_VALUE);
        assertEquals("java.lang.IllegalArgumentException", replay("repeat", "", -1).exception);
        replay("string", text);
        assertEquals(1, replay("emptyIdentity", text).value.bits);
        assertEquals(1, replay("last", "aaa", "aa").value.bits);
        assertEquals(0, replay("lastAt", "aaa", "aa", 0).value.bits);
        assertEquals(-1, replay("lastAt", "aaa", "", Integer.MIN_VALUE).value.bits);
        assertEquals(3, replay("lastAt", "aaa", "", Integer.MAX_VALUE).value.bits);
    }

    @Test public void stringGrowthProducesPartial() {
        assertBound("repeat", "xy", Integer.MAX_VALUE);
        assertBound("concat", "1234567890123456", "a");
    }

    @Test public void symbolicGroupNineResultsRejectWrongAnswers() throws Exception {
        String nativePath = System.getProperty("jcat.native");
        assumeNotNull(nativePath);
        try (Z3Solver solver = new Z3Solver(Path.of(nativePath))) {
            assertTerm(solver, "compare", -65535, "\u0000", "\uffff");
            assertTerm(solver, "hash", "aaaaaaaaaaaaaaaa".hashCode(), "aaaaaaaaaaaaaaaa");
            assertTerm(solver, "lastAt", 1, "aaaa", "aa", 1);
            assertTerm(solver, "last", 1, "aaa", "aa");
            assertTerm(solver, "replace", "b\u0000b", "a\u0000a", 'a', 'b');
            assertTerm(solver, "repeat", "xyxy", "xy", 2);
        }
    }

    private Method method(String name) {
        String id = frontend.index.methods.values().stream().filter(m -> m.name.equals(name))
            .findFirst().orElseThrow().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }

    private Map<String, ModelValue> inputs(Method method, Object... args) {
        Map<String, String> types = new TreeMap<>();
        Map<String, Object> values = new TreeMap<>();
        for (int i = 0; i < args.length; i++) {
            Parameter p = method.parameters.get(i);
            types.put(p.id, p.valueType.keyword);
            values.put(p.id, args[i]);
        }
        return new ReferenceInputs(method).encode(ValueGraphCodec.fromRuntime(types, values));
    }

    private Outcome replay(String name, Object... args) throws Exception {
        Method method = method(name);
        Map<String, ModelValue> inputs = inputs(method, args);
        Outcome outcome = PrimitiveExecution.run(method, inputs);
        assertFalse(name, outcome.partial);
        new JavaReplay().verify(method, new ConcolicExplorer.TestInput(inputs, outcome), source,
            temp.newFolder().toPath().resolve("replay"));
        return outcome;
    }

    private void assertBound(String name, Object... args) {
        Method method = method(name);
        Outcome outcome = PrimitiveExecution.run(method, inputs(method, args));
        assertTrue(outcome.partial);
        assertEquals("STRING_BOUND", outcome.boundReason);
        assertNull(outcome.value);
        assertEquals("", outcome.exception);
    }

    private void assertTerm(Z3Solver solver, String name, Object expected, Object... args) {
        Method method = method(name);
        Map<String, ModelValue> inputs = inputs(method, args);
        Outcome outcome = PrimitiveExecution.run(method, inputs);
        assertFalse(name, outcome.partial);
        assertEquals(name, "", outcome.exception);
        List<Term> constraints = new ArrayList<>(new ReferenceInputs(method).constraints());
        inputs.forEach((id, value) -> {
            Sort sort = value.sort == Sort.REFERENCE ? Sort.INT32 : value.sort;
            Term constant = sort == Sort.STRING_SEQ ? StringTerm.literal(value.text).term : Terms.literal(sort, value.bits);
            constraints.add(Terms.op("==", Sort.BOOL, Terms.variable(sort, id), constant));
        });
        Term result = expected instanceof String ? outcome.value.reference.stringContent.term : outcome.value.term;
        Term literal = expected instanceof String ? StringTerm.literal((String) expected).term :
            Terms.literal(Sort.INT32, ((Number) expected).longValue());
        Term match = Terms.op("==", Sort.BOOL, result, literal);
        List<Term> wrong = new ArrayList<>(constraints);
        wrong.add(Terms.not(match));
        var rejected = solver.solve(wrong, 5000);
        assertEquals(name + ": " + rejected.diagnostic, Status.UNSAT, rejected.status);
        constraints.add(match);
        var accepted = solver.solve(constraints, 5000);
        assertEquals(name + ": " + accepted.diagnostic, Status.SAT, accepted.status);
    }
}
