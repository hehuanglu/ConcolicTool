package jcat.domain.exploration;

import java.util.List;
import java.util.Map;
import jcat.domain.ControlFlowGraph;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.SolverContract;
import jcat.domain.SolverContract.ModelValue;

/**
 * Solver-neutral exploration strategy. The caller owns solver lifetime.
 * Implementations must preserve callback provenance, budgets and cancellation;
 * bounded attempts cannot receive replay or completed-path coverage credit.
 * Keep run state local, or provide an independently scoped instance per caller.
 */
@FunctionalInterface
public interface ExplorationAlgorithm {
    Exploration explore(Method method,ControlFlowGraph graph,SolverContract solver,int maxPaths,
            long deadlineNanos,ReplayCheck replay,BoundedCheck bounded,Results results) throws Exception;

    /** Facade-supplied construction bridge; does not widen existing DTO constructors. */
    interface Results {
        TestInput testInput(Map<String,ModelValue> inputs,Outcome outcome,int producerQuery);
        Exploration exploration(List<TestInput> tests,List<String> queries,List<TestInput> boundedPaths,boolean partial);
        PrefixMismatch prefixMismatch(Method method,int queryId,List<String> expected,List<String> actual,Map<String,ModelValue> inputs);
    }
}
