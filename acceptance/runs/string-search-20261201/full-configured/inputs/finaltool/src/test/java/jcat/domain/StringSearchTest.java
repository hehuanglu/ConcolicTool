package jcat.domain;

import jcat.codec.ValueGraphCodec;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveIr.Parameter;
import jcat.domain.SolverContract.ModelValue;
import jcat.domain.SolverContract.Result;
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

public class StringSearchTest {
    private static final String NPE = "java.lang.NullPointerException";
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private Path source;
    private JdtFrontend.Result frontend;

    @Before public void prepare() throws Exception {
        Path project = temp.newFolder().toPath();
        source = Files.createDirectories(project.resolve("src/main/java"));
        Files.writeString(source.resolve("Search.java"), String.join("\n",
            "public class Search {",
            "  public static boolean contains(String s, String n) { return s.contains(n); }",
            "  public static boolean containsNull(String s) { return s.contains(null); }",
            "  public static boolean containsOther(String s) { return s.contains(new StringBuilder()); }",
            "  public static boolean starts(String s, String n) { return s.startsWith(n); }",
            "  public static boolean startsAt(String s, String n, int i) { return s.startsWith(n, i); }",
            "  public static boolean ends(String s, String n) { return s.endsWith(n); }",
            "  public static int index(String s, String n) { return s.indexOf(n); }",
            "  public static int indexAt(String s, String n, int i) { return s.indexOf(n, i); }",
            "  public static int otherOverload(String s) { return s.indexOf(97); }",
            "}"
        ));
        frontend = new JdtFrontend().parse(new ProjectEnvironment(project, List.of(source), List.of()),
            project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }

    @Test public void concreteResultsAndExceptionsReplayInJava() throws Exception {
        String units = new String(new char[]{0, 0xd83d, 0xde00, 0xd800});
        check("contains", 1, "", units, new String(new char[]{0xde00, 0xd800}));
        check("containsNull", 0, NPE, units);
        check("starts", 1, "", units, "");
        check("startsAt", 1, "", units, "", 4);
        check("startsAt", 0, "", units, "", 5);
        check("startsAt", 0, "", units, null, Integer.MIN_VALUE);
        check("startsAt", 0, NPE, units, null, Integer.MAX_VALUE);
        check("ends", 1, "", units, new String(new char[]{0xd800}));
        check("index", 2, "", units, new String(new char[]{0xde00}));
        check("indexAt", 1, "", "aaa", "aa", 1);
        check("indexAt", 0, "", "aaa", "", Integer.MIN_VALUE);
        check("indexAt", 3, "", "aaa", "", Integer.MAX_VALUE);
        check("indexAt", -1, "", "aaa", "a", Integer.MAX_VALUE);
        check("indexAt", 0, NPE, "aaa", null, -1);
        check("ends", 0, NPE, null, "");
    }

    @Test public void solverRejectsIncorrectSearchResults() throws Exception {
        String nativePath = System.getProperty("jcat.native");
        assumeNotNull(nativePath);
        try (Z3Solver solver = new Z3Solver(Path.of(nativePath))) {
            assertSymbolic(solver, "contains", 1, "ba", "a");
            assertSymbolic(solver, "starts", 0, "ba", "a");
            assertSymbolic(solver, "startsAt", 1, "ba", "a", 1);
            assertSymbolic(solver, "startsAt", 0, "ba", "", Integer.MAX_VALUE);
            assertSymbolic(solver, "ends", 1, "ba", "a");
            assertSymbolic(solver, "index", 1, "baa", "a");
            assertSymbolic(solver, "indexAt", 1, "aaa", "aa", 1);
            assertSymbolic(solver, "indexAt", 3, "aaa", "", Integer.MAX_VALUE);
            assertSymbolic(solver, "indexAt", -1, "aaa", "a", Integer.MAX_VALUE);
        }
    }

    @Test public void rejectsOtherCharSequencesAndIndexOverloads() {
        assertUnsupported("containsOther", "UNSUPPORTED_");
        assertUnsupported("otherOverload", "UNSUPPORTED_LIBRARY_SIGNATURE");
    }

    private void assertUnsupported(String name, String diagnostic) {
        try {
            method(name);
            fail("Accepted an out-of-scope call: " + name);
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains(diagnostic));
        }
    }

    private Method method(String name) {
        String id = frontend.index.methods.values().stream().filter(method -> method.name.equals(name))
            .findFirst().orElseThrow().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }

    private Map<String, ModelValue> inputs(Method method, Object... arguments) {
        Map<String, String> types = new TreeMap<>();
        Map<String, Object> values = new TreeMap<>();
        for (int i = 0; i < arguments.length; i++) {
            Parameter parameter = method.parameters.get(i);
            types.put(parameter.id, parameter.valueType.keyword);
            values.put(parameter.id, arguments[i]);
        }
        return new ReferenceInputs(method).encode(ValueGraphCodec.fromRuntime(types, values));
    }

    private void check(String name, long expected, String exception, Object... arguments) throws Exception {
        Method method = method(name);
        Map<String, ModelValue> inputs = inputs(method, arguments);
        Outcome outcome = PrimitiveExecution.run(method, inputs);
        assertEquals(name, exception, outcome.exception);
        if (exception.isEmpty()) assertEquals(name, expected, outcome.value.bits);
        new JavaReplay().verify(method, new ConcolicExplorer.TestInput(inputs, outcome), source,
            temp.newFolder().toPath().resolve("replay"));
    }

    private void assertSymbolic(Z3Solver solver, String name, long expected, Object... arguments) throws Exception {
        Method method = method(name);
        ReferenceInputs references = new ReferenceInputs(method);
        Map<String, ModelValue> inputs = inputs(method, arguments);
        Outcome outcome = PrimitiveExecution.run(method, inputs);
        assertEquals(name, "", outcome.exception);
        List<Term> constraints = new ArrayList<>(references.constraints());
        inputs.forEach((id, value) -> {
            Sort sort = value.sort == Sort.REFERENCE ? Sort.INT32 : value.sort;
            Term constant = sort == Sort.STRING_SEQ ? StringTerm.literal(value.text).term :
                Terms.literal(sort, value.bits);
            constraints.add(Terms.op("==", Sort.BOOL, Terms.variable(sort, id), constant));
        });
        Term resultMatches = Terms.op("==", Sort.BOOL, outcome.value.term,
            Terms.literal(outcome.value.sort, expected));
        List<Term> wrong = new ArrayList<>(constraints);
        wrong.add(Terms.not(resultMatches));
        Result rejected = solver.solve(wrong, 5000);
        assertEquals(name + ": " + rejected.diagnostic, Status.UNSAT, rejected.status);
        constraints.add(resultMatches);
        Result accepted = solver.solve(constraints, 5000);
        assertEquals(name + ": " + accepted.diagnostic, Status.SAT, accepted.status);
        Map<String, ModelValue> decoded = references.decode(accepted.values);
        Outcome fromModel = PrimitiveExecution.run(method, decoded);
        assertEquals(name, expected, fromModel.value.bits);
        new JavaReplay().verify(method, new ConcolicExplorer.TestInput(decoded, fromModel), source,
            temp.newFolder().toPath().resolve("solved"));
    }
}
