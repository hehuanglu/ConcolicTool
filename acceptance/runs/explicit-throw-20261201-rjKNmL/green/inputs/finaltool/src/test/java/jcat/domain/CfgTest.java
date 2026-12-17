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
    @Test public void returnAssignmentWithNestedControlReturnsValue() throws Exception {
        Method m=lower("return x=(x>0?7:9);");
        replay(m,1,7);replay(m,0,9);
    }
    @Test public void compoundAssignmentCapturesLeftBeforeControlledRhs() throws Exception {
        Method m=lower("int y=3;y+=(x>0?(y=5):2);return y;");
        replay(m,1,8);replay(m,0,5);
    }
    @Test public void nestedTernaryPreservesIntermediatePromotion() throws Exception {
        Method m=lower("return (int)((x>0?-2:0L)>>>1);");
        replay(m,1,-1);replay(m,0,0);
    }
    @Test public void compoundNarrowingAndReturnedAssignmentKeepJavaOrder() throws Exception {
        Method m=lower("byte y=127;y+=(x>0?(y=2):0);return y;");
        replay(m,1,-127);replay(m,0,127);
        m=lower("int y=3;return y+=(x>0?(y=5):2);");
        replay(m,1,8);replay(m,0,5);
    }
    @Test public void extendedDivisionThrowsBeforeLaterControl() throws Exception {
        Method m=lower("return 10/x/(x>0?1:2);");
        for(Coverage mode:Coverage.values()) {
            PrimitiveExecution.Outcome result=run(m,mode,0);
            assertEquals("java.lang.ArithmeticException",result.exception);
            ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(
                Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,0)),result);
            Path output=temp.newFolder().toPath();
            new JavaReplay().verify(m,input,root.resolve("snapshot/src"),output.resolve("original"));
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(methodId),
                root.resolve("snapshot"),root.resolve("snapshot/src"),output.resolve("instrumented"),mode);
            new JavaBranchReplay().verify(m,input,plan,output.resolve("trace"),System.nanoTime()+30_000_000_000L);
        }
    }
    @Test public void explicitGraphContractExists() throws Exception {Class.forName("jcat.domain.ControlFlowGraph");}
    @Test public void chainedBlockLabelsRetainBothBreakTargets() throws Exception {
        Method method=lower("int r=1;outer:inner:{if(x>0)break inner;r+=2;}return r;");
        replay(method,1,1);replay(method,0,3);
        method=lower("int r=1;outer:inner:{if(x>0)break outer;r+=2;}return r;");
        replay(method,1,1);replay(method,0,3);
    }
    @Test public void chainedForContinueReachesUpdate() throws Exception {
        Method method=lower("int i=0,r=0;outer:inner:for(;i<2;i++){if(i==0)continue inner;r+=10;}return r+i+x;");
        replay(method,0,12);
        for(Coverage mode:Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(method,mode);
            Node jump=graph.nodes.values().stream().filter(n->n.edges.stream().anyMatch(e->e.kind==EdgeKind.CONTINUE)).findFirst().get();
            Node update=graph.nodes.get(jump.edges.get(0).target);
            assertEquals(Kind.EVAL,update.kind);
            assertEquals("i++",Files.readString(src.resolve("Sample.java")).substring(update.source.start,update.source.start+update.source.length));
        }
    }
    @Test public void chainedWhileAndDoContinueRetainEvaluationOrder() throws Exception {
        Method method=lower("int i=0,r=0;outer:inner:while((i<2?++i:0)>0){r+=i;continue inner;}return r+i+x;");
        replay(method,0,5);
        method=lower("int i=0,r=0;outer:inner:do{i++;r+=i;continue inner;}while(i<2);return r+i+x;");
        replay(method,0,5);
    }
    @Test public void chainedLabelConstructsKeepOriginalSourceMapping() throws Exception {
        Method method=lower("outer:inner:for(int i=0;i<2;i++){if(x>0)break inner;}return x;");
        String source=Files.readString(src.resolve("Sample.java"));
        for(Coverage mode:Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(method,mode);
            List<Node> labels=new ArrayList<>();
            for(Node node:graph.nodes.values()) {
                String text=source.substring(node.source.start,node.source.start+node.source.length);
                if(text.startsWith("outer:") || text.startsWith("inner:"))labels.add(node);
            }
            assertEquals("Both label declarations need their own construct identity",2,labels.size());
            for(Node label:labels) {
                assertEquals(Kind.JUMP,label.kind);assertEquals("source",label.source.role);
                assertEquals(label.source.nodeId,label.source.originNodeId);
                assertEquals(1,label.edges.size());assertEquals(EdgeKind.NORMAL,label.edges.get(0).kind);
            }
            Set<String> joined=new HashSet<>();
            for(String line:parsed.registry.provenance(graph.sources()))joined.add(line.split("\t",2)[0]);
            // Provenance also includes original ancestors for derived refs;
            // require every emitted identity, rather than equal row counts.
            for(Semantics.SourceRef ref:graph.sources())assertTrue(joined.contains(ref.nodeId));
        }
    }
    @Test public void chainedOuterLabelIsNotSilentlyTreatedAsLoopAlias() throws Exception {
        root=temp.newFolder().toPath();src=root.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){outer:inner:for(int i=0;i<2;i++){continue outer;}return x;}}");
        parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        assertFalse("Outer label names a labeled statement, not an iteration statement",parsed.index.usable());
    }
    @Test public void chainedForDeclarationAndUpdateListKeepSourceOrder() throws Exception {
        Method method=lower("int r=0;outer:inner:for(int i=0,j=i+1;i<2;i++,j+=2){if(i==0)continue inner;r+=j;}return r+x;");
        replay(method,0,3);
        method=lower("int r=0;for(int i=(x>0?1:0),j=i+1;i<2;i++,j+=2){r+=j;}return r;");
        replay(method,0,4);replay(method,1,2);
    }
    @Test public void nestedControlsAreExplicitInEveryConsumer() throws Exception {
        for(String body:List.of(
                "if((x>0?1:0)==1)return 7;return 9;",
                "int i=0;while((i<2?++i:0)>0){}return i;",
                "int i=0;do{i++;}while((i<2?1:0)>0);return i;",
                "int i=0;for(;(i<2?1:0)>0;i++){}return i;",
                "switch((x>0?++x:--x)+1){case 3:return x;default:return 9;}",
                "return ((x>0?1:0)>0 && (x<2?true:false))?7:9;")) {
            Method method=lower(body);
            for(Coverage mode:Coverage.values()) {
                ControlFlowGraph graph=ControlFlowGraph.build(method,mode);
                for(Node node:graph.nodes.values())assertNoHiddenControl(node.expression,node.id);
            }
        }
    }
    private void assertNoHiddenControl(PrimitiveIr.Expr expression,String owner) {
        if(expression==null)return;
        assertFalse("Hidden control in "+owner+": "+expression.op,Set.of("?:","&&","||").contains(expression.op));
        for(PrimitiveIr.Expr child:expression.args)assertNoHiddenControl(child,owner);
    }
    @Test public void nestedLoopConditionsReevaluateOnContinue() throws Exception {
        Method method=lower("int i=0;int r=0;while((i<2?++i:0)>0){r+=i;continue;}return r+i;");
        replay(method,0,5);
        method=lower("int i=0;do{i++;continue;}while((i<2?1:0)>0);return i;");
        replay(method,0,2);
        method=lower("int i=0;int r=0;for(;(i<2?1:0)>0;i++){r+=i;continue;}return r+i;");
        replay(method,0,3);
    }
    @Test public void nestedSelectorAndBooleanLeafPreserveEffects() throws Exception {
        Method method=lower("switch((x>0?++x:--x)+1){case 3:return x;default:return x+10;}");
        replay(method,1,2);replay(method,0,9);
        method=lower("int r=0;if((x>0?++r:--r)>0 && (x<2?++r:--r)>0)return r;return r+10;");
        replay(method,1,2);replay(method,0,9);replay(method,2,10);
    }
    @Test public void nestedConditionHasGoldenDecisionMapping() throws Exception {
        Method method=lower("if((x>0?1:0)==1)return 7;return 9;");
        String source=Files.readString(src.resolve("Sample.java"));
        for(Coverage mode:Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(method,mode);
            List<String> mapped=new ArrayList<>();
            assertTrue(parsed.registry.provenance(graph.sources()).size()>=graph.sources().size());
            Semantics.SourceRef valid=graph.sources().get(0);
            Semantics.SourceRef forged=new Semantics.SourceRef(valid.snapshotId,valid.fileId,valid.nodeId,
                valid.start+1,valid.length,valid.originNodeId,valid.role);
            try {parsed.registry.provenance(List.of(forged));fail("Forged span accepted");}
            catch(IllegalArgumentException expected) {assertTrue(expected.getMessage().startsWith("INVALID_SOURCE_PROVENANCE"));}
            for(Node node:graph.nodes.values())if(node.kind==Kind.DECISION) {
                assertEquals(parsed.index.methodSources.get(methodId).snapshotId,node.source.snapshotId);
                mapped.add(source.substring(node.source.start,node.source.start+node.source.length));
                assertEquals(List.of(EdgeKind.TRUE,EdgeKind.FALSE),List.of(node.edges.get(0).kind,node.edges.get(1).kind));
            }
            Collections.sort(mapped);
            assertEquals(mode==Coverage.BRANCH?List.of("if((x>0?1:0)==1)return 7;","x>0?1:0"):
                List.of("(x>0?1:0)==1","x>0?1:0"),mapped);
            assertEquals(graph.canonical(),ControlFlowGraph.build(method,mode).canonical());
        }
    }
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
    @Test public void boundedCandidateDoesNotDiscardQueuedValue() throws Exception {
        Method method=lower("if(x<0){int i=0;while(i<4)i++;return -1;}if(x>0)return 1;return 0;");
        assertQueuedOutcomeAfterBound(method,false);
    }
    @Test public void boundedCandidateDoesNotDiscardQueuedException() throws Exception {
        Method method=lower("if(x<0){int i=0;while(i<4)i++;return -1;}return 10/(x==0?1:0);");
        assertQueuedOutcomeAfterBound(method,true);
    }
    @Test public void boundedSeedDoesNotGenerateUnverifiedAlternatives() throws Exception {
        Method method=lower("int i=0;while(i<4)i++;return x;");
        SolverContract neverSolve=new SolverContract() {
            public Result solve(List<Term> constraints,long timeout) {throw new AssertionError("Constraints generated from a partial path");}
            public void close() { }
        };
        ConcolicExplorer.Exploration result=new ConcolicExplorer().explore(method,neverSolve,100,
            System.nanoTime()+10_000_000_000L,input->{throw new AssertionError("Partial seed replayed");});
        assertTrue(result.partial);assertTrue(result.tests.isEmpty());assertTrue(result.queries.isEmpty());
        assertEquals(1,result.boundedPaths.size());assertEquals(-1,result.boundedPaths.get(0).producerQuery);
    }
    @Test public void boundedCandidateConsumesTheExistingPathBudget() throws Exception {
        Method method=lower("if(x<0){int i=0;while(i<4)i++;return -1;}if(x>0)return 1;return 0;");
        try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
            Path output=temp.newFolder().toPath();int[] replayed={0};
            ConcolicExplorer.Exploration result=new ConcolicExplorer().explore(method,solver,2,
                System.nanoTime()+60_000_000_000L,input->new JavaReplay().verify(method,input,
                    root.resolve("snapshot/src"),output.resolve("input-"+replayed[0]++)));
            assertTrue(result.partial);assertEquals(1,result.boundedPaths.size());
            assertEquals("Seed plus bounded candidate exhaust two-path budget",1,result.tests.size());
            assertEquals(1,replayed[0]);
        }
    }
    @Test public void boundedObservationSurvivesALaterSolverError() throws Exception {
        Method method=lower("if(x<0){int i=0;while(i<4)i++;return -1;}if(x>0)return 1;return 0;");
        ControlFlowGraph graph=ControlFlowGraph.build(method,Coverage.BRANCH);
        boolean[] positiveReplayed={false};List<ConcolicExplorer.TestInput> observed=new ArrayList<>();
        try(Z3Solver nativeSolver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
            SolverContract failing=new SolverContract() {
                public Result solve(List<Term> constraints,long timeout) {
                    return positiveReplayed[0]?new Result(Status.ERROR,Map.of(),"INJECTED_AFTER_BOUND"):nativeSolver.solve(constraints,timeout);
                }
                public void close() { }
            };
            try {
                new ConcolicExplorer().explore(method,graph,failing,100,System.nanoTime()+30_000_000_000L,input->{
                    assertFalse(input.outcome.partial);positiveReplayed[0]|=input.inputs.get(method.parameters.get(0).id).bits>0;
                },observed::add);
                fail("Solver error was not reached");
            } catch(IllegalStateException expected) {assertTrue(expected.getMessage().contains("INJECTED_AFTER_BOUND"));}
        }
        assertEquals("Bounded callback must occur before a later solver error",1,observed.size());
        assertTrue(observed.get(0).outcome.partial);assertNull(observed.get(0).outcome.value);
        assertTrue(observed.get(0).producerQuery>=0);
    }
    @Test public void boundedSinkFailureCannotContinueOrReplayPartialSeed() throws Exception {
        Method method=lower("int i=0;while(i<4)i++;return x;");
        SolverContract neverSolve=new SolverContract() {
            public Result solve(List<Term> constraints,long timeout) {throw new AssertionError("Partial path queried");}
            public void close() { }
        };
        java.io.IOException injected=new java.io.IOException("INJECTED_EVIDENCE_SINK_FAILURE");int[] observed={0};
        try {
            new ConcolicExplorer().explore(method,ControlFlowGraph.build(method,Coverage.BRANCH),neverSolve,100,
                System.nanoTime()+10_000_000_000L,input->{throw new AssertionError("Partial path replayed");},input->{observed[0]++;throw injected;});
            fail("Sink failure was swallowed");
        } catch(java.io.IOException actual) {assertSame(injected,actual);}
        assertEquals(1,observed[0]);
    }
    private void assertQueuedOutcomeAfterBound(Method method,boolean exceptional) throws Exception {
        for(Coverage mode:Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(method,mode);
            // Control: the negative input really exceeds the unchanged loop bound.
            assertTrue(run(method,mode,-1).partial);
            Path output=temp.newFolder().toPath();int[] index={0};
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(methodId),
                root.resolve("snapshot"),root.resolve("snapshot/src"),output.resolve("instrumented"),mode);
            try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
                ConcolicExplorer.Exploration result=new ConcolicExplorer().explore(method,graph,solver,100,
                    System.nanoTime()+60_000_000_000L,input->{
                        assertFalse("Partial paths must not be replayed/credited",input.outcome.partial);
                        Path path=output.resolve("input-"+index[0]++);
                        new JavaReplay().verify(method,input,root.resolve("snapshot/src"),path);
                        new JavaBranchReplay().verify(method,input,plan,path.resolve("trace"),System.nanoTime()+30_000_000_000L);
                    });
                assertTrue("Skipping a bounded path must retain PARTIAL",result.partial);
                assertFalse(result.boundedPaths.isEmpty());
                for(ConcolicExplorer.TestInput bounded:result.boundedPaths) {
                    assertTrue(bounded.outcome.partial);assertNull(bounded.outcome.value);
                    assertTrue(bounded.inputs.get(method.parameters.get(0).id).bits<0);
                    assertTrue(bounded.producerQuery>=0);
                    assertTrue(result.queries.get(bounded.producerQuery).contains(" => SAT "));
                    Node frontier=graph.nodes.get(bounded.outcome.boundNode);
                    assertEquals(Kind.LOOP,frontier.kind);
                    // The fourth true decision is observed, but its body edge is not executed.
                    assertEquals(3,bounded.outcome.cfgEdges.stream().filter(e->e.equals(frontier.edges.get(0).id)).count());
                }
                assertTrue("A viable queued candidate was discarded",result.tests.stream().anyMatch(t->
                    t.inputs.get(method.parameters.get(0).id).bits>0 && (exceptional?
                        t.outcome.exception.equals("java.lang.ArithmeticException"):
                        t.outcome.exception.isEmpty() && t.outcome.value.bits==1)));
                assertEquals(result.tests.size(),index[0]);
            }
        }
    }
    @Test public void branchAndMcdcHaveDifferentDecisionGraphs() throws Exception {
        Method m=lower("if(x>0 && x<10)return 1;return 0;");
        ControlFlowGraph branch=ControlFlowGraph.build(m,Coverage.BRANCH),mcdc=ControlFlowGraph.build(m,Coverage.MCDC);
        // BRANCH retains one overall if decision; its expression now has an
        // explicit short-circuit subgraph rather than an opaque value tree.
        assertEquals(1,branch.decisionGroups.values().stream().filter(g->g.id.endsWith("/decision")).findFirst().get().conditions.size());
        assertEquals(3,branch.nodes.values().stream().filter(n->n.kind==Kind.DECISION).count());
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
    @Test public void mcdcTargetExceptionDoesNotInventCompletedDecision() throws Exception {
        Method method=lower("if(x>0 && 10/(x-1)>0)return 7;return 9;");
        ControlFlowGraph graph=ControlFlowGraph.build(method,Coverage.MCDC);
        Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,1));
        PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,graph,values);
        assertEquals("java.lang.ArithmeticException",outcome.exception);
        ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,outcome);
        new JavaReplay().verify(method,input,root.resolve("snapshot/src"),root.resolve("exception-oracle"));
        McDcReport report=McDcReport.analyze(graph,List.of(input));
        assertTrue(report.witnesses.isEmpty());assertEquals(2,report.missing.size());
    }
    @Test public void mcdcLoopObservationsDoNotMergeEvaluations() throws Exception {
        Method method=lower("int i=0;while(i<2){if(i++==0 && x>0){}}return i;");
        ControlFlowGraph graph=ControlFlowGraph.build(method,Coverage.MCDC);
        List<ConcolicExplorer.TestInput> tests=new ArrayList<>();
        for(int x:new int[]{-1,1}) {
            Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
            PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,graph,values);
            ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,outcome);
            new JavaReplay().verify(method,input,root.resolve("snapshot/src"),root.resolve("oracle-"+x));
            tests.add(input);
        }
        McDcReport report=McDcReport.analyze(graph,tests);
        int sourceStart=Files.readString(src.resolve("Sample.java")).indexOf("x>0");
        assertTrue(report.witnesses.values().stream().anyMatch(w->
            graph.nodes.get(w.conditionId).source.start==sourceStart));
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
