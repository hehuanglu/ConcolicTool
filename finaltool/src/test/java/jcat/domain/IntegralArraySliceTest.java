package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import jcat.codec.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class IntegralArraySliceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path source,project;
    private JdtFrontend.Result frontend;
    @Before public void prepare() throws Exception {
        project=temp.newFolder().toPath();source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3IntegralArrays.java"),source.resolve("M3IntegralArrays.java"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }
    private Method method(String name) {
        String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }
    private Map<String,ModelValue> inputs(Method m,Object... arguments) {
        Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();
        for(int i=0;i<m.parameters.size();i++) {Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,arguments[i]);}
        return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));
    }
    private Outcome check(String name,long result,String exception,Object... arguments) throws Exception {
        Method m=method(name);Map<String,ModelValue> in=inputs(m,arguments);Outcome out=PrimitiveExecution.run(m,in);
        assertEquals(exception,out.exception);
        if(exception.isEmpty() && out.value.sort!=Sort.REFERENCE)assertEquals(result,out.value.bits);
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,temp.newFolder().toPath().resolve("replay"));
        return out;
    }
    @Test public void typedWriteReadAliasAndExceptions() throws Exception {
        check("byteWrite",-128,"",new byte[]{1},0,(byte)-128);
        check("shortWrite",-32768,"",new short[]{1},0,(short)-32768);
        check("charWrite",65535,"",new char[]{1},0,'\uffff');
        check("longWrite",Long.MIN_VALUE,"",new long[]{1},0,Long.MIN_VALUE);
        check("byteWrite",0,"java.lang.NullPointerException",null,0,(byte)1);
        check("longWrite",0,"java.lang.ArrayIndexOutOfBoundsException",new long[0],0,1L);
    }
    @Test public void typedAllocationCodecAndNegativeControl() throws Exception {
        for(String name:List.of("newBytes","newShorts","newChars","newLongs")) {
            Method m=method(name);Map<String,ModelValue> in=inputs(m,2);
            Outcome out=check(name,0,"",2);
            ValueGraph graph=new ReferenceInputs(m).graph(in,out.value,out.heapNodes);
            assertEquals(2,graph.node(graph.roots.get("$outcome")).length());
            assertEquals(ValueGraphJson.encode(graph),ValueGraphJson.encode(ValueGraphJson.decode(ValueGraphJson.encode(graph))));
            assertEquals(2,java.lang.reflect.Array.getLength(ValueGraphCodec.runtime(graph).get("$outcome")));
            ValueGraphCodec.Source emitted=ValueGraphCodec.source(graph);
            Path folder=temp.newFolder().toPath();Path file=folder.resolve("TypedGraph.java");
            Files.writeString(file,"public class TypedGraph { public static void main(String[] args) {"+
                emitted.declarations+"if("+emitted.roots.get("$outcome")+".length!=2)throw new AssertionError();}}");
            Process compile=new ProcessBuilder("javac","--release","11","-proc:none","-d",folder.toString(),file.toString()).start();
            assertEquals(new String(compile.getErrorStream().readAllBytes()),0,compile.waitFor());
            Process run=new ProcessBuilder("java","-cp",folder.toString(),"TypedGraph").start();
            assertEquals(new String(run.getErrorStream().readAllBytes()),0,run.waitFor());
        }
        Method m=method("longWrite");Map<String,ModelValue> in=inputs(m,new long[]{1},0,5L);
        Outcome actual=PrimitiveExecution.run(m,in);
        Outcome wrong=new Outcome(new Value(Sort.INT64,1,Terms.literal(Sort.INT64,1)),"",actual.decisions,actual.visited,actual.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,temp.newFolder().toPath().resolve("wrong"));fail("wrong long result accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }
    @Test public void longSelectStoreSolver() throws Exception {
        String nativePath=System.getProperty("jcat.native");Assume.assumeNotNull(nativePath);
        Method m=method("longBranch");Map<String,ModelValue> in=inputs(m,new long[]{Long.MIN_VALUE},0);
        Outcome out=PrimitiveExecution.run(m,in);
        assertTrue(out.value.term.toString().contains("array-select"));
        List<Term> constraints=new ArrayList<>(new ReferenceInputs(m).constraints());
        constraints.add(out.value.term);
        try(Z3Solver solver=new Z3Solver(Paths.get(nativePath))) {
            assertEquals(SolverContract.Status.SAT,solver.solve(constraints,5000).status);
            assertTrue(solver.constraintsEvidence().contains("select"));
        }
        Method written=method("longAfterWrite");Map<String,ModelValue> writtenInput=inputs(written,new long[]{0},0,Long.MIN_VALUE);
        Outcome after=PrimitiveExecution.run(written,writtenInput);
        assertEquals("",after.exception);assertEquals(1,after.value.bits);
        assertTrue(after.value.term.toString().contains("array-store"));
        new JavaReplay().verify(written,new ConcolicExplorer.TestInput(writtenInput,after),source,
            temp.newFolder().toPath().resolve("store-replay"));
        List<Term> writtenConstraints=new ArrayList<>(new ReferenceInputs(written).constraints());
        writtenConstraints.add(after.value.term);
        try(Z3Solver solver=new Z3Solver(Paths.get(nativePath))) {
            assertEquals(SolverContract.Status.SAT,solver.solve(writtenConstraints,5000).status);
            assertTrue(solver.constraintsEvidence().contains("store"));
        }
    }
}
