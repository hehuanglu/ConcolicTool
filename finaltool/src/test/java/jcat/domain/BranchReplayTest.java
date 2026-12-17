package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class BranchReplayTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,source,snapshot;
    private Method method;
    private BranchInstrumentation.Plan plan;
    private void prepare(String body) throws Exception {
        root=temp.newFolder().toPath();source=root.resolve("src/main/java/pkg");Files.createDirectories(source);
        Files.writeString(source.resolve("Sample.java"),"package pkg; public class Sample {public static int f(int x){"+body+"}}");
        source=source.getParent();snapshot=root.resolve("snapshot");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(source),List.of()),snapshot);
        assertTrue(parsed.index.usable());
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
        plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),snapshot,snapshot.resolve("src/main/java"),root.resolve("instrumented"));
    }
    private TestInput input(int value) {
        Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,value));
        return new TestInput(values,PrimitiveExecution.run(method,values));
    }
    private Path replay(TestInput input,String name) throws Exception {
        new JavaReplay().verify(method,input,snapshot.resolve("src/main/java"),root.resolve(name+"-original"));
        Path out=root.resolve(name);
        new JavaBranchReplay().verify(method,input,plan,out,System.nanoTime()+30_000_000_000L);
        return out;
    }
    @Test public void omittedModelEventsWithSameOutputAreRejected() throws Exception {
        prepare("if(x>0)return 1;else return 1;");
        TestInput correct=input(1);
        TestInput omitted=new TestInput(correct.inputs,new Outcome(correct.outcome.value,"",List.of(),correct.outcome.visited));
        new JavaReplay().verify(method,omitted,snapshot.resolve("src/main/java"),root.resolve("omitted-original"));
        try {
            new JavaBranchReplay().verify(method,omitted,plan,root.resolve("omitted"),System.nanoTime()+30_000_000_000L);
            fail("Missing model decisions accepted");
        } catch(java.io.IOException expected) {assertEquals("JAVA_BRANCH_TRACE_MISMATCH",expected.getMessage());}
    }
    @Test public void everyNonconstantCfgDecisionHasAnIndependentProbe() throws Exception {
        prepare("if(x>0 && x<10)return 1;return 0;");
        for(ControlFlowGraph.Node node:ControlFlowGraph.build(method,ControlFlowGraph.Coverage.BRANCH).nodes.values())
            if(node.decisionSource!=null)assertTrue("Unmeasured decision: "+node.decisionSource.nodeId,
                plan.decisionIds.contains(node.decisionSource.nodeId));
    }
    @Test public void wrongBranchWithSameOutputIsRejected() throws Exception {
        prepare("if(x>0)return 1;else return 1;");
        TestInput correct=input(1);List<Decision> wrong=new ArrayList<>();
        for(Decision d:correct.outcome.decisions)wrong.add(new Decision(d.nodeId,d.condition,!d.taken));
        TestInput mutated=new TestInput(correct.inputs,new Outcome(correct.outcome.value,"",wrong,correct.outcome.visited));
        // Original output is still exactly 1: only the independent trace can reject this control.
        new JavaReplay().verify(method,mutated,snapshot.resolve("src/main/java"),root.resolve("original"));
        Path out=root.resolve("wrong");
        try {new JavaBranchReplay().verify(method,mutated,plan,out,System.nanoTime()+30_000_000_000L);fail("Wrong branch accepted");}
        catch(java.io.IOException expected){assertEquals("JAVA_BRANCH_TRACE_MISMATCH",expected.getMessage());}
        assertTrue(Files.readString(out.resolve("trace-verdict.txt")).startsWith("FAIL"));
        assertNotEquals(Files.readString(out.resolve("branch-trace.txt")),Files.readString(out.resolve("expected-control-trace.txt")));
    }
    @Test public void extendedAndPreservesSideEffectsAndOriginalBytes() throws Exception {
        prepare("int a=0;if(x!=0 && ++a>0 && a++>0)return a;return a;");
        byte[] before=Files.readAllBytes(snapshot.resolve("src/main/java/pkg/Sample.java"));
        assertEquals(2,input(1).outcome.value.bits);
        Path positive=replay(input(1),"positive"),zero=replay(input(0),"zero");
        // Two formerly unmeasured final atoms now have independent probes too.
        assertEquals(5,Files.readAllLines(positive.resolve("branch-trace.txt")).size());
        // JDT represents the chain as (x!=0 && ++a>0) && a++>0:
        // both nested short-circuit decisions complete, then the if decision.
        assertEquals(0,input(0).outcome.value.bits);
        assertEquals(3,Files.readAllLines(zero.resolve("branch-trace.txt")).size());
        assertArrayEquals(before,Files.readAllBytes(snapshot.resolve("src/main/java/pkg/Sample.java")));
    }
    @Test public void nestedOrAndTernaryPreserveOrder() throws Exception {
        prepare("int a=0;return (x>0 || ++a>0 || ++a>5) ? (a==0?7:a):9;");
        assertEquals(7,input(1).outcome.value.bits);assertEquals(1,input(0).outcome.value.bits);
        replay(input(1),"positive");replay(input(0),"zero");
    }
    @Test public void constantNarrowingIsLeftUnchangedAndDisclosed() throws Exception {
        prepare("final boolean flag=true;byte b=flag?1:2;if(flag)return b;return 0;");
        assertEquals(2,plan.excludedConstants);assertTrue(plan.decisionIds.isEmpty());
        Path out=replay(input(0),"constant");assertEquals("",Files.readString(out.resolve("branch-trace.txt")));
        assertTrue(Files.readString(plan.sourceRoot.resolve("branch-sites.txt")).contains("EXCLUDED_CONSTANT"));
    }
    @Test public void targetExceptionKeepsOnlyEventsActuallyReached() throws Exception {
        prepare("return x>0 ? 10/(x-1):3;");
        assertEquals("java.lang.ArithmeticException",input(1).outcome.exception);
        Path out=replay(input(1),"exception");assertEquals(1,Files.readAllLines(out.resolve("branch-trace.txt")).size());
    }
}
