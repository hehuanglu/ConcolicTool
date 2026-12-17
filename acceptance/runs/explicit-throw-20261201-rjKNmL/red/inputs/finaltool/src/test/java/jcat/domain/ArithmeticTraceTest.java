package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

public class ArithmeticTraceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,source;
    private Method method;
    private JdtFrontend.Result parsed;
    private String id;
    private void prepare(String body) throws Exception {
        root=temp.newFolder().toPath();source=root.resolve("src");Files.createDirectory(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(source),List.of()),root.resolve("snapshot"));
        assertTrue(parsed.index.usable());
        id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    private Path replay(int x,ControlFlowGraph.Coverage mode,int count,boolean last) throws Exception {
        Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
        PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,ControlFlowGraph.build(method,mode),values);
        ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,outcome);
        Path out=temp.newFolder().toPath();
        new JavaReplay().verify(method,input,root.resolve("snapshot/src"),out.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),
            root.resolve("snapshot"),root.resolve("snapshot/src"),out.resolve("instrumented"),mode);
        new JavaBranchReplay().verify(method,input,plan,out.resolve("trace"),System.nanoTime()+30_000_000_000L);
        List<String> events=Files.readAllLines(out.resolve("trace/arithmetic-trace.txt"));
        assertEquals(count,events.size());
        if(count>0)assertTrue(events.get(events.size()-1).endsWith("="+last));
        return out;
    }
    @Test public void extendedDivisionStopsBeforeLaterDenominator() throws Exception {
        prepare("return 10/x/(x>0?1:2);");
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            replay(0,mode,1,false);replay(1,mode,2,true);
        }
    }
    @Test public void compoundAndRemainderUseExactOriginalOperationSites() throws Exception {
        for(String body:List.of("int y=10;y/=(x>0?x:0);return y;","return 10%(x>0?x:0);","long y=10L;return (int)(y/x);")) {
            prepare(body);
            for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
                replay(0,mode,1,false);replay(1,mode,1,true);
            }
        }
    }
    @Test public void denominatorEffectsAndRepeatedLoopEvaluationsAreObservedOnce() throws Exception {
        prepare("int r=0;for(int i=0;i<2;i++){r+=10/(x++);}return r+x;");
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            Path out=replay(1,mode,2,true);
            List<String> events=Files.readAllLines(out.resolve("trace/arithmetic-trace.txt"));
            assertEquals(events.get(0),events.get(1));
            assertEquals(List.of("0\t"+events.get(0),"1\t"+events.get(1)),
                Files.readAllLines(out.resolve("trace/arithmetic-evaluations.txt")));
        }
    }
    @Test public void omittedDivisorDecisionFailsEvenWhenOutputMatches() throws Exception {
        prepare("return 10/x;");
        Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,1));
        PrimitiveExecution.Outcome correct=PrimitiveExecution.run(method,values);
        List<PrimitiveExecution.Decision> omitted=correct.decisions.stream()
            .filter(d->!d.nodeId.contains("/divisor-nonzero/")).collect(Collectors.toList());
        PrimitiveExecution.Outcome wrong=new PrimitiveExecution.Outcome(correct.value,"",omitted,correct.visited,correct.cfgEdges);
        ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,wrong);
        Path out=temp.newFolder().toPath();
        new JavaReplay().verify(method,input,root.resolve("snapshot/src"),out.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),
            root.resolve("snapshot"),root.resolve("snapshot/src"),out.resolve("instrumented"));
        try {new JavaBranchReplay().verify(method,input,plan,out.resolve("trace"),System.nanoTime()+30_000_000_000L);fail();}
        catch(java.io.IOException expected) {assertEquals("JAVA_ARITHMETIC_TRACE_MISMATCH",expected.getMessage());}
    }
    @Test public void constantArithmeticPreservesCompileTimeNarrowing() throws Exception {
        prepare("final int d=2;byte b=10/d;return b+x;");
        replay(0,ControlFlowGraph.Coverage.BRANCH,0,true);
    }
}
