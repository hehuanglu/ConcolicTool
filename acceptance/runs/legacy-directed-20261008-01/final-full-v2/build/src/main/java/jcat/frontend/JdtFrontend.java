package jcat.frontend;

import jcat.domain.Semantics.*;
import jcat.domain.Semantics.MethodRef;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.compiler.IProblem;
import org.eclipse.jdt.core.dom.*;

/** Batch frontend over a fresh source snapshot. Does not execute project code. */
public final class JdtFrontend {
    public static final class Result {
        public final Index index;
        public final SourceRegistry registry;
        Result(Index index, SourceRegistry registry) { this.index = index; this.registry = registry; }
    }

    public Result parse(ProjectEnvironment environment, Path workspace) throws IOException {
        if (Runtime.version().feature() != 11) throw new IllegalStateException("JDK11_REQUIRED_FOR_BOOTCLASSPATH");
        Path work = workspace.toAbsolutePath().normalize();
        for (Path root : environment.sourceRoots)
            if (work.startsWith(root)) throw new IllegalArgumentException("Workspace overlaps sources");
        Files.createDirectory(work); // Never reuse a previous parse workspace.
        SortedMap<String, byte[]> contents = new TreeMap<>();
        StringBuilder fingerprint = new StringBuilder("java11;UTF-8;JDT3.33.0;")
                .append(System.getProperty("java.vendor")).append(';').append(System.getProperty("java.version"));
        List<String> sourcepaths = new ArrayList<>();
        for (Path root : environment.sourceRoots) {
            String rootId = relative(environment.projectRoot, root);
            fingerprint.append("\nroot:").append(rootId);
            sourcepaths.add(work.resolve(rootId).toString());
            Files.createDirectories(work.resolve(rootId));
            try (Stream<Path> walk = Files.walk(root)) {
                for (Path file : walk.sorted().collect(Collectors.toList())) {
                    if (Files.isSymbolicLink(file)) throw new IOException("SYMLINK_SOURCE: " + file);
                    if (!Files.isRegularFile(file) || !file.toString().endsWith(".java")) continue;
                    if (file.getFileName().toString().equals("module-info.java")) throw new IOException("MODULES_OUTSIDE_M1_PROFILE");
                    String id = relative(environment.projectRoot, file);
                    byte[] bytes = Files.readAllBytes(file);
                    StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes));
                    contents.put(id, bytes);
                }
            }
        }
        if (contents.isEmpty()) throw new IOException("EMPTY_PROJECT");
        for (Map.Entry<String, byte[]> entry : contents.entrySet()) {
            Path dest = work.resolve(entry.getKey());
            Files.createDirectories(dest.getParent());
            Files.write(dest, entry.getValue(), StandardOpenOption.CREATE_NEW);
            fingerprint.append('\n').append(entry.getKey()).append(':').append(hash(entry.getValue()));
        }
        List<String> classpaths = new ArrayList<>();
        for (int i = 0; i < environment.classpath.size(); i++) {
            byte[] bytes = Files.readAllBytes(environment.classpath.get(i));
            fingerprint.append("\njar:").append(i).append(':').append(hash(bytes));
            Path dest = work.resolve("dependency-" + i + ".jar");
            Files.write(dest, bytes, StandardOpenOption.CREATE_NEW);
            classpaths.add(dest.toString());
        }
        String snapshotId = hash(fingerprint.toString().getBytes(StandardCharsets.UTF_8));
        Files.writeString(work.resolve("snapshot.txt"), snapshotId + "\n" + fingerprint, StandardOpenOption.CREATE_NEW);
        ASTParser parser = ASTParser.newParser(AST.JLS11);
        Map<String, String> options = new HashMap<>();
        JavaCore.setComplianceOptions(JavaCore.VERSION_11, options);
        options.put(JavaCore.COMPILER_PB_ENABLE_PREVIEW_FEATURES, JavaCore.DISABLED);
        parser.setCompilerOptions(options);
        parser.setResolveBindings(true);
        parser.setBindingsRecovery(false);
        parser.setStatementsRecovery(false);
        parser.setEnvironment(classpaths.toArray(new String[0]), sourcepaths.toArray(new String[0]),
                Collections.nCopies(sourcepaths.size(), "UTF-8").toArray(new String[0]), true);
        SortedMap<String, CompilationUnit> units = new TreeMap<>();
        String[] files = contents.keySet().stream().map(id -> work.resolve(id).toString()).toArray(String[]::new);
        parser.createASTs(files, Collections.nCopies(files.length, "UTF-8").toArray(new String[0]), new String[0],
                new FileASTRequestor() { @Override public void acceptAST(String path, CompilationUnit ast) {
                    units.put(relative(work, Paths.get(path)), ast);
                } }, null);
        if (units.size() != contents.size()) throw new IOException("INCOMPLETE_BATCH_PARSE");
        SourceRegistry registry = new SourceRegistry();
        SortedMap<String, SourceRef> sources = new TreeMap<>();
        SortedMap<String, MethodRef> methods = new TreeMap<>();
        SortedMap<String, SourceRef> methodSources = new TreeMap<>();
        SortedMap<String, ValueRef> variables = new TreeMap<>();
        List<TypedInvoke> calls = new ArrayList<>();
        List<Diagnostic> diagnostics = new ArrayList<>();
        for (Map.Entry<String, CompilationUnit> entry : units.entrySet()) {
            String fileId = entry.getKey();
            registry.registerSourceHash(fileId,hash(contents.get(fileId)));
            CompilationUnit unit = entry.getValue();
            int[] ordinal = {0};
            unit.accept(new ASTVisitor() { @Override public void preVisit(ASTNode node) {
                String id = fileId + ":" + ordinal[0]++;
                SourceRef ref = new SourceRef(snapshotId, fileId, id, node.getStartPosition(), node.getLength(), id, "source");
                sources.put(id, ref); registry.register(node, ref);
            } });
            for (IProblem problem : unit.getProblems()) if (problem.isError())
                diagnostics.add(new Diagnostic("JAVA_COMPILE_ERROR", fileId + ":" + problem.getSourceLineNumber() + ": " + problem.getMessage(), registry.referenceOf(unit)));
            unit.accept(new ASTVisitor() {
                private void unresolved(ASTNode node, String kind) {
                    diagnostics.add(new Diagnostic("UNRESOLVED_" + kind, "No complete binding", registry.referenceOf(node)));
                }
                @Override public boolean visit(MethodDeclaration node) {
                    IMethodBinding binding = node.resolveBinding();
                    if (binding == null || binding.isRecovered()) unresolved(node, "METHOD");
                    else {
                        MethodRef method = method(binding); methods.put(method.bindingId, method);
                        methodSources.put(method.bindingId, registry.referenceOf(node));
                    }
                    return true;
                }
                @Override public boolean visit(SimpleName node) {
                    IBinding binding = node.resolveBinding();
                    if (binding instanceof IVariableBinding && !binding.isRecovered()) {
                        IVariableBinding variable = (IVariableBinding) binding;
                        ValueRef value = new ValueRef(registry.referenceOf(node).nodeId, variable.getVariableDeclaration().getKey(), type(variable.getType()));
                        variables.put(registry.referenceOf(node).nodeId, value);
                    }
                    return true;
                }
                @Override public boolean visit(MethodInvocation node) {
                    IMethodBinding binding = node.resolveMethodBinding();
                    if (binding == null || binding.isRecovered() || binding.getDeclaringClass() == null || binding.getDeclaringClass().isRecovered()) {
                        unresolved(node, "INVOCATION"); return true;
                    }
                    MethodRef method = method(binding);
                    boolean isStatic = Modifier.isStatic(binding.getModifiers());
                    InvocationKind kind = isStatic ? InvocationKind.STATIC :
                            binding.getDeclaringClass().isInterface() ? InvocationKind.INTERFACE : InvocationKind.VIRTUAL;
                    ValueRef receiver = null;
                    if (!isStatic) {
                        if (node.getExpression() == null) {
                            // Implicit receiver resolution (outer-this/inheritance) needs a dedicated rule.
                            diagnostics.add(new Diagnostic("UNSUPPORTED_IMPLICIT_RECEIVER", method.signature(), registry.referenceOf(node)));
                            return true;
                        }
                        receiver = value(node.getExpression(), registry);
                        if (receiver == null) { unresolved(node, "RECEIVER"); return true; }
                    }
                    List<ValueRef> arguments = new ArrayList<>();
                    for (Object arg : node.arguments()) {
                        ValueRef value = value((Expression)arg, registry);
                        if (value == null) { unresolved((ASTNode)arg, "ARGUMENT"); return true; }
                        arguments.add(value);
                    }
                    TypedInvoke call=new TypedInvoke(registry.referenceOf(node), method, kind, receiver, arguments);
                    calls.add(call);registry.registerInvocation(call);
                    return true;
                }
                @Override public boolean visit(SuperMethodInvocation node) {
                    diagnostics.add(new Diagnostic("UNSUPPORTED_SUPER_INVOCATION", "Requires special invocation semantics", registry.referenceOf(node)));
                    return true;
                }
            });
        }
        calls.sort(Comparator.comparing(call -> call.source.nodeId));
        return new Result(new Index(snapshotId, sources, methods, methodSources, variables, calls, diagnostics), registry);
    }

    private static ValueRef value(Expression expression, SourceRegistry registry) {
        ITypeBinding type = expression.resolveTypeBinding();
        if (type == null || type.isRecovered()) return null;
        IBinding binding = expression instanceof Name ? ((Name)expression).resolveBinding() :
                expression instanceof FieldAccess ? ((FieldAccess)expression).resolveFieldBinding() : null;
        String id = binding instanceof IVariableBinding ? ((IVariableBinding)binding).getVariableDeclaration().getKey() : "";
        return new ValueRef(registry.referenceOf(expression).nodeId, id, type(type));
    }
    private static MethodRef method(IMethodBinding binding) {
        IMethodBinding declaration = binding.getMethodDeclaration();
        List<String> hierarchy = new ArrayList<>();
        hierarchy(declaration.getDeclaringClass(), hierarchy, new HashSet<>());
        String descriptor = "(" + Arrays.stream(declaration.getParameterTypes()).map(JdtFrontend::descriptor).collect(Collectors.joining()) + ")" + descriptor(declaration.getReturnType());
        return new MethodRef(declaration.getKey(), type(declaration.getDeclaringClass().getErasure()), declaration.getName(), descriptor,
                type(binding.getReturnType()), Arrays.stream(binding.getParameterTypes()).map(JdtFrontend::type).collect(Collectors.toList()),
                hierarchy, Modifier.isStatic(binding.getModifiers()));
    }
    private static void hierarchy(ITypeBinding binding, List<String> output, Set<String> seen) {
        if (binding == null || !seen.add(type(binding.getErasure()))) return;
        output.add(type(binding.getErasure()));
        hierarchy(binding.getSuperclass(), output, seen);
        for (ITypeBinding parent : binding.getInterfaces()) hierarchy(parent, output, seen);
    }
    private static String descriptor(ITypeBinding binding) {
        ITypeBinding type = binding.getErasure();
        if (type.isArray()) return "[".repeat(type.getDimensions()) + descriptor(type.getElementType());
        if (type.isPrimitive()) {
            switch (type.getName()) {
                case "void": return "V"; case "boolean": return "Z"; case "byte": return "B";
                case "char": return "C"; case "short": return "S"; case "int": return "I";
                case "long": return "J"; case "float": return "F"; case "double": return "D";
                default: throw new IllegalArgumentException("Unknown primitive");
            }
        }
        return "L" + type.getBinaryName().replace('.', '/') + ";";
    }
    private static String type(ITypeBinding type) { return type.getQualifiedName(); }
    private static String relative(Path root, Path path) { return root.relativize(path).toString().replace('\\', '/'); }
    private static String hash(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder result = new StringBuilder();
            for (byte value : digest) result.append(String.format("%02x", value & 255));
            return result.toString();
        } catch (NoSuchAlgorithmException error) { throw new AssertionError(error); }
    }
}
