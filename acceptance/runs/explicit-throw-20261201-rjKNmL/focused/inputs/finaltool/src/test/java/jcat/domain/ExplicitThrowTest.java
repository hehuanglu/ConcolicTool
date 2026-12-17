package jcat.domain;

import jcat.cli.PrimitiveCheck;
import jcat.frontend.JdtFrontend;
import jcat.frontend.PrimitiveLowerer;
import jcat.frontend.ProjectEnvironment;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.*;

public class ExplicitThrowTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    private Path source(Path project, String members) throws Exception {
        Path source = Files.createDirectories(project.resolve("src/main/java"));
        Files.writeString(source.resolve("Sample.java"), "public class Sample {" + members + "}");
        return source;
    }

    @Test public void cliReplaysCheckedThrowAndEarlierOperandFailure() throws Exception {
        Path project = temp.newFolder().toPath();
        Path source = source(project, "public static int run(int x) throws java.io.IOException {"
            + "if (x > 0) return 7;"
            + "throw new java.io.IOException(x < -1 ? \"bad\" : \"value \" + (10 / x));}");
        Path output = project.resolve("cli");
        PrimitiveCheck.main(new String[]{project.toString(), source.toString(), "Sample#run(I)I",
            output.toString(), System.getProperty("jcat.native")});

        Set<String> outcomes = new TreeSet<>();
        try (var cases = Files.list(output)) {
            for (Path sample : cases.filter(p -> p.getFileName().toString().startsWith("input-")).toArray(Path[]::new)) {
                Files.readAllLines(sample.resolve("values.txt")).stream()
                    .filter(line -> line.startsWith("outcome=")).forEach(outcomes::add);
                assertTrue(Files.readString(sample.resolve("branch-replay/trace-verdict.txt"))
                    .contains("PASS_SELECTED_CONTROL_EVENTS"));
            }
        }
        assertEquals(Set.of("outcome=7", "outcome=java.io.IOException",
            "outcome=java.lang.ArithmeticException"), outcomes);
    }

    @Test public void nullThrowTerminatesThroughExceptionalEdge() throws Exception {
        Path project = temp.newFolder().toPath();
        Path source = source(project, "public static void run() {throw (null);}");
        var method = lower(project, source);
        var graph = ControlFlowGraph.build(method, ControlFlowGraph.Coverage.BRANCH);
        var outcome = PrimitiveExecution.run(method, graph, Map.of());
        assertEquals("java.lang.NullPointerException", outcome.exception);
        assertNull(outcome.value);
        assertTrue(outcome.visited.contains(graph.exceptionalExit));
        assertFalse(outcome.visited.contains(graph.exit));
        assertTrue(outcome.cfgEdges.get(outcome.cfgEdges.size() - 1).contains("/edge/THROW/"));
    }

    @Test public void rejectsCustomExceptionConstructor() throws Exception {
        Path project = temp.newFolder().toPath();
        Path source = source(project, "static class Custom extends RuntimeException {}"
            + "public static void run() {throw new Custom();}");
        try {
            lower(project, source);
            fail("Custom constructor was accepted");
        } catch (IllegalArgumentException unsupported) {
            assertTrue(unsupported.getMessage(), unsupported.getMessage().contains("UNSUPPORTED_M2"));
        }
    }

    private PrimitiveIr.Method lower(Path project, Path source) throws Exception {
        var frontend = new JdtFrontend().parse(new ProjectEnvironment(project, List.of(source), List.of()),
            project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
        String id = frontend.index.methods.values().stream().filter(m -> m.name.equals("run"))
            .findFirst().orElseThrow().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }
}
