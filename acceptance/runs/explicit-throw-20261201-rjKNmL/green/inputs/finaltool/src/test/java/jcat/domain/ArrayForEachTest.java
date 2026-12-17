package jcat.domain;

import jcat.cli.PrimitiveCheck;
import jcat.codec.ValueGraphCodec;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveIr.Parameter;
import jcat.domain.SolverContract.ModelValue;
import jcat.driver.JavaReplay;
import jcat.frontend.JdtFrontend;
import jcat.frontend.PrimitiveLowerer;
import jcat.frontend.ProjectEnvironment;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.tools.ToolProvider;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class ArrayForEachTest {
    @ClassRule public static final TemporaryFolder TEMP = new TemporaryFolder();
    private static Path project;
    private static Path source;
    private static JdtFrontend.Result frontend;
    private static URLClassLoader loader;
    private static Map<String, java.lang.reflect.Method> oracle;

    @BeforeClass public static void prepare() throws Exception {
        project = TEMP.newFolder().toPath();
        source = Files.createDirectories(project.resolve("src/main/java"));
        Path fixture = source.resolve("ArrayForEachFixture.java");
        try (var resource = ArrayForEachTest.class.getResourceAsStream("/jcat/ArrayForEachFixture.java")) {
            Files.copy(Objects.requireNonNull(resource), fixture);
        }
        Path classes = Files.createDirectory(project.resolve("oracle"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "11",
            "-proc:none", "-d", classes.toString(), fixture.toString()));
        loader = new URLClassLoader(new URL[]{classes.toUri().toURL()});
        oracle = List.of(loader.loadClass("ArrayForEachFixture").getDeclaredMethods()).stream()
            .collect(Collectors.toMap(java.lang.reflect.Method::getName, java.util.function.Function.identity()));
        frontend = new JdtFrontend().parse(new ProjectEnvironment(project, List.of(source), List.of()),
            project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }

    @AfterClass public static void closeOracle() throws Exception {
        if (loader != null) loader.close();
    }

    private Method method(String name) {
        String id = frontend.index.methods.values().stream().filter(m -> m.name.equals(name))
            .findFirst().orElseThrow().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }

    private Map<String, ModelValue> input(Method method, Object[] args) {
        Map<String, String> types = new TreeMap<>();
        Map<String, Object> values = new TreeMap<>();
        for (int i = 0; i < args.length; i++) {
            Parameter parameter = method.parameters.get(i);
            types.put(parameter.id, parameter.valueType.keyword);
            values.put(parameter.id, args[i]);
        }
        return new ReferenceInputs(method).encode(ValueGraphCodec.fromRuntime(types, values));
    }

    private Object compare(String name, Object... args) throws Exception {
        Method method = method(name);
        Map<String, ModelValue> input = input(method, args);
        return compare(method, input, args);
    }

    private Object compare(Method method, Map<String, ModelValue> input, Object[] args) throws Exception {
        Outcome outcome = PrimitiveExecution.run(method, input);
        assertFalse(method.name + " hit " + outcome.boundNode, outcome.partial);
        Object expected;
        try {
            expected = oracle.get(method.name).invoke(null, args);
        } catch (InvocationTargetException thrown) {
            assertEquals(method.name, thrown.getCause().getClass().getName(), outcome.exception);
            assertNull(outcome.value);
            return null;
        }
        assertEquals(method.name, "", outcome.exception);
        if (method.valueType.reference()) {
            Object actual = ValueGraphCodec.runtime(new ReferenceInputs(method).postGraph(input, outcome)).get("$outcome");
            assertTrue(method.name, Objects.deepEquals(expected, actual));
            return actual;
        }
        long bits = expected instanceof Boolean ? ((Boolean) expected ? 1 : 0) : ((Number) expected).longValue();
        assertEquals(method.name, bits, outcome.value.bits);
        return expected;
    }

    private void partial(String name, Object expected, Object... args) throws Exception {
        Method method = method(name);
        Outcome outcome = PrimitiveExecution.run(method, input(method, args));
        assertEquals(expected, oracle.get(name).invoke(null, args));
        assertTrue(name, outcome.partial);
        assertEquals("LOOP_BOUND", outcome.boundReason);
        assertEquals(Long.valueOf(3), outcome.boundDetails.get("loopLimit"));
        assertNull(outcome.value);
        assertEquals("", outcome.exception);
        var node = ControlFlowGraph.build(method, ControlFlowGraph.Coverage.BRANCH).nodes.get(outcome.boundNode);
        assertEquals(ControlFlowGraph.Kind.LOOP, node.kind);
    }

    @Test public void arrayExpressionRunsOnceEvenForAnEmptyRow() throws Exception {
        assertEquals(31, compare("evaluateOnce", (Object) new int[][]{{1, 2}, {99}}));
        assertEquals(1, compare("evaluateOnce", (Object) new int[][]{{}, {99}}));
        compare("evaluateOnce", (Object) new int[][]{null, {99}});
        compare("evaluateOnce", (Object) new int[][]{});
        compare("evaluateOnce", (Object) null);
        assertEquals(6, compare("capturedArray", new int[]{1, 2, 3}, new int[]{99}));
        assertEquals(5, compare("capturedArray", new int[]{2, 3}, null));
        assertEquals(0, compare("capturedArray", new int[]{}, new int[]{99}));
        compare("capturedArray", null, new int[]{99});
        assertEquals(23, compare("conditionalArray", false, new int[]{1, 2}, new int[]{99}));
        assertEquals(109, compare("conditionalArray", true, new int[]{1, 2}, new int[]{99}));
        compare("conditionalArray", true, new int[]{1, 2}, null);
    }

    @Test public void emptyNullAndControlTransfers() throws Exception {
        for (int[] values : new int[][]{null, {}, {0}, {-1, -2, -3}, {4, -1, 0}, {-1, 4, 5}, {1, 0, 77, 88}})
            compare("control", values);
        for (int[][] rows : new int[][][]{null, {}, {{}, {}}, {{-3, 99}, {2, 0, 99}}, {{2}, {-1}, {4}}, {{1, 2, 3}}})
            compare("labels", (Object) rows);
        partial("control", 10, new int[]{1, 2, 3, 4});
    }

    @Test public void sharedRowsStayAliasedAndReadsSeeLaterReplacement() throws Exception {
        int[] shared = {4};
        Method method = method("aliasRows");
        Object[] args = {new int[][]{shared, shared}};
        Map<String, ModelValue> input = input(method, args);
        assertEquals(11, compare(method, input, args));
        Outcome outcome = PrimitiveExecution.run(method, input);
        assertEquals(6, shared[0]);
        new JavaReplay().verify(method, new ConcolicExplorer.TestInput(input, outcome), source,
            TEMP.newFolder().toPath().resolve("replay"));
        compare("aliasRows", (Object) new int[][]{{1}, {10, 20}});
        compare("aliasRows", (Object) new int[][]{{}});
        compare("aliasRows", (Object) new int[][]{null});
        assertEquals(10, compare("lateRowReplacement", new int[][]{{1}, {100}}, new int[]{9}));
    }

    @Test public void nestedBoundsCountEachSourceLoopAcrossEntries() throws Exception {
        for (int[][] rows : new int[][][]{null, {}, {{}, {}, {}}, {{1, 2}, {3}}, {{1}, {}, {2, 3}}, {{1}, null}})
            compare("sum2", (Object) rows);
        partial("sum2", 10L, (Object) new int[][]{{1, 2}, {3, 4}});
        partial("sum2", 10L, (Object) new int[][]{{1, 2, 3, 4}});
        partial("sum2", 0L, (Object) new int[][]{{}, {}, {}, {}});
    }

    @Test public void binarySearchAcrossRaggedRows() throws Exception {
        for (int key : new int[]{-4, 0, 8, 9, Integer.MIN_VALUE})
            compare("binarySearch", new int[][]{{}, {-4, 0, 8}, {9, 19}}, key);
        for (int key : new int[]{2, 3, 5, Integer.MAX_VALUE})
            compare("binarySearch", new int[][]{null, {1, 2, 2, 4, 5}}, key);
        compare("binarySearch", new int[][]{}, 7);
        compare("binarySearch", null, 7);
        compare("binarySearch", new int[][]{{}, {9, 19}}, 19);
        partial("binarySearch", 11, new int[][]{{1, 3}, {4, 5}}, 5);
    }

    @Test public void selectionSortPreservesLongValuesAndRowIdentity() throws Exception {
        for (long[][] rows : new long[][][]{null, {}, {{}}, {{Long.MAX_VALUE, 0, Long.MIN_VALUE}},
                {{2, 2, 1}}, {{9}, null, {8, -1}}, {{1, 2, 3}}, {{0, -1, -2}}})
            compare("selectionSort", (Object) rows);
        long[] shared = {2, 1};
        long[][] sorted = (long[][]) compare("selectionSort", (Object) new long[][]{shared, shared});
        assertSame(sorted[0], sorted[1]);
        assertArrayEquals(new long[]{1, 2}, sorted[0]);
    }

    @Test public void kadaneAndHammingOnThreeDimensions() throws Exception {
        for (long[][][] batches : new long[][][][]{null, {}, {{}}, {{{}}}, {{{-3, 2, 4}}}, {{{-9, -3, -6}}},
                {{{Long.MAX_VALUE - 10, 3}}, {{4}}}, {{{0, 0}, {1}}}, {{{Long.MIN_VALUE}}}, {{null}}, {null}})
            compare("kadane", (Object) batches);
        for (boolean[][][] left : new boolean[][][][]{null, {}, {{}}, {{{}}}, {{{false, true}, {true}}},
                {{{true}}, {{true, true}}}, {{{false}}, {{false, false}}}})
            compare("hamming", left, new boolean[][][]{{{true, false}, {true}}, {{false, true}}});
        partial("hamming", 4, new boolean[][][]{{{true, true}}, {{true, true}}},
            new boolean[][][]{{{false, false}}, {{false, false}}});
    }

    @Test public void parityAndMatrixVectorProducts() throws Exception {
        for (boolean[][] rows : new boolean[][][]{null, {}, {{}, null}, {{true, false}, {true}},
                {{true}, {false}, {false}}, {{true, true, true}}})
            compare("parity", (Object) rows);
        partial("parity", true, (Object) new boolean[][]{{true, true}, {true, false}});

        for (int[][][] matrices : new int[][][][]{null, {}, {{}}, {{{}}}, {{{2, -3}, {5}}},
                {{{Integer.MAX_VALUE}}, {{Integer.MIN_VALUE}}}, {{{4}}, {{7, 8}}}, {{null}}})
            compare("matrixVectorChecksum", matrices, new int[]{Integer.MAX_VALUE, -7});
        compare("matrixVectorChecksum", new int[][][]{{{1, 2}}}, new int[]{1});
        compare("matrixVectorChecksum", new int[][][]{{{1}}}, null);
    }

    @Test public void fourDimensionsExerciseAllSupportedLeafTypes() throws Exception {
        for (boolean[][][][] values : new boolean[][][][][]{null, {}, {{{{false, true}}}}, {{{{false}}}, {{{false, false}}}},
                {{{{true, false, false, false}}}}, {{{null}}}})
            compare("any4", (Object) values);
        partial("any4", true, (Object) new boolean[][][][]{{{{false, false}}, {{false, true}}}});
        compare("sum4", (Object) new long[][][][]{{{{Long.MAX_VALUE, 1}, {1}}}});
        compare("sum4", (Object) new long[][][][]{{{{}}}, {{{1, -2}}}});
        compare("sum4", (Object) new long[][][][]{{null}});
        for (int key : new int[]{1, 7, 0}) compare("find4", new int[][][][]{{{{1, 3}}}, {{{7}}}}, key);
    }

    @Test public void oneDimensionalPrimitiveConversionAndBoxing() throws Exception {
        compare("integral1", new byte[]{-128, 127}, new short[]{-32768, 32767}, new char[]{0, 65535});
        compare("integral1", new byte[]{}, new short[]{}, new char[]{});
        compare("integral1", new byte[]{1}, null, new char[]{'a'});
        compare("box1", new int[]{-1, 0, 1});
        compare("box1", new int[]{128});
    }

    @Test public void iterableRemainsExplicitlyUnsupported() {
        try {
            method("unsupported");
            fail("Iterable enhanced for should be rejected explicitly");
        } catch (IllegalArgumentException error) {
            assertTrue(error.getMessage(), error.getMessage().contains("UNSUPPORTED") &&
                error.getMessage().contains("EnhancedForStatement"));
        }
    }

    @Test public void cliReturnsReplayedResultsAlongsideBoundedPaths() throws Exception {
        Path out = TEMP.newFolder().toPath().resolve("cli");
        String nativePath = Objects.requireNonNull(System.getProperty("jcat.native"));
        PrimitiveCheck.main(new String[]{project.toString(), source.toString(),
            "ArrayForEachFixture#cliMixed(Z)I", out.toString(), nativePath});
        assertTrue(Files.readString(out.resolve("result.txt")).contains("partial=true"));
        assertTrue(Files.readString(out.resolve("bounded-0/bound.txt")).contains("LOOP_BOUND"));
        assertTrue(Files.readString(out.resolve("input-0/values.txt")).contains("outcome=3"));
        assertTrue(Files.readString(out.resolve("input-0/branch-replay/trace-verdict.txt"))
            .contains("PASS_SELECTED_CONTROL_EVENTS"));
        assertEquals(2, Files.readAllLines(out.resolve("instrumented-source/branch-sites.txt")).stream()
            .filter(line -> line.startsWith("EXCLUDED_IMPLICIT_ARRAY_LOOP\t")).count());
    }
}
