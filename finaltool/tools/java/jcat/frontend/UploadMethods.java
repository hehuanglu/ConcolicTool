package jcat.frontend;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.eclipse.jdt.core.dom.*;

/** Local upload adapter. Uses JDT declarations/bindings, never regex method discovery. */
public final class UploadMethods {
    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    public static void main(String[] args) throws Exception {
        Path uploaded = Paths.get(args[0]), project = Paths.get(args[1]);
        String text = Files.readString(uploaded, StandardCharsets.UTF_8);
        ASTParser parser = ASTParser.newParser(AST.JLS11);
        parser.setSource(text.toCharArray());
        CompilationUnit unit = (CompilationUnit) parser.createAST(null);
        String pkg = unit.getPackage() == null ? "" : unit.getPackage().getName().getFullyQualifiedName();
        Path source = project.resolve("src/main/java");
        Path directory = source;
        for (String component : pkg.isEmpty() ? new String[0] : pkg.split("\\.")) {
            if (!javax.lang.model.SourceVersion.isIdentifier(component))
                throw new IllegalArgumentException("INVALID_PACKAGE");
            directory = directory.resolve(component);
        }
        Files.createDirectories(directory);
        Files.copy(uploaded, directory.resolve(uploaded.getFileName()));
        JdtFrontend.Result parsed = new JdtFrontend().parse(
            new ProjectEnvironment(project, List.of(source), List.of()), project.resolveSibling("discovery-snapshot"));
        for (jcat.domain.Semantics.Diagnostic d : parsed.index.diagnostics)
            System.out.println("DIAGNOSTIC\t" + encode(d.code + ": " + d.message));
        for (String id : new TreeSet<>(parsed.index.methodSources.keySet())) {
            MethodDeclaration declaration = (MethodDeclaration) parsed.registry.originalForLowering(
                parsed.index.methodSources.get(id).nodeId);
            if (declaration.isConstructor()) continue;
            jcat.domain.Semantics.MethodRef method = parsed.index.methods.get(id);
            String limitation = "";
            try { new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id)); }
            catch (IllegalArgumentException | UnsupportedOperationException failure) { limitation = failure.getMessage(); }
            if (limitation.isEmpty()) {
                int start=declaration.getStartPosition(), end=start+declaration.getLength();
                for (jcat.domain.Semantics.Diagnostic d : parsed.index.diagnostics) {
                    if (d.source!=null && d.source.start>=start && d.source.start<end) {
                        limitation="FRONTEND_DIAGNOSTIC: " + d.code + ": " + d.message;
                        break;
                    }
                }
            }
            String label = method.owner + "." + method.name + "(" + String.join(", ", method.parameterTypes) + ") → " + method.returnType;
            System.out.println("METHOD\t" + encode(method.signature()) + "\t" + encode(label) + "\t" + encode(limitation));
        }
        // Discovery is allowed to show method bindings even when this file
        // contains calls outside the primitive engine. Keep real parse/binding
        // failures fatal; all other diagnostics remain visible to the user.
        if (parsed.index.diagnostics.stream().anyMatch(d ->
                d.code.equals("JAVA_COMPILE_ERROR") || d.code.startsWith("UNRESOLVED_"))) System.exit(2);
    }
}
