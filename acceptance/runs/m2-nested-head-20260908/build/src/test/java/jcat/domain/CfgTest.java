package jcat.domain;

import jcat.domain.PrimitiveIr.Method;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.solver.Z3Solver;
import jcat.domain.ControlFlowGraph.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class CfgTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,src;
    private JdtFrontend.Result parsed;
    private String methodId;
    private Method lower(String body) throws Exception {
        root=temp.newFolder().toPath();src=root.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        assertTrue(parsed.index.usable());
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        methodId=id;return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    @Test public void explicitGraphContractExists() throws Exception {Class.forName("jcat.domain.ControlFlowGraph");}
    @Test public void defaultInMiddleDoesNotStealMatchingCase() throws Exception {
        Method m=lower("int r=0;switch(x){case 1:r=1;break;default:r=4;case 2:r+=2;}return r;");
        assertEquals(2,PrimitiveExecution.run(m,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,2))).value.bits);
        assertEquals(6,PrimitiveExecution.run(m,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,9))).value.bits);
        replay(m,2,2);replay(m,9,6);
    }
    private PrimitiveExecution.Outcome run(Method method,Coverage mode,int value) {
        return PrimitiveExecution.run(method,ControlFlowGraph.build(method,mode),Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,value)));
    }
    private void replay(Method method,int value,int expected) throws Exception {
        for(Coverage mode:Coverage.values()) {
            Map<String,ModelValue> inputs=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,value));
            PrimitiveExecution.Outcome result=run(method,mode,value);assertEquals(expected,result.value.bits);
            ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(inputs,result);
            Path output=temp.newFolder().toPath();
            new JavaReplay().verify(method,input,root.resolve("snapshot/src"),output.resolve("original"));
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(methodId),
                root.resolve("snapshot"),root.resolve("snapshot/src"),output.resolve("instrumented"),mode);
            new JavaBranchReplay().verify(method,input,plan,output.resolve("trace"),System.nanoTime()+30_000_000_000L);
        }
    }
    private List<Edge> dispatchEdges(ControlFlowGraph graph) {
        return graph.nodes.values().stream().filter(n->n.kind==Kind.SWITCH).findFirst().get().edges;
    }
    @Test public void branchAndMcdcHaveDifferentDecisionGraphs() throws Exception {
        Method m=lower("if(x>0 && x<10)return 1;return 0;");
        ControlFlowGraph branch=ControlFlowGraph.build(m,Coverage.BRANCH),mcdc=ControlFlowGraph.build(m,Coverage.MCDC);
        assertEquals(1,branch.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
        assertEquals(2,mcdc.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
        assertEquals(branch.canonical(),ControlFlowGraph.build(m,Coverage.BRANCH).canonical());
        assertNotEquals(branch.canonical(),mcdc.canonical());
        assertEquals(1,run(m,Coverage.MCDC,0).decisions.stream().filter(d->d.nodeId.contains("/mcdc-condition/")).count());
        replay(m,0,0);replay(m,5,1);replay(m,20,0);
    }
    @Test public void fallThroughDoesNotCreditSecondDispatch() throws Exception {
        Method m=lower("int r=0;switch(x){case 1:r++;case 2:r+=2;break;default:r=9;}return r;");
        ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);List<Edge> edges=dispatchEdges(graph);
        assertEquals(3,edges.size());assertTrue(edges.stream().allMatch(Edge::coverageGoal));
        assertTrue(edges.stream().allMatch(e->graph.nodes.get(e.target).kind==Kind.CASE));
        PrimitiveExecution.Outcome outcome=run(m,Coverage.BRANCH,1);
        assertTrue(outcome.cfgEdges.contains(edges.get(0).id));assertFalse(outcome.cfgEdges.contains(edges.get(1).id));
        assertTrue(outcome.visited.contains(edges.get(1).target)); // Body reached, branch not selected.
        replay(m,1,3);replay(m,2,2);replay(m,7,9);
    }
    @Test public void noDefaultExitIsNotACaseGoal() throws Exception {
        Method m=lower("int r=4;switch(x){case 1:r=8;}return r;");
        List<Edge> edges=dispatchEdges(ControlFlowGraph.build(m,Coverage.BRANCH));
        assertEquals(2,edges.size());assertEquals(1,edges.stream().filter(Edge::coverageGoal).count());
        assertEquals(EdgeKind.NO_MATCH,edges.get(1).kind);
        assertTrue(run(m,Coverage.BRANCH,9).cfgEdges.contains(edges.get(1).id));replay(m,9,4);
    }
    @Test public void groupedLabelsRemainDistinctAndSelectorRunsOnce() throws Exception {
        Method m=lower("int r=0;switch(x++){case 1:case 2:r=10;break;default:r=20;}return r+x;");
        List<Edge> edges=dispatchEdges(ControlFlowGraph.build(m,Coverage.BRANCH));assertEquals(3,edges.size());
        assertTrue(run(m,Coverage.BRANCH,1).cfgEdges.contains(edges.get(0).id));
        assertFalse(run(m,Coverage.BRANCH,1).cfgEdges.contains(edges.get(1).id));
        replay(m,1,12);replay(m,2,13);replay(m,9,30);
    }
    @Test public void nestedBreakAndReturnUseLexicalTargets() throws Exception {
        Method m=lower("int r=0;switch(x){case 1:switch(x+1){case 2:r=4;break;default:return 99;}r++;break;default:return 7;}return r;");
        replay(m,1,5);replay(m,2,7);
    }
    @Test public void emptySwitchStillEvaluatesSelectorAndDefaultOnlyExecutes() throws Exception {
        Method m=lower("switch(x++){}return x;");replay(m,4,5);
        m=lower("switch(x){default:x+=3;}return x;");replay(m,4,7);
    }
    @Test public void mcdcShortCircuitNegationKeepsSideEffects() throws Exception {
        Method m=lower("int r=0;if(!(x>0 && ++r>0) || ++r>1)return r+10;return r;");
        replay(m,0,10);replay(m,1,12);
    }
    @Test public void switchSelectorExceptionIsNotDefault() throws Exception {
        Method m=lower("switch(10/x){case 1:return 1;default:return 2;}");
        ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        PrimitiveExecution.Outcome result=PrimitiveExecution.run(m,graph,
            Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,0)));
        assertEquals("java.lang.ArithmeticException",result.exception);
        EdgeKind throwKind=EdgeKind.valueOf("THROW");
        for(Edge edge:dispatchEdges(graph))if(edge.kind!=throwKind)assertFalse(result.cfgEdges.contains(edge.id));
        assertTrue(result.cfgEdges.stream().anyMatch(id->id.contains("/edge/THROW/")));
        ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,0)),result);
        Path output=temp.newFolder().toPath();
        new JavaReplay().verify(m,input,root.resolve("snapshot/src"),output.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(methodId),root.resolve("snapshot"),root.resolve("snapshot/src"),output.resolve("instrumented"));
        new JavaBranchReplay().verify(m,input,plan,output.resolve("trace"),System.nanoTime()+30_000_000_000L);
    }
    @Test public void expressionExceptionHasExplicitCfgExit() throws Exception {
        Method m=lower("return 10/x;");ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        String exceptionalExit=(String)graph.getClass().getField("exceptionalExit").get(graph);
        Node exceptional=graph.nodes.get(exceptionalExit);
        assertEquals(Kind.valueOf("THROW"),exceptional.kind);assertTrue(exceptional.edges.isEmpty());
        Node returned=graph.nodes.values().stream().filter(n->n.kind==Kind.RETURN).findFirst().get();
        assertEquals(List.of(EdgeKind.RETURN,EdgeKind.valueOf("THROW")),returned.edges.stream().map(e->e.kind).collect(java.util.stream.Collectors.toList()));
        PrimitiveExecution.Outcome normal=PrimitiveExecution.run(m,graph,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,2)));
        assertEquals(5,normal.value.bits);assertTrue(normal.exception.isEmpty());
        assertFalse(normal.cfgEdges.stream().anyMatch(id->id.contains("/edge/THROW/")));
        PrimitiveExecution.Outcome thrown=PrimitiveExecution.run(m,graph,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,0)));
        assertEquals("java.lang.ArithmeticException",thrown.exception);assertNull(thrown.value);
        assertTrue(thrown.visited.contains(exceptionalExit));
        assertTrue(thrown.cfgEdges.stream().anyMatch(id->id.contains("/edge/THROW/")));
        replay(m,2,5);
    }
    @Test public void ternaryReturnIsExecutableExpressionCfg() throws Exception {
        Method m=lower("return x>0 ? x++ : --x;");
        for(Coverage mode:Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(m,mode);
            assertEquals(1,graph.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
            assertEquals(2,graph.nodes.values().stream().filter(n->n.kind==Kind.RETURN).count());
            assertFalse(graph.nodes.values().stream().filter(n->n.kind==Kind.RETURN).anyMatch(n->n.expression.op.equals("?:")));
        }
        replay(m,2,2);replay(m,0,-1);
    }
    @Test public void nestedControlUnderArithmeticAndCastIsLoweredRecursively() throws Exception {
        Method m=lower("return 10+(x>0?x:2);");
        ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        assertEquals(1,graph.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
        assertFalse(graph.nodes.values().stream().filter(n->n.kind==Kind.RETURN)
            .anyMatch(n->n.expression.op.equals("?:")));
        replay(m,3,13);replay(m,0,12);

        m=lower("return (int)(x>0?x:2);");
        graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        assertEquals(1,graph.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
        replay(m,3,3);replay(m,0,2);
    }
    @Test public void nestedShortCircuitIsLoweredOnlyOnSelectedTernaryPath() throws Exception {
        Method m=lower("return (x>0 && 10/x>0)?1:2;");
        ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        assertTrue(graph.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count()>=2);
        PrimitiveExecution.Outcome zero=run(m,Coverage.BRANCH,0);
        assertEquals(2,zero.value.bits);assertTrue(zero.exception.isEmpty());
        PrimitiveExecution.Outcome positive=run(m,Coverage.BRANCH,1);
        assertEquals(1,positive.value.bits);assertTrue(positive.exception.isEmpty());
        replay(m,0,2);replay(m,1,1);
    }
    @Test public void logicalAssignmentCfgPreservesShortCircuitSideEffects() throws Exception {
        Method m=lower("boolean b=false;b=x>0 && ++x>1;return b?x:-x;");
        ControlFlowGraph branch=ControlFlowGraph.build(m,Coverage.BRANCH),mcdc=ControlFlowGraph.build(m,Coverage.MCDC);
        assertEquals(2,branch.decisionGroups.size());assertEquals(2,mcdc.decisionGroups.size());
        assertEquals(3,branch.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
        assertEquals(3,mcdc.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
        replay(m,0,0);replay(m,1,2);
        m=lower("boolean b=x>0 && ++x>1;return b?x:-x;");
        replay(m,0,0);replay(m,1,2);
    }
    @Test public void loopCfgPreservesContinueBreakAndUpdateOrder() throws Exception {
        Method m=lower("int r=0;while(r<3){r++;if(r==2)continue;if(r==3)break;}return r;");
        for(Coverage mode:Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(m,mode);
            assertTrue(graph.nodes.values().stream().anyMatch(n->n.kind.name().equals("LOOP")));
            assertTrue(graph.nodes.values().stream().flatMap(n->n.edges.stream()).anyMatch(e->e.kind.name().equals("CONTINUE")));
            assertTrue(graph.nodes.values().stream().flatMap(n->n.edges.stream()).anyMatch(e->e.kind.name().equals("BREAK")));
        }
        replay(m,0,3);
        m=lower("int r=0;do{r++;}while(x>0&&r<3);return r;");replay(m,0,1);replay(m,1,3);
        m=lower("int i=0;int r=0;for(;i<3;i++){if(i==1)continue;r+=i;}return r;");replay(m,0,2);
    }
    @Test public void loopBoundProducesPartialInsteadOfInfeasible() throws Exception {
        Method m=lower("int r=0;while(x>=0){r++;}return r;");ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(m,graph,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,0)));
        assertTrue(outcome.partial);assertNull(outcome.value);assertTrue(outcome.exception.isEmpty());
        String whileDecision=graph.nodes.values().stream().filter(n->n.kind==Kind.LOOP).findFirst().get().decisionSource.nodeId;
        assertEquals(4,outcome.decisions.stream().filter(d->d.nodeId.equals(whileDecision)).count());
        assertEquals(3,outcome.cfgEdges.stream().filter(id->id.contains("/edge/BACK/")).count());
        m=lower("int r=0;do{r++;}while(x>=0);return r;");graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        outcome=PrimitiveExecution.run(m,graph,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,0)));
        assertTrue(outcome.partial);String doDecision=graph.nodes.values().stream().filter(n->n.kind==Kind.DO_LOOP).findFirst().get().decisionSource.nodeId;
        assertEquals(3,outcome.decisions.stream().filter(d->d.nodeId.equals(doDecision)).count());
        assertEquals(2,outcome.cfgEdges.stream().filter(id->id.contains("/edge/BACK/")).count());
    }
    @Test public void labeledBreakAndContinueUseNamedLexicalTargets() throws Exception {
        Method m=lower("int r=0;int i=0;outer:while(i<2){i++;int j=0;while(j<2){j++;if(j==1)continue outer;r+=10;}r++;}return r+i;");
        ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        assertTrue(graph.nodes.values().stream().flatMap(n->n.edges.stream()).anyMatch(e->e.kind==EdgeKind.CONTINUE));
        replay(m,0,2);
        m=lower("block:{if(x>0)break block;x+=3;}return x;");
        graph=ControlFlowGraph.build(m,Coverage.BRANCH);
        Edge labeledBreak=graph.nodes.values().stream().flatMap(n->n.edges.stream()).filter(e->e.kind==EdgeKind.BREAK).findFirst().get();
        assertEquals(Kind.RETURN,graph.nodes.get(labeledBreak.target).kind);
        replay(m,1,1);replay(m,0,3);
        m=lower("int i=0;int r=0;outer:for(;i<3;i++){if(i==1)continue outer;r+=i;}return r;");
        replay(m,0,2);
    }
    @Test public void referenceNullIsExplicitlyUnsupported() throws Exception {
        try {lower("Object a=null;return a==null?1:2;");fail("Reference accepted");}
        catch(IllegalArgumentException failure) {assertTrue(failure.getMessage(),failure.getMessage().startsWith("UNSUPPORTED_OBJECT_NULL:"));}
    }
    @Test public void wrongSelectedCaseWithSameOutputIsRejected() throws Exception {
        Method m=lower("switch(x){case 1:return 1;default:return 1;}");
        PrimitiveExecution.Outcome correct=run(m,Coverage.BRANCH,1);
        List<PrimitiveExecution.Decision> wrong=new ArrayList<>();
        for(PrimitiveExecution.Decision d:correct.decisions)wrong.add(new PrimitiveExecution.Decision(d.nodeId,d.condition,!d.taken));
        ConcolicExplorer.TestInput mutated=new ConcolicExplorer.TestInput(Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,1)),
            new PrimitiveExecution.Outcome(correct.value,"",wrong,correct.visited,correct.cfgEdges));
        Path output=temp.newFolder().toPath();
        new JavaReplay().verify(m,mutated,root.resolve("snapshot/src"),output.resolve("original"));
        BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(methodId),root.resolve("snapshot"),root.resolve("snapshot/src"),output.resolve("instrumented"));
        try {new JavaBranchReplay().verify(m,mutated,plan,output.resolve("trace"),System.nanoTime()+30_000_000_000L);fail("Wrong selected case accepted");}
        catch(java.io.IOException expected) {assertEquals("JAVA_BRANCH_TRACE_MISMATCH",expected.getMessage());}
    }
    @Test public void charSelectorAndConstantLabelFollowJavaPromotion() throws Exception {
        Method m=lower("switch((char)x){case 'A':return 1;case 65535:return 2;default:return 3;}");
        replay(m,65,1);replay(m,-1,2);
    }
    @Test public void solverCanExploreAllSwitchAlternatives() throws Exception {
        Method m=lower("switch(x){case 1:return 10;case 2:return 20;default:return 30;}");
        Path nativePath=Paths.get(System.getProperty("jcat.native","../original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin"));
        try(Z3Solver solver=new Z3Solver(nativePath)) {
            ConcolicExplorer.Exploration result=new ConcolicExplorer().explore(m,solver,100,System.nanoTime()+60_000_000_000L,input-> {
                Path out=temp.newFolder().toPath();new JavaReplay().verify(m,input,root.resolve("snapshot/src"),out.resolve("original"));
            });
            Set<Long> values=new HashSet<>();result.tests.forEach(t->values.add(t.outcome.value.bits));
            assertEquals(Set.of(10L,20L,30L),values);assertFalse(result.partial);
        }
    }
    @Test public void mcdcReportRequiresIndependentConditionPairs() throws Exception {
        Method m=lower("if(x>0 && x<10)return 1;return 0;");
        ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.MCDC);
        List<ConcolicExplorer.TestInput> tests=new ArrayList<>();
        for(int value:new int[]{0,5,20}) {
            Map<String,ModelValue> input=Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,value));
            tests.add(new ConcolicExplorer.TestInput(input,PrimitiveExecution.run(m,graph,input)));
        }
        McDcReport report=McDcReport.analyze(graph,tests);
        assertEquals(2,report.witnesses.size());assertTrue(report.missing.isEmpty());
        assertEquals("MASKING_SHORT_CIRCUIT",McDcReport.POLICY);
        assertTrue(report.canonical().stream().allMatch(line->!line.contains("INFEASIBLE")));
    }
    @Test public void mcdcMissingWitnessIsNotCalledInfeasible() throws Exception {
        Method m=lower("if(x>0 && x<10)return 1;return 0;");ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.MCDC);
        List<ConcolicExplorer.TestInput> tests=new ArrayList<>();
        for(int value:new int[]{0,5}) {
            Map<String,ModelValue> input=Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,value));
            tests.add(new ConcolicExplorer.TestInput(input,PrimitiveExecution.run(m,graph,input)));
        }
        McDcReport report=McDcReport.analyze(graph,tests);
        assertEquals(1,report.witnesses.size());assertEquals(1,report.missing.size());
        assertTrue(report.canonical().stream().anyMatch(line->line.startsWith("NOT_WITNESSED")));
    }
    @Test public void branchGraphCannotProduceMcdcReport() throws Exception {
        Method m=lower("if(x>0)return 1;return 0;");
        try {McDcReport.analyze(ControlFlowGraph.build(m,Coverage.BRANCH),List.of());fail("BRANCH accepted");}
        catch(IllegalArgumentException expected){assertEquals("MCDC_GRAPH_REQUIRED",expected.getMessage());}
    }
    @Test public void mcdcKeepsDecisionOutcomeWhenBranchesMerge() throws Exception {
        Method m=lower("if(x>0){}return 1;");ControlFlowGraph graph=ControlFlowGraph.build(m,Coverage.MCDC);
        List<ConcolicExplorer.TestInput> tests=new ArrayList<>();
        for(int value:new int[]{-1,1}) {
            Map<String,ModelValue> input=Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,value));
            tests.add(new ConcolicExplorer.TestInput(input,PrimitiveExecution.run(m,graph,input)));
        }
        McDcReport report=McDcReport.analyze(graph,tests);
        assertEquals(1,report.witnesses.size());assertTrue(report.missing.isEmpty());
    }
}
