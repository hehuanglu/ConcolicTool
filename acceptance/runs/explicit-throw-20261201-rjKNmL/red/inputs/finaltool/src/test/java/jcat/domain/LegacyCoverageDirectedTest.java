package jcat.domain;
import java.util.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.domain.exploration.*;
import jcat.domain.exploration.directed.*;
import jcat.domain.exploration.algorithms.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class LegacyCoverageDirectedTest {
    private ConcolicExplorer explorer(List<Map<String,Object>> events) {
        if(Boolean.getBoolean("jcat.directed.wrongStrategy"))return new ConcolicExplorer();
        return new ConcolicExplorer(ExplorationAlgorithms.defaults(events::add),ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED);
    }
    private static Method method(){return ExplorationPreservationTest.method(false);}
    @Test public void goalRouteChangesNextQueryAndEarlyStopsUnlikeFifo()throws Exception {
        List<Map<String,Object>> events=new ArrayList<>();List<String> fifoEvents=new ArrayList<>();
        Method m=method();ControlFlowGraph g=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
        Exploration directed=explorer(events).explore(m,g,new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),100,Long.MAX_VALUE,t->{});
        Exploration fifo=new ConcolicExplorer().explore(m,g,new ExplorationPreservationTest.Scripted(fifoEvents,Status.UNSAT),100,Long.MAX_VALUE,t->{});
        assertEquals(3,directed.tests.size());assertFalse(directed.partial);
        assertTrue("goal-directed query transcript must differ",!directed.queries.equals(fifo.queries));
        assertEquals("GOALS_WITNESSED",events.get(events.size()-1).get("stopReason"));
        List<Map<String,Object>> requests=new ArrayList<>();for(Map<String,Object> e:events)if(e.get("event").equals("QUERY_REQUEST"))requests.add(e);
        assertFalse(requests.isEmpty());for(int i=0;i<requests.size();i++){assertEquals(i,requests.get(i).get("query"));assertFalse(((List<?>)requests.get(i).get("route")).isEmpty());}
        // A direct control of target/route guidance over the SAME verified seed.
        VerifiedPrefixFrontier f=new VerifiedPrefixFrontier(g,new ReferenceInputs(m).constraints());f.add(directed.tests.get(0),0);
        GoalSelector goals=new GoalSelector(g);goals.update(g,List.of(directed.tests.get(0)));
        List<GoalSelector.Goal> missing=goals.missing();assertEquals(2,missing.size());
        List<String> chosen=new ArrayList<>();for(GoalSelector.Goal goal:missing) {
            TargetRoutePlanner.Route route=new TargetRoutePlanner(m,g,new Random(0),new HashMap<>()).plan(goal,Long.MAX_VALUE);
            chosen.add(f.choose(goal,route,Set.of(),Map.of()).key);
        }assertNotEquals("changing the target must change query",chosen.get(0),chosen.get(1));
    }
    @Test public void unsatPrefixDoesNotDropTargetAndOtherVerifiedFrontierCanProgress()throws Exception {
        List<Map<String,Object>> events=new ArrayList<>();ExplorationPreservationTest.Scripted finite=new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT);
        Method base=method();Stmt first=base.body.children.get(0);
        Stmt reconvergent=new Stmt("if",first.expression,List.of(new Stmt("block",null,List.of(),first.source),first.children.get(1)),first.source);
        Method m=new Method(base.id,base.owner,base.name,base.returns,base.parameters,
            new Stmt("block",null,List.of(reconvergent,base.body.children.get(1),base.body.children.get(2)),base.body.source));
        Exploration result=explorer(events).explore(m,finite,100,Long.MAX_VALUE,t->{});
        assertEquals(events.toString(),3,result.tests.size());assertEquals("GOALS_WITNESSED",events.get(events.size()-1).get("stopReason"));
        assertTrue(events.toString().contains("UNSAT"));assertTrue(events.toString().contains("SAT"));
        Map<String,Object> penalty=events.stream().filter(e->e.get("event").equals("PENALTY")).findFirst().get();
        String target=penalty.get("target").toString();Map<?,?> costs=(Map<?,?>)penalty.get("penalties");
        assertEquals(3,costs.get(target)); // route1 + target2, heuristic cost only
        Map<String,Object> rejected=events.stream().filter(e->e.get("event").equals("QUERY_REQUEST")&&e.get("query").equals(penalty.get("query"))).findFirst().get();
        assertTrue("same target must progress from another verified prefix after UNSAT",events.stream().anyMatch(e->
            e.get("event").equals("QUERY_REQUEST")&&e.get("target").equals(target)&&!e.get("sourceInput").equals(rejected.get("sourceInput"))&&
            events.stream().anyMatch(v->v.get("event").equals("VERIFIED")&&e.get("query").equals(v.get("producerQuery"))&&Boolean.TRUE.equals(v.get("targetHit")))));
    }
    @Test public void independentInvocationsHaveSeededTranscriptAndNoLeakedPenalty()throws Exception {
        List<Map<String,Object>> a=new ArrayList<>(),b=new ArrayList<>();
        for(List<Map<String,Object>> e:List.of(a,b))explorer(e).explore(method(),new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),100,Long.MAX_VALUE,t->{});
        assertEquals(a,b);
    }
    @Test public void unknownUnsatErrorAndWrongSatRemainDistinct()throws Exception {
        for(Status status:Status.values()) {
            List<Map<String,Object>> e=new ArrayList<>();SolverContract s=new SolverContract(){public Result solve(List<Term> q,long ms){assertTrue(ms<=5000&&ms>=1);return new Result(status,status==Status.SAT?Map.of("x",new ModelValue(Sort.INT32,0)):Map.of(),"injected");}public void close(){fail("caller solver");}};
            try {
                Exploration r=explorer(e).explore(method(),s,100,Long.MAX_VALUE,t->{});
                assertTrue(status==Status.UNSAT||status==Status.UNKNOWN);assertEquals(status==Status.UNKNOWN,r.partial);
                assertEquals(1,r.tests.size());assertFalse(r.queries.isEmpty());assertEquals("FRONTIER_EXHAUSTED",e.get(e.size()-1).get("stopReason"));
                assertTrue(e.toString().contains("NOT_WITNESSED"));assertFalse(e.toString().contains("INFEASIBLE"));
            }catch(PrefixMismatch x){assertEquals(Status.SAT,status);assertEquals(0,x.queryId);assertNotEquals(x.expected,x.actual);}
            catch(IllegalStateException x){assertEquals(Status.ERROR,status);assertEquals("SOLVER_ERROR: injected",x.getMessage());}
        }
    }
    @Test public void boundedPathsEmitBeforeNextOperationAndNeverExpand()throws Exception {
        Method m=ExplorationPreservationTest.method(true);List<Map<String,Object>> e=new ArrayList<>();List<TestInput> replayed=new ArrayList<>(),bounds=new ArrayList<>();
        Exploration r=explorer(e).explore(m,ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH),new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),100,Long.MAX_VALUE,replayed::add,bounds::add);
        assertTrue(r.partial);assertEquals(1,bounds.size());assertEquals(2,replayed.size());assertEquals(2,r.tests.size());assertEquals(1,r.boundedPaths.size());
        for(Map<String,Object> event:e)if(event.get("event").equals("QUERY_REQUEST"))assertTrue((Integer)event.get("sourceInput")<r.tests.size());
        assertTrue(e.toString().contains("BOUNDED"));
    }
    @Test public void budgetsCancellationAndCallbackFailureAreNotRetries()throws Exception {
        for(long deadline:new long[]{0,Long.MAX_VALUE}) {
            if(deadline!=0)Thread.currentThread().interrupt();
            try {List<Map<String,Object>> e=new ArrayList<>();Exploration r=explorer(e).explore(method(),new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),100,deadline,t->{fail();});assertTrue(r.partial);assertTrue(r.tests.isEmpty());}
            finally{Thread.interrupted();}
        }
        List<Map<String,Object>> e=new ArrayList<>();Exploration r=explorer(e).explore(method(),new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),1,Long.MAX_VALUE,t->{});assertEquals(1,r.tests.size());assertTrue(r.partial);assertTrue(r.queries.isEmpty());
        Exception fault=new Exception("replay");try{explorer(new ArrayList<>()).explore(method(),new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),100,Long.MAX_VALUE,t->{throw fault;});fail();}catch(Exception x){assertSame(fault,x);}
        try{new ConcolicExplorer(ExplorationAlgorithms.defaults(event->{throw fault;}),ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED).explore(method(),null,100,Long.MAX_VALUE,t->{});fail();}catch(Exception x){assertSame(fault,x);}
    }
    @Test public void completedAdmissionStillRecordsElapsedBudgetOrCancellationBeforeGoalStop()throws Exception {
        Method original=method();Method constant=new Method(original.id,original.owner,original.name,Sort.INT32,original.parameters,
            new Stmt("return",new Expr("literal",Sort.INT32,"",0,List.of(),original.body.source),List.of(),original.body.source));
        for(boolean cancel:new boolean[]{true,false}) {
            List<Map<String,Object>> events=new ArrayList<>();long deadline=cancel?Long.MAX_VALUE:System.nanoTime()+100000000L;
            try {
                Exploration r=explorer(events).explore(constant,null,100,deadline,t->{if(cancel)Thread.currentThread().interrupt();else while(System.nanoTime()<deadline)Thread.yield();});
                assertTrue(r.partial);assertEquals(1,r.tests.size());assertEquals(cancel?"CANCELLED":"TIME_LIMIT",events.get(events.size()-1).get("stopReason"));
            } finally{Thread.interrupted();}
        }
    }
    @Test public void boundedCallbackAndTypedModelFailurePropagateWithoutCredit()throws Exception {
        Exception fault=new Exception("bounded sink");Method bounded=ExplorationPreservationTest.method(true);
        try {explorer(new ArrayList<>()).explore(bounded,ControlFlowGraph.build(bounded,ControlFlowGraph.Coverage.BRANCH),
            new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT),100,Long.MAX_VALUE,t->{},t->{throw fault;});fail();}
        catch(Exception actual){assertSame(fault,actual);}
        SolverContract wrong=new SolverContract(){public Result solve(List<Term> terms,long timeout){return new Result(Status.SAT,Map.of("x",new ModelValue(Sort.BOOL,1)),"wrong type");}public void close(){}};
        try {explorer(new ArrayList<>()).explore(method(),wrong,100,Long.MAX_VALUE,t->{});fail();}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().contains("MODEL"));}
    }
    @Test public void plannerCapDeadlinePenaltyAndGoalLedgerNeverGrantCredit() {
        Method m=method();ControlFlowGraph g=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.MCDC);GoalSelector goals=new GoalSelector(g);
        GoalSelector.Goal goal=goals.missing().get(0);
        assertEquals("PLANNER_BUDGET",new TargetRoutePlanner(m,g,new Random(0),Map.of(),1).plan(goal,Long.MAX_VALUE).disposition);
        assertEquals("TIME_LIMIT",new TargetRoutePlanner(m,g,new Random(0),Map.of()).plan(goal,0).disposition);
        for(int i=0;i<5;i++)goals.attempt(goal,"UNSAT",false);
        assertEquals(1,goal.round);assertEquals("DEFERRED_UNSAT",goal.last);assertEquals(5,goal.attempts);assertFalse(goals.witnessed(goal));
        assertNotEquals(goal.id,goals.ordered().get(0).id);assertTrue(goals.ledger("FRONTIER_EXHAUSTED").toString().contains("NOT_WITNESSED"));
    }
}
