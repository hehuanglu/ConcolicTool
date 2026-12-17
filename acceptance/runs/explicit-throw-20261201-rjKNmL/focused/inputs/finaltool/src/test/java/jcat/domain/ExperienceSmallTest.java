package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.codec.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class ExperienceSmallTest {
    private Path project,source,evidence;
    private JdtFrontend.Result frontend;
    @Before public void prepare() throws Exception {
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        String configured=System.getProperty("jcat.checkpoint.evidence");
        project=configured==null?Files.createTempDirectory("experience-small-"):
            Files.createDirectory(Paths.get(configured).resolve("small-"+UUID.randomUUID()));
        source=project.resolve("src/main/java");Files.createDirectories(source);evidence=project.resolve("evidence");Files.createDirectory(evidence);
        Files.copy(root.resolve("acceptance/fixtures/ExperienceSmall.java"),source.resolve("ExperienceSmall.java"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
    }
    private Method method(String name) {
        String id=frontend.index.methods.values().stream().filter(m->m.owner.equals("ExperienceSmall")&&m.name.equals(name)).findFirst().get().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }
    private Map<String,ModelValue> input(Method m,Object... arguments) {
        Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();
        for(int i=0;i<m.parameters.size();i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,arguments[i]);}
        return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));
    }
    private Outcome check(String name,Object expected,String exception,Object... arguments) throws Exception {
        Method m=method(name);Map<String,ModelValue> in=input(m,arguments);
        Outcome actual=PrimitiveExecution.run(m,ControlFlowGraph.build(m,ControlFlowGraph.Coverage.MCDC),in);
        assertEquals(exception,actual.exception);
        if(exception.isEmpty()) {
            if(actual.value.sort==Sort.REFERENCE)assertEquals(expected,actual.value.reference.node.text);
            else assertEquals(((Number)expected).longValue(),actual.value.bits);
        }
        ConcolicExplorer.TestInput test=new ConcolicExplorer.TestInput(in,actual);
        Path out=Files.createDirectory(evidence.resolve("check-"+UUID.randomUUID()));
        new JavaReplay().verify(m,test,source,out.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),out.resolve("instrumented"),ControlFlowGraph.Coverage.MCDC);
        new JavaBranchReplay().verify(m,test,plan,out.resolve("branch"),System.nanoTime()+30_000_000_000L);
        return actual;
    }
    @Test public void constantsHaveResolvedTypeAndDoNotInitializeOwner() throws Exception {
        check("constantInt",2147483647,"",0);check("constantInt",Integer.MIN_VALUE,"",Integer.MAX_VALUE);
        check("constantKinds",Long.MIN_VALUE+65535L-128-32768,"");
        check("shadow",Integer.MIN_VALUE,"",1);
    }
    @Test public void emptyUtf16NullAndBranches() throws Exception {
        check("empty",1,"","");check("empty",0,"",new String(new char[]{0,0xd800}));
        check("empty",null,"java.lang.NullPointerException",(Object)null);
        check("emptyBranch",1,"","");check("emptyBranch",2,"",new String(new char[]{0}));check("emptyBranch",3,"","a");
    }
    @Test public void substringSignedBoundsUtf16AndArgumentSideEffects() throws Exception {
        String text=new String(new char[]{0,'"','\\',0xd800,0xd83d,0xde00});
        for(int begin:new int[]{0,1,3,6})check("tail",text.substring(begin),"",text,begin);
        for(int begin:new int[]{-1,7,Integer.MIN_VALUE,Integer.MAX_VALUE})check("tail",null,"java.lang.StringIndexOutOfBoundsException",text,begin);
        check("tail",null,"java.lang.NullPointerException",null,0);
        check("tailContent",1,"",text,3,text.substring(3));check("tailContent",0,"",text,3,null);
        check("tailOrder",2,"","abc",new int[]{0});check("tailOrder",null,"java.lang.NullPointerException",null,new int[]{0});
        check("tailOrder",null,"java.lang.StringIndexOutOfBoundsException","abc",new int[]{3});
    }
    @Test public void negativeControlsRejectWrongOutcomeAndUnmodeledIdentity() throws Exception {
        Method m=method("empty");Map<String,ModelValue> in=input(m,"");Outcome actual=PrimitiveExecution.run(m,in);
        Outcome wrong=new Outcome(new Value(Sort.BOOL,0,Terms.literal(Sort.BOOL,0)),"",actual.decisions,actual.visited,actual.cfgEdges);
        try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,evidence.resolve("wrong"));fail("wrong empty outcome accepted");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
        Method identity=method("tailIdentity");try {PrimitiveExecution.run(identity,input(identity,"abc",0));fail("derived identity accepted");}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().contains("UNSUPPORTED_DERIVED"));}
        for(String name:List.of("expressionConstant","mutable","wrongOwner")) {
            try {method(name);fail("unsupported boundary accepted: "+name);}catch(IllegalArgumentException expected){assertTrue(expected.toString().contains("UNSUPPORTED"));}
        }
    }
    @Test public void solverWitnessesAndWrongEmptyPredicate() throws Exception {
        String nativePath=System.getProperty("jcat.native");assertNotNull("pinned JNI required",nativePath);
        for(String name:List.of("emptyBranch","tailContent","constantInt")) {
            Method m=method(name);ControlFlowGraph graph=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.MCDC);
            try(Z3Solver solver=new Z3Solver(Paths.get(nativePath))) {
                ConcolicExplorer.Exploration result=new ConcolicExplorer().explore(m,graph,solver,100,System.nanoTime()+60_000_000_000L,
                    test->new JavaReplay().verify(m,test,source,evidence.resolve(name+"-"+UUID.randomUUID())),test->{});
                assertTrue(name,result.tests.size()>1);
            }
        }
    }
}
