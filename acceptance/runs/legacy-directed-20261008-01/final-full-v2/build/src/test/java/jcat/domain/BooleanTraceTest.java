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

public class BooleanTraceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,source;
    private Method method;
    private JdtFrontend.Result parsed;
    private String id;
    private void prepare(String body) throws Exception {
        root=temp.newFolder().toPath();source=root.resolve("src");Files.createDirectory(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(source),List.of()),root.resolve("snapshot"));assertTrue(parsed.index.usable());
        id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    private ConcolicExplorer.TestInput input(int x,ControlFlowGraph.Coverage mode) {
        Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
        return new ConcolicExplorer.TestInput(values,PrimitiveExecution.run(method,ControlFlowGraph.build(method,mode),values));
    }
    private Path trace(ConcolicExplorer.TestInput input,ControlFlowGraph.Coverage mode) throws Exception {
        Path out=temp.newFolder().toPath();
        new JavaReplay().verify(method,input,root.resolve("snapshot/src"),out.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),root.resolve("snapshot"),
            root.resolve("snapshot/src"),out.resolve("instrumented"),mode);
        new JavaBranchReplay().verify(method,input,plan,out.resolve("trace"),System.nanoTime()+30_000_000_000L);
        return out.resolve("trace");
    }
    @Test public void unusedBooleanValueCannotBeDroppedBecauseOutputMatches() throws Exception {
        prepare("boolean unused=x>0;return 1;");
        ConcolicExplorer.TestInput correct=input(1,ControlFlowGraph.Coverage.BRANCH);
        assertEquals(1,Files.readAllLines(trace(correct,ControlFlowGraph.Coverage.BRANCH).resolve("boolean-value-trace.txt")).size());
        List<PrimitiveExecution.Decision> omitted=correct.outcome.decisions.stream().filter(d->!d.nodeId.contains("/boolean-value/" )).collect(Collectors.toList());
        PrimitiveExecution.Outcome wrong=new PrimitiveExecution.Outcome(correct.outcome.value,"",omitted,correct.outcome.visited,correct.outcome.cfgEdges);
        try {trace(new ConcolicExplorer.TestInput(correct.inputs,wrong),ControlFlowGraph.Coverage.BRANCH);fail();}
        catch(java.io.IOException expected) {assertEquals("JAVA_BOOLEAN_VALUE_TRACE_MISMATCH",expected.getMessage());}
    }
    @Test public void assignmentsLogicalAtomsAndDivisorsHaveOneMergedEvaluationOrder() throws Exception {
        for(String body:List.of("boolean flag=x>0;flag&=(x>0?x<2:false);return flag?1:1;",
                "boolean first=x>0;boolean second=first;return second?1:1;",
                "boolean flag=x!=0 && 10/x>0;if(!flag)return 1;return 1;")) {
            prepare(body);
            for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values())for(int x:new int[]{0,1}) {
                Path out=trace(input(x,mode),mode);
                List<String> events=Files.readAllLines(out.resolve("evaluation-trace.txt"));
                assertEquals(events,Files.readAllLines(out.resolve("expected-evaluation-trace.txt")));
                assertTrue(events.size()>Files.readAllLines(out.resolve("branch-trace.txt")).size());
            }
        }
    }
    @Test public void repeatedBooleanSitesRetainEveryLoopEvaluationOrdinal() throws Exception {
        prepare("int i=0;boolean flag;do{flag=i<2;i++;}while(flag);return i+x;");
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            Path out=trace(input(0,mode),mode);
            List<String> events=Files.readAllLines(out.resolve("evaluation-trace.txt"));
            List<String> ordinals=new ArrayList<>();for(int i=0;i<events.size();i++)ordinals.add(i+"\t"+events.get(i));
            assertEquals(ordinals,Files.readAllLines(out.resolve("evaluation-ordinals.txt")));
            assertEquals(9,Files.readAllLines(out.resolve("boolean-value-trace.txt")).size());
        }
    }
}
