package jcat.domain;

import jcat.driver.JavaReplay;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.SolverContract.ModelValue;
import jcat.domain.SolverContract.Sort;
import jcat.frontend.JdtFrontend;
import jcat.frontend.PrimitiveLowerer;
import jcat.frontend.ProjectEnvironment;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Regression for a package whose simple name equals its target class name. */
public class JavaReplayPackageCollisionTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void replaysInstanceMethodWhenPackageAndClassHaveSameName() throws Exception {
        Path root = temp.newFolder().toPath();
        Path sourceRoot = root.resolve("src/main/java");
        Path packageRoot = sourceRoot.resolve("addDigits");
        Files.createDirectories(packageRoot);
        Files.writeString(packageRoot.resolve("addDigits.java"),
            "package addDigits; public class addDigits { public int addDigits(int num) { return num; } }");

        JdtFrontend.Result parsed = new JdtFrontend().parse(
            new ProjectEnvironment(root, java.util.List.of(sourceRoot), java.util.List.of()), root.resolve("snapshot"));
        assertTrue(parsed.index.diagnostics.toString(), parsed.index.usable());
        String id = parsed.index.methods.values().stream().filter(m -> m.name.equals("addDigits")).findFirst().get().bindingId;
        Method method = new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
        ModelValue zero = new ModelValue(Sort.INT32, 0);
        Outcome outcome = PrimitiveExecution.run(method, Map.of(method.parameters.get(0).id, zero));

        Path output = root.resolve("replay");
        new JavaReplay().verify(method, new TestInput(Map.of(method.parameters.get(0).id, zero), outcome),
            root.resolve("snapshot/src/main/java"), output);

        assertEquals("JAVA_TARGET_EXECUTED\n", Files.readString(output.resolve("replay-stdout.txt")));
        assertTrue(Files.readString(output.resolve("JcatReplay.java")).contains("addDigits jcatInstance=new addDigits();"));
    }
}
