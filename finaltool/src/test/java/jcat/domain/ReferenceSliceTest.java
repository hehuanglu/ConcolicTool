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

public class ReferenceSliceTest {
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
        assertFalse(out.partial);assertEquals(exception,out.exception);
        if(exception.isEmpty())assertEquals(expected,out.value.bits);
        Path replay=temp.newFolder().toPath().resolve("original");
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,replay);
        return out;
    }
    @Test public void stringInputPoolKeepsAliasDistinctContentAndNullSeparate() {
        Method m=method("equalsText");ReferenceInputs pool=new ReferenceInputs(m);
        String a=new String("x"),b=new String("x");
        Map<String,ModelValue> distinct=inputs(m,a,b),aliased=inputs(m,a,a),nullable=inputs(m,null,"");
        String left=m.parameters.get(0).id,right=m.parameters.get(1).id;
        assertNotEquals(distinct.get(left).bits,distinct.get(right).bits);
        assertEquals(aliased.get(left).bits,aliased.get(right).bits);
        assertEquals(0,nullable.get(left).bits);assertNotEquals(0,nullable.get(right).bits);
        ValueGraph graph=pool.graph(distinct,PrimitiveExecution.run(m,distinct).value);
        assertNotEquals(graph.roots.get(left).reference,graph.roots.get(right).reference);
        assertEquals(graph.node(graph.roots.get(left)).text,graph.node(graph.roots.get(right)).text);
        assertEquals(ValueGraphJson.encode(graph),ValueGraphJson.encode(ValueGraphJson.decode(ValueGraphJson.encode(graph))));
        Map<String,ModelValue> wrong=new TreeMap<>(distinct);
        wrong.put(left,new ModelValue(Sort.REFERENCE,999));
        try {pool.decode(wrong);fail("dangling input identity accepted");}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().contains("REFERENCE_ID_TYPE"));}
    }
    @Test public void originalStringBoundsUtf16AndEscapesReplay() throws Exception {
        check("basic",0,"","");check("basic",0,"","Bcd");check("basic",1,"","Abc");
        check("substring",0,"","ab");check("substring",0,"","axx");check("substring",1,"","abc");
        String s=new String(new char[]{0xd83d,0xde00,0xd800,'"','\\',0});
        check("charAt",0xd83d,"",s,0);check("charAt",0xd800,"",s,2);
        check("charAt",0,"java.lang.StringIndexOutOfBoundsException","",0);
        check("charAt",0,"java.lang.StringIndexOutOfBoundsException","abc",-1);
        check("charAt",0,"java.lang.NullPointerException",null,0);
        check("equalsText",1,"",s,new String(s.toCharArray()));check("equalsText",0,"","",null);
        Method m=method("slice");Map<String,ModelValue> in=inputs(m,s,1,3);Outcome out=PrimitiveExecution.run(m,in);
        assertEquals(new String(new char[]{0xde00,0xd800}),out.value.reference.node.text);
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,temp.newFolder().toPath().resolve("substring"));
        check("slice",0,"java.lang.StringIndexOutOfBoundsException","abc",2,1);
    }
    @Test public void listEmptyNullUnboxingDualAndAliasReplay() throws Exception {
        check("first",-1,"",new ArrayList<Integer>());check("first",7,"",Arrays.asList(7,9));
        check("first",0,"java.lang.NullPointerException",(Object)null);
        check("first",0,"java.lang.NullPointerException",Arrays.asList((Integer)null));
        List<Integer> a=Arrays.asList(1,2),b=Arrays.asList(3);
        check("dual",21,"",a,b);check("alias",1,"",a,a);check("alias",0,"",a,b);check("localAlias",2,"",a);
        check("get",0,"java.lang.IndexOutOfBoundsException",Collections.emptyList(),0);
    }
    @Test public void arraysLengthIndexExceptionsAndOrderReplay() throws Exception {
        check("array",7,"",new int[]{7},0);check("array",0,"java.lang.ArrayIndexOutOfBoundsException",new int[0],0);
        check("array",0,"java.lang.ArrayIndexOutOfBoundsException",new int[]{7},-1);check("array",0,"java.lang.NullPointerException",null,0);
        check("length",0,"",new int[0]);check("length",3,"",new int[]{0,1,2});
        check("longArray",Long.MIN_VALUE,"",new long[]{Long.MIN_VALUE},0);check("charArray",65535,"",new char[]{0xffff},0);
        check("order",8,"",new int[]{7},0);check("nested",'a',"","ab",0);check("nested",'b',"","ab",1);
    }
    @Test public void solverFindsStringAndListWitnessesAndNativeBounds() throws Exception {
        String configured=System.getProperty("jcat.native");Assume.assumeNotNull(configured);
        for(String name:List.of("basic","substring","first")) {
            Method m=method(name);ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),
                project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),temp.newFolder().toPath().resolve("instrumented"),cfg.coverage);
            List<Outcome> outcomes=new ArrayList<>();
            try(Z3Solver solver=new Z3Solver(Paths.get(configured))) {
                ConcolicExplorer.Exploration explored=new ConcolicExplorer().explore(m,cfg,solver,12,System.nanoTime()+60_000_000_000L,input->{
                    Path out=temp.newFolder().toPath().resolve("replay");new JavaReplay().verify(m,input,source,out);
                    new JavaBranchReplay().verify(m,input,plan,out.resolve("branch"),System.nanoTime()+30_000_000_000L);outcomes.add(input.outcome);
                });
                assertFalse(name,explored.tests.isEmpty());
            }
            assertTrue(name,outcomes.stream().anyMatch(o->o.exception.equals("java.lang.NullPointerException")));
            assertTrue(name,outcomes.stream().anyMatch(o->o.exception.isEmpty() && o.value.bits==(name.equals("first")?-1:0)));
            assertTrue(name,outcomes.stream().anyMatch(o->o.exception.isEmpty() && (name.equals("first")?o.value.bits!=-1:o.value.bits==1)));
        }
    }
    @Test public void stringSolverWitnessesAndNativeBounds() throws Exception {
        String configured=System.getProperty("jcat.native");Assume.assumeNotNull(configured);
        for(String name:List.of("basic","substring")) {
            Method m=method(name);ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),
                project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),temp.newFolder().toPath().resolve("instrumented"),cfg.coverage);
            List<Outcome> outcomes=new ArrayList<>();
            try(Z3Solver solver=new Z3Solver(Paths.get(configured))) {
                ConcolicExplorer.Exploration explored=new ConcolicExplorer().explore(m,cfg,solver,12,System.nanoTime()+60_000_000_000L,input->{
                    Path out=temp.newFolder().toPath().resolve("replay");new JavaReplay().verify(m,input,source,out);
                    new JavaBranchReplay().verify(m,input,plan,out.resolve("branch"),System.nanoTime()+30_000_000_000L);outcomes.add(input.outcome);
                });
                assertFalse(name,explored.tests.isEmpty());
            }
            assertTrue(name,outcomes.stream().anyMatch(o->o.exception.equals("java.lang.NullPointerException")));
            assertTrue(name,outcomes.stream().anyMatch(o->o.exception.isEmpty() && o.value.bits==0));
            assertTrue(name,outcomes.stream().anyMatch(o->o.exception.isEmpty() && o.value.bits==1));
        }
    }
    @Test public void corruptStringOutcomeDoesNotPassOriginalReplay() throws Exception {
        Method m=method("basic");Map<String,ModelValue> in=inputs(m,"Abc");Outcome actual=PrimitiveExecution.run(m,in);
        assertEquals(1,actual.value.bits);
        Outcome wrong=new Outcome(new PrimitiveExecution.Value(Sort.BOOL,0,Terms.literal(Sort.BOOL,0)),"",
            actual.decisions,actual.visited,actual.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,
            temp.newFolder().toPath().resolve("wrong-string"));fail("false String oracle accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }
    @Test public void corruptOutcomeDoesNotPassOriginalReplay() throws Exception {
        Method m=method("first");Map<String,ModelValue> in=inputs(m,Collections.emptyList());Outcome actual=PrimitiveExecution.run(m,in);
        Outcome wrong=new Outcome(new PrimitiveExecution.Value(Sort.INT32,0,Terms.literal(Sort.INT32,0)),"",actual.decisions,actual.visited,actual.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,temp.newFolder().toPath().resolve("wrong"));fail("false oracle accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }
}
