import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import jcat.domain.Semantics.Diagnostic;
import jcat.domain.Semantics.MethodRef;
import jcat.frontend.JdtFrontend;
import jcat.frontend.ProjectEnvironment;

public final class FrontendOnly {
    public static void main(String[] args) throws Exception {
        Path project = Paths.get(args[0]).toRealPath();
        Path sourceRoot = Paths.get(args[1]).toRealPath();
        Path output = Paths.get(args[2]).toAbsolutePath();
        Files.createDirectory(output);
        JdtFrontend.Result result = new JdtFrontend().parse(
            new ProjectEnvironment(project, List.of(sourceRoot), List.of()), output.resolve("snapshot"));
        StringBuilder summary = new StringBuilder()
            .append("frontend=").append(result.index.usable() ? "PASS" : "DIAGNOSTICS").append('\n')
            .append("javaRelease=11\n")
            .append("snapshotId=").append(result.index.snapshotId).append('\n')
            .append("methods:\n");
        result.index.methods.values().stream().map(MethodRef::signature).sorted()
            .forEach(s -> summary.append("  ").append(s).append('\n'));
        summary.append("diagnostics:\n");
        for (Diagnostic d : result.index.diagnostics)
            summary.append("  ").append(d.code).append(" ").append(d.message).append('\n');
        Files.writeString(output.resolve("frontend-summary.txt"), summary.toString());
        System.out.print(summary);
        System.out.println("snapshotDir=" + output.resolve("snapshot"));
        System.out.println("sourceFiles=" + Files.walk(output.resolve("snapshot"))
            .filter(Files::isRegularFile).count());
    }
}
