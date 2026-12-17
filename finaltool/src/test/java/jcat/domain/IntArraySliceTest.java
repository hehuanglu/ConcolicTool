package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class IntArraySliceTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private Path source, project;
    private JdtFrontend.Result frontend;
    @Before public void prepare() throws Exception {
        project = temp.newFolder().toPath();
        source = project.resolve("src/main/java"); Files.createDirectories(source);
        Path root = Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3IntArray.java"), source.resolve("M3IntArray.java"));
        frontend = new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }
    private Method method(String name) {
        String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }
    private Map<String,ModelValue> inputs(Method m,Object... arguments) {
        if(m.parameters.isEmpty())return new ReferenceInputs(m).seed();
        Map<String,String> types=new TreeMap<>(); Map<String,Object> values=new TreeMap<>();
        for(int i=0;i<m.parameters.size();i++) {Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,arguments[i]);}
        return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));
    }
    private Outcome check(String name,long expected,String exception,Object... arguments) throws Exception {
        Method m=method(name);Map<String,ModelValue> in=inputs(m,arguments);
        Outcome outcome=PrimitiveExecution.run(m,in);
        assertEquals(exception,outcome.exception);
        if(exception.isEmpty())assertEquals(expected,outcome.value.bits);
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,outcome),source,temp.newFolder().toPath().resolve("original"));
        return outcome;
    }
    @Test public void allocationDefaultAndNegativeSize() throws Exception {
        check("defaults",0,"",0);check("defaults",0,"",3);
        check("defaults",0,"java.lang.NegativeArraySizeException",-1);
        check("initializer",-7,"");
        Method m=method("defaults");Outcome bounded=PrimitiveExecution.run(m,inputs(m,9));
        assertTrue(bounded.partial);assertEquals("CONTAINER_BOUND",bounded.boundReason);
    }
    @Test public void aliasWriteAndSymbolicIndices() throws Exception {
        check("aliasWrite",9,"",new int[]{1,2},1,9);
        check("symbolicWrite",8,"",new int[]{3,5},0,0,8);
        check("symbolicWrite",5,"",new int[]{3,5},0,1,8);
        check("aliasWrite",0,"java.lang.ArrayIndexOutOfBoundsException",new int[0],0,9);
        Method m=method("aliasWrite");Map<String,ModelValue> in=inputs(m,new int[]{1,2},1,9);
        Outcome outcome=PrimitiveExecution.run(m,in);
        ValueGraph graph=new ReferenceInputs(m).graph(in,outcome.value,outcome.heapNodes);
        ValueGraph.Value root=graph.roots.get(m.parameters.get(0).id);
        assertEquals(9,graph.node(root).elements.get(1).bits);
        assertEquals(ValueGraphJson.encode(graph),ValueGraphJson.encode(ValueGraphJson.decode(ValueGraphJson.encode(graph))));
        assertEquals(9,((int[])ValueGraphCodec.runtime(graph).get(m.parameters.get(0).id))[1]);
        ValueGraphCodec.Source emitted=ValueGraphCodec.source(graph);
        Path folder=temp.newFolder().toPath();Path javaFile=folder.resolve("PostWriteGraph.java");
        Files.writeString(javaFile,"public class PostWriteGraph { public static void main(String[] args) {"+
            emitted.declarations+"int[] actual="+emitted.roots.get(m.parameters.get(0).id)+
            ";if(actual[1]!=9)throw new AssertionError();}}");
        Process compile=new ProcessBuilder("javac","--release","11","-proc:none","-d",folder.toString(),javaFile.toString()).start();
        assertEquals(new String(compile.getErrorStream().readAllBytes()),0,compile.waitFor());
        Process run=new ProcessBuilder("java","-cp",folder.toString(),"PostWriteGraph").start();
        assertEquals(new String(run.getErrorStream().readAllBytes()),0,run.waitFor());
    }
    @Test public void twoParameterAliasAndDistinctStaySeparate() throws Exception {
        int[] same={2};check("dualAliasWrite",8,"",same,same,0,8);
        check("dualAliasWrite",3,"",new int[]{2},new int[]{3},0,8);
        Method m=method("dualAliasWrite");Map<String,ModelValue> in=inputs(m,same,same,0,8);
        Outcome outcome=PrimitiveExecution.run(m,in);
        String term=outcome.value.term.toString();
        assertTrue(term,term.contains("array-select"));
        assertTrue(term,term.contains("array-ite"));
        assertTrue(term,term.contains("array-store"));
        String left=m.parameters.get(0).id,right=m.parameters.get(1).id;
        List<Term> constraints=new ArrayList<>(new ReferenceInputs(m).constraints());
        constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,left),Terms.literal(Sort.INT32,1)));
        constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,right),Terms.literal(Sort.INT32,2)));
        constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(2).id),Terms.literal(Sort.INT32,0)));
        constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(3).id),Terms.literal(Sort.INT32,8)));
        for(int slot=1;slot<=2;slot++) {
            String prefix=m.id+"/reference-pool/"+slot+"/";
            constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,prefix+"length"),Terms.literal(Sort.INT32,1)));
            constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,prefix+"element/0"),Terms.literal(Sort.INT32,slot==1?2:3)));
        }
        constraints.add(Terms.op("==",Sort.BOOL,outcome.value.term,Terms.literal(Sort.INT32,3)));
        try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
            assertEquals(Sort.INT32,outcome.value.term.sort);
            assertEquals(SolverContract.Status.SAT,solver.solve(constraints,5000).status);
        }
    }
    @Test public void evaluationOrderAndExceptions() throws Exception {
        check("allocationOrder",5,"",2);check("readOrder",8,"",new int[]{7},0);
        check("writeOrder",1,"",new int[]{0},0);
        check("nullBeforeBounds",0,"java.lang.NullPointerException",null,-1);
        check("nullBeforeBounds",0,"java.lang.ArrayIndexOutOfBoundsException",new int[0],-1);
        check("rhsBeforeNull",0,"java.lang.ArithmeticException",null,0,0);
        check("rhsBeforeNull",0,"java.lang.NullPointerException",null,0,1);
    }
    @Test public void solverSelectStoreAndInstrumentedReplay() throws Exception {
        String nativePath=System.getProperty("jcat.native");Assume.assumeNotNull(nativePath);
        Method m=method("branchAfterWrite");ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
        List<Outcome> outcomes=new ArrayList<>();
        try(Z3Solver solver=new Z3Solver(Paths.get(nativePath))) {
            ConcolicExplorer.Exploration explored=new ConcolicExplorer().explore(m,cfg,solver,12,
                System.nanoTime()+60_000_000_000L,input->{
                    Path replay=temp.newFolder().toPath().resolve("replay");
                    new JavaReplay().verify(m,input,source,replay);outcomes.add(input.outcome);
                });
            assertFalse(explored.queries.isEmpty());
            assertTrue(solver.constraintsEvidence().contains("select"));
            assertTrue(solver.constraintsEvidence().contains("store"));
            assertTrue(outcomes.stream().anyMatch(o->o.exception.equals("java.lang.NullPointerException")));
            assertTrue(outcomes.stream().anyMatch(o->o.exception.equals("java.lang.ArrayIndexOutOfBoundsException")));
        }
        Method defaults=method("defaults");ControlFlowGraph defaultCfg=ControlFlowGraph.build(defaults,ControlFlowGraph.Coverage.BRANCH);
        try(Z3Solver solver=new Z3Solver(Paths.get(nativePath))) {
            ConcolicExplorer.Exploration explored=new ConcolicExplorer().explore(defaults,defaultCfg,solver,12,
                System.nanoTime()+60_000_000_000L,input->{
                    new JavaReplay().verify(defaults,input,source,temp.newFolder().toPath().resolve("default-replay"));
                },input->{ });
            assertTrue(explored.boundedPaths.stream().anyMatch(p->p.outcome.boundReason.equals("CONTAINER_BOUND")));
        }
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(defaults.id),
            project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),temp.newFolder().toPath().resolve("instrumented"),defaultCfg.coverage);
        Map<String,ModelValue> in=inputs(defaults,1);Outcome outcome=PrimitiveExecution.run(defaults,defaultCfg,in);
        new JavaBranchReplay().verify(defaults,new ConcolicExplorer.TestInput(in,outcome),plan,
            temp.newFolder().toPath().resolve("branch"),System.nanoTime()+30_000_000_000L);
    }
    @Test public void wrongOutcomeIsRejectedByOriginalReplay() throws Exception {
        Method m=method("symbolicWrite");Map<String,ModelValue> in=inputs(m,new int[]{3,5},0,0,8);
        Outcome actual=PrimitiveExecution.run(m,in);
        Outcome wrong=new Outcome(new Value(Sort.INT32,5,Terms.literal(Sort.INT32,5)),"",actual.decisions,actual.visited,actual.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,temp.newFolder().toPath().resolve("wrong"));fail("wrong array result accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }
    @Test public void derivedArrayReturnUsesGraphAndJavaContentReplay() throws Exception {
        Method m=method("make");Map<String,ModelValue> in=inputs(m,2);
        Outcome outcome=PrimitiveExecution.run(m,in);
        assertEquals("",outcome.exception);assertEquals(Sort.REFERENCE,outcome.value.sort);
        ValueGraph graph=new ReferenceInputs(m).graph(in,outcome.value,outcome.heapNodes);
        assertEquals(7,graph.node(graph.roots.get("$outcome")).elements.get(0).bits);
        assertEquals(0,graph.node(graph.roots.get("$outcome")).elements.get(1).bits);
        assertArrayEquals(new int[]{7,0},(int[])ValueGraphCodec.runtime(graph).get("$outcome"));
        assertEquals(ValueGraphJson.encode(graph),ValueGraphJson.encode(ValueGraphJson.decode(ValueGraphJson.encode(graph))));
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,outcome),source,temp.newFolder().toPath().resolve("make-replay"));
        SymbolicReference wrong=new SymbolicReference("wrong-array","int[]",ValueGraph.Node.array(JavaPrimitive.INT,
            List.of(ValueGraph.Value.primitive(JavaPrimitive.INT,6),ValueGraph.Value.primitive(JavaPrimitive.INT,0))),
            Terms.literal(Sort.INT32,2),List.of(),List.of(),true,Terms.op("array-zero",Sort.INT32_ARRAY));
        Outcome corrupted=new Outcome(new Value(-200,Terms.literal(Sort.INT32,-200),wrong),"",
            outcome.decisions,outcome.visited,outcome.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,corrupted),source,
                temp.newFolder().toPath().resolve("wrong-make"));fail("wrong returned array accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }
}
