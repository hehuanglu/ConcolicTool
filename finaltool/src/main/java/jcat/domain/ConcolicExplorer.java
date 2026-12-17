package jcat.domain;

import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.domain.exploration.ExplorationAlgorithm;
import jcat.domain.exploration.ExplorationAlgorithms;

/** Compatible exploration facade. Defaults to seed-first prefix negation. */
public final class ConcolicExplorer {
    private final ExplorationAlgorithm algorithm;

    /** Existing callers keep the same default implementation. */
    public ConcolicExplorer() {this(ExplorationAlgorithms.defaults(),ExplorationAlgorithms.PREFIX_NEGATION);}

    /** Explicit selection is scoped to this facade; no global configuration. */
    public ConcolicExplorer(ExplorationAlgorithms algorithms,String algorithmId) {
        this.algorithm=Objects.requireNonNull(algorithms,"exploration algorithms").select(algorithmId);
    }

    // DTO/exception construction remains owned here, with original visibility.
    private static final ExplorationAlgorithm.Results RESULTS=new ExplorationAlgorithm.Results() {
        public TestInput testInput(Map<String,ModelValue> inputs,Outcome outcome,int producerQuery) {
            return new TestInput(inputs,outcome,producerQuery);
        }
        public Exploration exploration(List<TestInput> tests,List<String> queries,List<TestInput> boundedPaths,boolean partial) {
            return new Exploration(tests,queries,boundedPaths,partial);
        }
        public PrefixMismatch prefixMismatch(Method method,int queryId,List<String> expected,List<String> actual,Map<String,ModelValue> inputs) {
            return new PrefixMismatch(method,queryId,expected,actual,inputs);
        }
    };

    /** Raw requested and concrete decisions for a SAT prefix contradiction. */
    public static final class PrefixMismatch extends IllegalStateException {
        public final int queryId;
        public final List<String> expected,actual;
        public final Map<String,ModelValue> inputs;
        public final ValueGraph inputGraph;
        PrefixMismatch(Method method,int queryId,List<String> expected,List<String> actual,Map<String,ModelValue> inputs) {
            super("SOLVER_REPLAY_PREFIX_MISMATCH");
            this.queryId=queryId;
            this.expected=List.copyOf(expected);this.actual=List.copyOf(actual);
            this.inputs=Map.copyOf(inputs);
            this.inputGraph=new ReferenceInputs(method).preGraph(inputs);
        }
    }
    public interface ReplayCheck {void verify(TestInput input) throws Exception;}
    public interface BoundedCheck {void record(TestInput input) throws Exception;}
    public static final class TestInput {
        public final Map<String,ModelValue> inputs; public final Outcome outcome;
        public final int producerQuery;
        TestInput(Map<String,ModelValue> inputs,Outcome outcome){this(inputs,outcome,-1);}
        TestInput(Map<String,ModelValue> inputs,Outcome outcome,int producerQuery){this.inputs=Map.copyOf(inputs);this.outcome=outcome;this.producerQuery=producerQuery;}
    }
    public static final class Exploration {
        public final List<TestInput> tests;
        public final List<String> queries;
        public final List<TestInput> boundedPaths;
        public final boolean partial;
        Exploration(List<TestInput> tests,List<String> queries,List<TestInput> boundedPaths,boolean partial){
            this.tests=List.copyOf(tests);this.queries=List.copyOf(queries);this.boundedPaths=List.copyOf(boundedPaths);this.partial=partial;
        }
    }
    public Exploration explore(Method method,SolverContract solver,int maxPaths,long deadlineNanos,ReplayCheck replay) throws Exception {
        return explore(method,ControlFlowGraph.build(method,ControlFlowGraph.Coverage.BRANCH),solver,maxPaths,deadlineNanos,replay);
    }
    public Exploration explore(Method method,ControlFlowGraph graph,SolverContract solver,int maxPaths,long deadlineNanos,ReplayCheck replay) throws Exception {
        return explore(method,graph,solver,maxPaths,deadlineNanos,replay,input -> { });
    }
    public Exploration explore(Method method,ControlFlowGraph graph,SolverContract solver,int maxPaths,long deadlineNanos,ReplayCheck replay,BoundedCheck bounded) throws Exception {
        return algorithm.explore(method,graph,solver,maxPaths,deadlineNanos,replay,bounded,RESULTS);
    }
}
