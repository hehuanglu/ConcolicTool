package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.codec.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class StringSequenceSliceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path source,project;
    private JdtFrontend.Result frontend;
    @Before public void prepare() throws Exception {
        project=temp.newFolder().toPath();source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3References.java"),source.resolve("M3References.java"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }
    private Method method(String name) {
        String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }
    private Map<String,ModelValue> inputs(Method m,Object... arguments) {
        Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();
        for(int i=0;i<m.parameters.size();i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,arguments[i]);}
        return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));
    }
    private Outcome check(String name,long expected,String exception,Object... arguments) throws Exception {
        Method m=method(name);Map<String,ModelValue> in=inputs(m,arguments);Outcome out=PrimitiveExecution.run(m,in);
        assertEquals(exception,out.exception);
        if(exception.isEmpty() && out.value.sort!=Sort.REFERENCE)assertEquals(expected,out.value.bits);
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,temp.newFolder().toPath().resolve("original"));
        return out;
    }
    @Test public void fourStringMethodsUseSequenceTermsAndReplay() throws Exception {
        Outcome length=check("basic",1,"","Abc");
        assertTrue(length.decisions.toString().contains("seq-length"));
        Outcome character=check("charAt",0xd800,"",new String(new char[]{0,'"','\\',0xd800}),3);
        assertTrue(character.value.term.toString().contains("seq-nth"));
        Outcome slice=check("slice",0,"",new String(new char[]{0xd83d,0xde00,0xd800}),1,3);
        assertTrue(slice.value.reference.stringContent.term.toString().contains("seq-extract"));
        Method sliceMethod=method("slice");Map<String,ModelValue> in=inputs(sliceMethod,new String(new char[]{0xd83d,0xde00,0xd800}),1,3);
        ValueGraph graph=new ReferenceInputs(sliceMethod).graph(in,slice.value,slice.heapNodes);
        assertEquals(new String(new char[]{0xde00,0xd800}),graph.node(graph.roots.get("$outcome")).text);
        assertEquals(ValueGraphJson.encode(graph),ValueGraphJson.encode(ValueGraphJson.decode(ValueGraphJson.encode(graph))));
        assertEquals(graph.node(graph.roots.get("$outcome")).text,ValueGraphCodec.runtime(graph).get("$outcome"));
        Outcome equal=check("equalsText",1,"",new String("x"),new String("x"));
        assertTrue(equal.value.term.toString().contains("STRING_SEQ"));
        check("equalsText",0,"","x",null);
        check("charAt",0,"java.lang.StringIndexOutOfBoundsException","",0);
        check("slice",0,"java.lang.StringIndexOutOfBoundsException","abc",-1,2);
        check("basic",0,"java.lang.NullPointerException",(Object)null);
    }
    @Test public void typedUtf16ModelDecodeAndWrongSortControl() throws Exception {
        String configured=System.getProperty("jcat.native");Assume.assumeNotNull(configured);
        Method m=method("basic");ReferenceInputs references=new ReferenceInputs(m);
        String id=m.id+"/reference-pool/1/content";
        String sample=new String(new char[]{0,'"','\\',0xd800,0xd83d,0xde00});
        List<Term> constraints=new ArrayList<>(references.constraints());
        constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(0).id),Terms.literal(Sort.INT32,1)));
        constraints.add(StringTerm.input(id).equal(StringTerm.literal(sample)));
        try(Z3Solver solver=new Z3Solver(Paths.get(configured))) {
            Result result=solver.solve(constraints,5000);
            assertEquals(result.diagnostic,SolverContract.Status.SAT,result.status);
            assertEquals(Sort.STRING_SEQ,result.values.get(id).sort);
            assertEquals(sample,result.values.get(id).text);
            Map<String,ModelValue> decoded=references.decode(result.values);
            assertEquals(sample,references.graph(decoded,null).node(references.graph(decoded,null).roots.get(m.parameters.get(0).id)).text);
            assertTrue(solver.constraintsEvidence().contains("seq"));
        }
        Map<String,ModelValue> wrong=new TreeMap<>(references.seed());
        wrong.put(id,new ModelValue(Sort.INT32,0));
        try {references.decode(wrong);fail("wrong String model sort accepted");}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().contains("REFERENCE_STRING_CONTENT"));}
    }
    @Test public void branchTraceAndWrongOutcomeControl() throws Exception {
        Method m=method("basic");Map<String,ModelValue> in=inputs(m,"Abc");Outcome actual=PrimitiveExecution.run(m,in);
        ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),
            project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),temp.newFolder().toPath().resolve("instrumented"),cfg.coverage);
        new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(in,actual),plan,temp.newFolder().toPath().resolve("branch"),System.nanoTime()+30_000_000_000L);
        Outcome wrong=new Outcome(new Value(Sort.BOOL,0,Terms.literal(Sort.BOOL,0)),"",actual.decisions,actual.visited,actual.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,temp.newFolder().toPath().resolve("wrong"));fail("wrong String outcome accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }
}
