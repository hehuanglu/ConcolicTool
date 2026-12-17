package jcat.domain;

import java.util.*;
import java.nio.file.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Characterizes ordering and failure contracts without native solving or Java compilation. */
public class ExplorationPreservationTest {
    private static Semantics.SourceRef ref(String id) {
        return new Semantics.SourceRef("snapshot","Sample.java",id,0,1,id,"source");
    }
    private static Expr literal(long n) {return new Expr("literal",Sort.INT32,"",n,List.of(),ref("n"+n));}
    private static Stmt returned(long n) {return new Stmt("return",literal(n),List.of(),ref("return"+n));}
    static Method method(boolean bounded) {
        Expr x=new Expr("variable",Sort.INT32,"x",0,List.of(),ref("x"));
        Expr less=new Expr("<",Sort.BOOL,"",0,List.of(x,literal(0)),ref("less"));
        Expr more=new Expr(">",Sort.BOOL,"",0,List.of(x,literal(0)),ref("more"));
        Stmt negative=returned(-1);
        if(bounded)negative=new Stmt("while",new Expr("literal",Sort.BOOL,"",1,List.of(),ref("true")),
                List.of(new Stmt("block",null,List.of(),ref("empty"))),ref("loop"));
        Stmt body=new Stmt("block",null,List.of(new Stmt("if",less,List.of(negative,new Stmt("block",null,List.of(),ref("elseLess"))),ref("ifLess")),
                new Stmt("if",more,List.of(returned(1),new Stmt("block",null,List.of(),ref("elseMore"))),ref("ifMore")),returned(0)),ref("body"));
        return new Method("Sample#f(I)I","Sample","f",Sort.INT32,List.of(new Parameter("x","x",Sort.INT32)),body);
    }
    static class Scripted implements SolverContract {
        final List<String> events;int calls;final Status rest;
        Scripted(List<String> events,Status rest){this.events=events;this.rest=rest;}
        public Result solve(List<Term> constraints,long timeout) {
            assertTrue(timeout>=1&&timeout<=5000);
            events.add("query:"+constraints);
            calls++;
            for(long x:new long[]{-1,0,1})if(constraints.stream().allMatch(t->evaluate(t,x)!=0))
                return new Result(Status.SAT,Map.of("x",new ModelValue(Sort.INT32,x)),"finite fixture");
            return new Result(rest,Map.of(),"finite fixture");
        }
        private static long evaluate(Term t,long x) {
            if(t.operator.startsWith("const:"))return Long.parseLong(t.operator.substring(6));
            if(t.operator.equals("var:x"))return x;
            long a=evaluate(t.operands.get(0),x);
            if(t.operator.equals("!"))return a==0?1:0;
            long b=evaluate(t.operands.get(1),x);
            switch(t.operator) {
                case "<":return a<b?1:0;case ">":return a>b?1:0;
                case ">=":return a>=b?1:0;case "<=":return a<=b?1:0;
                default:throw new AssertionError("Outside finite fixture: "+t);
            }
        }
        public void close(){throw new AssertionError("Explorer cannot close caller solver");}
    }
    private static String input(TestInput t) {
        return "x="+t.inputs.get("x").bits+";producer="+t.producerQuery+";value="+(t.outcome.value==null?"none":t.outcome.value.bits)+
            ";exception="+t.outcome.exception+";partial="+t.outcome.partial+";decisions="+
            t.outcome.decisions.stream().map(d->d.nodeId+"="+d.taken).collect(java.util.stream.Collectors.joining(","))+
            ";edges="+t.outcome.cfgEdges+";bound="+t.outcome.boundReason;
    }
    @Test public void fifoDedupQueriesAndBoundedProvenanceMatchBeforeRefactor() throws Exception {
        StringBuilder transcript=new StringBuilder();
        for(boolean bounded:new boolean[]{false,true})for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            List<String> events=new ArrayList<>();Scripted solver=new Scripted(events,Status.UNSAT);
            Exploration result=new ConcolicExplorer().explore(method(bounded),ControlFlowGraph.build(method(bounded),mode),solver,100,
                Long.MAX_VALUE,t->events.add("replay:"+input(t)),t->events.add("bounded:"+input(t)));
            assertEquals(bounded?2:3,result.tests.size());assertEquals(bounded?1:0,result.boundedPaths.size());
            assertEquals(bounded,result.partial);assertEquals(0,result.tests.get(0).inputs.get("x").bits);
            assertEquals(-1,result.tests.get(0).producerQuery);
            assertEquals(1,result.tests.get(result.tests.size()-1).inputs.get("x").bits);
            assertEquals(result.queries.size(),new HashSet<>(events.stream().filter(e->e.startsWith("query:")).collect(java.util.stream.Collectors.toList())).size());
            transcript.append(bounded).append('/').append(mode).append('\n').append(String.join("\n",events)).append('\n');
            transcript.append(result.queries).append('\n');
            for(TestInput t:result.tests)transcript.append("test:").append(input(t)).append('\n');
            for(TestInput t:result.boundedPaths)transcript.append("bound:").append(input(t)).append('\n');
        }
        String target=System.getProperty("jcat.exploration.transcript");
        if(target!=null)Files.writeString(Paths.get(target),transcript.toString(),StandardOpenOption.CREATE_NEW);
    }
    @Test public void pathBudgetCountsBoundedAttemptAndCallbacksOccurBeforeNextReplay() throws Exception {
        List<String> events=new ArrayList<>();
        Exploration r=new ConcolicExplorer().explore(method(true),ControlFlowGraph.build(method(true),ControlFlowGraph.Coverage.BRANCH),
            new Scripted(events,Status.UNSAT),2,Long.MAX_VALUE,t->events.add("replay"),t->events.add("bounded"));
        assertTrue(r.partial);assertEquals(1,r.tests.size());assertEquals(1,r.boundedPaths.size());
        assertEquals("bounded",events.get(events.size()-1));
    }
    @Test public void replayFailurePropagatesBeforeFirstQuery() throws Exception {
        Exception fault=new Exception("replay");List<String> events=new ArrayList<>();
        try {new ConcolicExplorer().explore(method(false),new Scripted(events,Status.UNSAT),100,Long.MAX_VALUE,t->{throw fault;});fail();}
        catch(Exception actual){assertSame(fault,actual);}assertTrue(events.isEmpty());
    }
    @Test public void boundedFailurePropagatesBeforeLaterCandidate() throws Exception {
        Exception fault=new Exception("bounded");List<String> events=new ArrayList<>();
        try {new ConcolicExplorer().explore(method(true),ControlFlowGraph.build(method(true),ControlFlowGraph.Coverage.BRANCH),
            new Scripted(events,Status.UNSAT),100,Long.MAX_VALUE,t->events.add("replay"),t->{throw fault;});fail();}
        catch(Exception actual){assertSame(fault,actual);}assertEquals(1,Collections.frequency(events,"replay"));
    }
    @Test public void expiredAndInterruptedRunsRemainPartialWithoutCallbacks() throws Exception {
        for(boolean interrupt:new boolean[]{false,true}) {
            if(interrupt)Thread.currentThread().interrupt();
            try {
                Exploration r=new ConcolicExplorer().explore(method(false),new Scripted(new ArrayList<>(),Status.UNSAT),100,
                    interrupt?Long.MAX_VALUE:0,t->{throw new AssertionError("replayed");});
                assertTrue(r.partial);assertTrue(r.tests.isEmpty());assertTrue(r.queries.isEmpty());
                assertEquals(interrupt,Thread.currentThread().isInterrupted());
            }finally{Thread.interrupted();}
        }
    }
    @Test public void invalidLimitPrecedesNullBoundedSink() throws Exception {
        try {new ConcolicExplorer().explore(null,null,null,0,0,null,null);fail();}
        catch(IllegalArgumentException e){assertEquals("INVALID_PATH_LIMIT",e.getMessage());}
        try {new ConcolicExplorer().explore(null,null,null,1,0,null,null);fail();}
        catch(NullPointerException e){assertEquals("bounded evidence sink",e.getMessage());}
    }
    @Test public void wrongSatPrefixRetainsExactExceptionAndGraph() throws Exception {
        SolverContract solver=new SolverContract(){
            public Result solve(List<Term> terms,long timeout){return new Result(Status.SAT,Map.of("x",new ModelValue(Sort.INT32,0)),"wrong");}
            public void close(){}
        };
        try {new ConcolicExplorer().explore(method(false),solver,100,Long.MAX_VALUE,t->{});fail();}
        catch(PrefixMismatch e){assertEquals("SOLVER_REPLAY_PREFIX_MISMATCH",e.getMessage());assertEquals(0,e.queryId);
            assertFalse(e.expected.equals(e.actual));assertEquals(0,e.inputs.get("x").bits);assertNotNull(e.inputGraph);}
    }
    @Test public void unknownIsPartialAndErrorPropagatesAfterSeedReplay() throws Exception {
        for(Status status:List.of(Status.UNKNOWN,Status.ERROR)) {
            List<String> events=new ArrayList<>();SolverContract solver=new SolverContract(){
                public Result solve(List<Term> terms,long timeout){return new Result(status,Map.of(),"injected");}
                public void close(){}
            };
            try {Exploration r=new ConcolicExplorer().explore(method(false),solver,100,Long.MAX_VALUE,t->events.add("replay"));
                assertEquals(Status.UNKNOWN,status);assertTrue(r.partial);assertEquals(1,r.tests.size());}
            catch(IllegalStateException e){assertEquals(Status.ERROR,status);assertEquals("SOLVER_ERROR: injected",e.getMessage());}
            assertEquals(List.of("replay"),events);
        }
    }
}
