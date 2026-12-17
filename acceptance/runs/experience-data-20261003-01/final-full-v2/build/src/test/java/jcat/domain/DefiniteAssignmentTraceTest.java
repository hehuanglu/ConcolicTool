package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class DefiniteAssignmentTraceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,src;
    private JdtFrontend.Result parsed;
    private String id;
    private Method lower(String body) throws Exception {
        root=temp.newFolder().toPath();src=root.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        assertTrue("Original Java definite assignment must be valid",parsed.index.usable());
        id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    private void replay(Method m,int x,int expected,ControlFlowGraph.Coverage mode) throws Exception {
        Map<String,ModelValue> values=Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,x));
        PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(m,ControlFlowGraph.build(m,mode),values);
        assertFalse(outcome.partial);assertEquals("",outcome.exception);assertEquals(expected,outcome.value.bits);
        ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,outcome);Path out=temp.newFolder().toPath();
        new JavaReplay().verify(m,input,root.resolve("snapshot/src"),out.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),root.resolve("snapshot"),
            root.resolve("snapshot/src"),out.resolve("instrumented"),mode);
        new JavaBranchReplay().verify(m,input,plan,out.resolve("trace"),System.nanoTime()+30_000_000_000L);
    }
    @Test public void trueAndFalseDefiniteAssignmentSurviveControlProbes() throws Exception {
        for(String body:List.of("int y;if(x>0 && (y=x+1)>1)return y;return 0;",
                "int y;if(x>0 || (y=x-1)>0)return 1;return y;",
                "int y;return x>0 && (y=x+1)>1 ? y : 0;",
                "int y;if(!(x>0 || (y=x-1)>0))return y;return 1;",
                "boolean b;if(x>0 || (b=x<0))return 1;return b?2:0;")) {
            Method m=lower(body);
            boolean assignedTrue=body.contains("y=x+1");
            boolean booleanFalse=body.startsWith("boolean");
            for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
                replay(m,0,assignedTrue || booleanFalse?0:-1,mode);
                replay(m,1,assignedTrue?2:1,mode);
            }
        }
    }
    @Test public void absentForConditionIsDisclosedAsImplicitConstantTrue() throws Exception {
        Method m=lower("for(;;){if(x>0)break;return 0;}return x;");
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            replay(m,0,0,mode);replay(m,1,1,mode);
            Path out=temp.newFolder().toPath();
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),root.resolve("snapshot"),
                root.resolve("snapshot/src"),out.resolve("instrumented"),mode);
            String site=ControlFlowGraph.build(m,mode).nodes.values().stream().filter(n->n.kind==ControlFlowGraph.Kind.LOOP).findFirst().get().decisionSource.nodeId;
            assertTrue(Files.readString(plan.sourceRoot.resolve("branch-sites.txt")).contains("EXCLUDED_CONSTANT\t"+site));
        }
    }
    @Test public void booleanForInitializersAndUpdatersRemainStatementExpressions() throws Exception {
        Method m=lower("boolean flag=false;for(flag=x>0;!flag;flag=true){x++;}return x;");
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            replay(m,0,1,mode);replay(m,1,1,mode);
        }
    }
}
