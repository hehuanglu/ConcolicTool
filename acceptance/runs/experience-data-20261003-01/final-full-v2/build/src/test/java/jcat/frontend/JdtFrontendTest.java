package jcat.frontend;

import jcat.domain.Semantics.*;
import jcat.domain.Semantics.MethodRef;
import jcat.domain.SolverContract;
import org.eclipse.jdt.core.dom.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

public class JdtFrontendTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private int run;
    private JdtFrontend.Result parse(String source) throws Exception {
        Path project = temp.newFolder().toPath();
        Path root = project.resolve("src/main/java"); Files.createDirectories(root);
        Files.writeString(root.resolve("Sample.java"), source);
        return parse(project, List.of(root));
    }
    private JdtFrontend.Result parse(Path project, List<Path> roots) throws Exception {
        JdtFrontend.Result result = new JdtFrontend().parse(new ProjectEnvironment(project, roots, List.of()),
                temp.getRoot().toPath().resolve("snapshot-" + run++));
        System.out.println("SNAPSHOT " + result.index.snapshotId);
        result.index.methods.values().stream().map(MethodRef::signature).sorted().forEach(System.out::println);
        result.index.invocations.forEach(call -> System.out.println("CALL " + call.source.nodeId + " " + call.method.signature() +
                " " + call.kind + " receiver=" + (call.receiver == null ? "static" : call.receiver.bindingId)));
        result.index.diagnostics.forEach(d -> System.out.println(d.code + ": " + d.message));
        return result;
    }
    @Test public void stringsKeepExactSignatures() throws Exception {
        Index index = parse("class Sample { boolean f(String s) {return s.length()>2 && s.substring(1,3).equals(\"bc\");}}").index;
        assertTrue(index.usable());
        assertEquals(index.methods.keySet(),index.methodSources.keySet());
        assertTrue(index.methodSources.values().stream().allMatch(s -> s.snapshotId.equals(index.snapshotId)));
        Set<String> signatures = index.invocations.stream().map(c -> c.method.signature()).collect(Collectors.toSet());
        assertTrue(signatures.contains("java.lang.String#length()I"));
        assertTrue(signatures.contains("java.lang.String#substring(II)Ljava/lang/String;"));
        assertTrue(signatures.contains("java.lang.String#equals(Ljava/lang/Object;)Z"));
    }
    @Test public void twoListsAndCustomSizeAreNotConflated() throws Exception {
        Index index = parse("import java.util.List; class Other {int size(){return 99;} int get(int i){return i;}} " +
                "class Sample {int f(List<Integer> a,List<Integer> b,Other other){return a.size()+b.size()+other.size()+a.get(0)+other.get(0);}}").index;
        assertTrue(index.usable());
        List<TypedInvoke> sizes = index.invocations.stream().filter(c -> c.method.signature().equals("java.util.List#size()I")).collect(Collectors.toList());
        assertEquals(2,sizes.size());
        assertNotEquals(sizes.get(0).receiver.bindingId,sizes.get(1).receiver.bindingId);
        assertTrue(index.invocations.stream().anyMatch(c -> c.method.signature().equals("Other#size()I")));
        TypedInvoke get = index.invocations.stream().filter(c -> c.method.owner.equals("java.util.List") && c.method.name.equals("get")).findFirst().get();
        assertEquals("(I)Ljava/lang/Object;",get.method.descriptor);
        assertEquals("java.lang.Integer",get.method.returnType);
        assertEquals(InvocationKind.INTERFACE,get.kind);
    }
    @Test public void overloadsHaveDifferentDescriptors() throws Exception {
        Index index = parse("class Sample {static int f(int x){return x;} static int f(long x){return 1;} int g(){return f(1)+f(1L);}}").index;
        assertTrue(index.usable());
        Set<String> calls = index.invocations.stream().map(c -> c.method.descriptor).collect(Collectors.toSet());
        assertEquals(Set.of("(I)I","(J)I"),calls);
        assertTrue(index.invocations.stream().allMatch(c -> c.kind==InvocationKind.STATIC));
    }
    @Test public void shadowedFieldAndParameterHaveDifferentBindingIds() throws Exception {
        Index index = parse("class Sample {int value; int f(int value){this.value=value; return this.value;}}").index;
        assertTrue(index.usable());
        Set<String> values = index.variables.values().stream().map(v -> v.bindingId).collect(Collectors.toSet());
        assertEquals(2,values.size());
    }
    @Test public void copiesLoseJdtBindingButRetainRecordedProvenance() throws Exception {
        JdtFrontend.Result result = parse("class Sample {int f(String s){return s.substring(0,1).length();}}");
        assertTrue(result.index.usable());
        TypedInvoke outer = result.index.invocations.stream().filter(c -> c.method.name.equals("length")).findFirst().get();
        MethodInvocation copy = (MethodInvocation)result.registry.copyForAdapter(outer.source.nodeId);
        assertNull("JDT copied node is not a new binding oracle",copy.resolveMethodBinding());
        assertEquals(outer.source.nodeId,result.registry.referenceOf(copy).nodeId);
        MethodInvocation child = (MethodInvocation)copy.getExpression();
        assertNull(child.resolveMethodBinding());
        SourceRef childRef = result.registry.referenceOf(child);
        assertTrue(result.index.invocations.stream().anyMatch(c -> c.source.nodeId.equals(childRef.nodeId) && c.method.name.equals("substring")));
        SourceRef derived = childRef.derived("loop.element",0);
        assertEquals(childRef.nodeId,derived.originNodeId);
        assertEquals("Nested lowering must retain the original source identity",childRef.nodeId,
            derived.derived("capture",1).originNodeId);
        assertEquals(childRef.start,derived.start);
        assertNotEquals(childRef.nodeId,derived.nodeId);
    }
    @Test public void unresolvedInvocationIsDiagnosticNotTextFallback() throws Exception {
        Index index = parse("class Sample {int f(Missing m){return m.size();}}").index;
        assertFalse(index.usable());
        assertTrue(index.invocations.isEmpty());
        assertTrue(index.diagnostics.stream().anyMatch(d -> d.code.equals("UNRESOLVED_INVOCATION")));
    }
    @Test public void inheritedCallCapturesDeclaringOwner() throws Exception {
        Index index = parse("class Parent {int f(){return 1;}} class Child extends Parent {} class Sample {int g(Child c){return c.f();}}").index;
        assertTrue(index.usable());
        TypedInvoke call = index.invocations.get(0);
        assertEquals("Parent",call.method.owner);
        assertEquals("Child",call.receiver.type);
        assertTrue(call.method.ownerHierarchy.contains("java.lang.Object"));
    }
    @Test public void sameSourcesAtDifferentLocationsKeepIdentity() throws Exception {
        String source = "class Sample {int f(String s){return s.length();}}";
        Index first = parse(source).index, second = parse(source).index;
        assertEquals(first.snapshotId,second.snapshotId);
        assertEquals(first.sources.keySet(),second.sources.keySet());
        Index changed = parse(source.replace("length()","length()+1")).index;
        assertNotEquals(first.snapshotId,changed.snapshotId);
    }
    @Test public void nestedAndMultipleConfiguredSourceRootsResolve() throws Exception {
        Path project=temp.newFolder().toPath(), a=project.resolve("nested/src/main/java"), b=project.resolve("extra/java");
        Files.createDirectories(a.resolve("app")); Files.createDirectories(b.resolve("shared"));
        Files.writeString(a.resolve("app/Sample.java"),"package app; import shared.Helper; class Sample {int f(){return Helper.value();}}");
        Files.writeString(b.resolve("shared/Helper.java"),"package shared; public class Helper {public static int value(){return 1;}}");
        Index index=parse(project,List.of(a,b)).index;
        assertTrue(index.usable());
        assertEquals("shared.Helper#value()I",index.invocations.get(0).method.signature());
    }
    @Test public void rejectsOverlappingRoots() throws Exception {
        Path project=temp.newFolder().toPath(), root=project.resolve("src"); Files.createDirectories(root.resolve("nested"));
        try { new ProjectEnvironment(project,List.of(root,root.resolve("nested")),List.of()); fail(); }
        catch(IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("Overlapping")); }
    }
    @Test public void implicitReceiverIsExplicitlyUnsupported() throws Exception {
        Index index=parse("class Sample {int f(){return 1;} int g(){return f();}}").index;
        assertFalse(index.usable());
        assertTrue(index.invocations.isEmpty());
        assertTrue(index.diagnostics.stream().anyMatch(d -> d.code.equals("UNSUPPORTED_IMPLICIT_RECEIVER")));
    }
    @Test public void sourceSymlinksAreRejected() throws Exception {
        Path project=temp.newFolder().toPath(), root=project.resolve("src"); Files.createDirectory(root);
        Path outside=temp.newFile().toPath(); Files.writeString(outside,"class Sample {}");
        Files.createSymbolicLink(root.resolve("Sample.java"),outside);
        try {parse(project,List.of(root));fail();}
        catch(java.io.IOException expected) {assertTrue(expected.getMessage().contains("SYMLINK_SOURCE"));}
    }
    @Test public void rejectsReusedSnapshotDirectory() throws Exception {
        Path project=temp.newFolder().toPath(); Files.writeString(project.resolve("Sample.java"),"class Sample {}");
        Path work=temp.newFolder().toPath();
        try {new JdtFrontend().parse(new ProjectEnvironment(project,List.of(project),List.of()),work);fail();}
        catch(FileAlreadyExistsException expected) { /* no overwrite */ }
    }
    @Test public void immutableDomainAndNonSatModelGuard() throws Exception {
        Index index=parse("class Sample {}").index;
        try {index.sources.clear();fail();} catch(UnsupportedOperationException expected) { }
        try {new SolverContract.Result(SolverContract.Status.UNSAT, Map.of("x",new SolverContract.ModelValue(SolverContract.Sort.INT32,1)),"");fail();}
        catch(IllegalArgumentException expected) { }
    }
    @Test public void parsesAllSeventeenCorpusCasesWithoutLegacyEngine() throws Exception {
        Path corpus=Paths.get(System.getProperty("jcat.corpus")).toRealPath();
        int count=0;
        try(java.util.stream.Stream<Path> files=Files.walk(corpus)) {
            for(Path input: files.filter(p -> p.getFileName().toString().equals("input.java")).sorted().collect(Collectors.toList())) {
                String id=input.getParent().getFileName().toString();
                String source=Files.readString(input);
                java.util.regex.Matcher match=java.util.regex.Pattern.compile("public class (\\w+)").matcher(source);
                assertTrue(match.find());
                String name=match.group(1);
                Path project=temp.newFolder().toPath(), root=project.resolve("src/main/java");
                Path dest=root;
                if(id.equals("package-basic")) dest=root.resolve("alpha/beta");
                if(id.equals("nested-source-root")) dest=root.resolve("app/feature");
                Files.createDirectories(dest); Files.copy(input,dest.resolve(name+".java"));
                if(id.equals("nested-source-root")) {
                    Files.createDirectories(root.resolve("app/shared"));
                    Files.copy(input.getParent().resolve("src/main/java/app/shared/Helper.java"),root.resolve("app/shared/Helper.java"));
                }
                Index index=parse(project,List.of(root)).index;
                assertTrue(id+" unresolved",index.usable());
                System.out.println("CORPUS_FRONTEND_PASS "+id); count++;
            }
        }
        assertEquals(17,count);
    }
}
