package jcat.domain;

import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;

/** Seed first, then negate observed path prefixes. No native dependency. */
public final class ConcolicExplorer {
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
    private static final class Candidate {
        final Map<String,ModelValue> inputs;final int query;
        Candidate(Map<String,ModelValue> inputs,int query){this.inputs=Map.copyOf(inputs);this.query=query;}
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
        if(maxPaths<1)throw new IllegalArgumentException("INVALID_PATH_LIMIT");
        Objects.requireNonNull(bounded,"bounded evidence sink");
        ArrayDeque<Candidate> queue=new ArrayDeque<>();
        Map<String,ModelValue> seed=new TreeMap<>();
        ReferenceInputs referenceInputs=new ReferenceInputs(method);
        seed.putAll(referenceInputs.seed());
        queue.add(new Candidate(seed,-1));
        List<Term> inputDomain=new ArrayList<>();
        inputDomain.addAll(referenceInputs.constraints());
        Set<String> seenInputs=new HashSet<>(),seenQueries=new HashSet<>();
        List<TestInput> tests=new ArrayList<>(),boundedPaths=new ArrayList<>(); List<String> queries=new ArrayList<>(); boolean partial=false;
        while(!queue.isEmpty()) {
            if(tests.size()+boundedPaths.size()>=maxPaths || System.nanoTime()>=deadlineNanos || Thread.currentThread().isInterrupted()){partial=true;break;}
            Candidate candidate=queue.remove();Map<String,ModelValue> inputs=candidate.inputs;
            String key=key(method,inputs); if(!seenInputs.add(key))continue;
            Outcome outcome=PrimitiveExecution.run(method,graph,inputs);
            // A loop bound invalidates only this path. Other queued candidates
            // can still complete within the existing exploration budget.
            if(outcome.partial) {
                TestInput attempt=new TestInput(inputs,outcome,candidate.query);
                boundedPaths.add(attempt);partial=true;
                // Producer-time notification survives a later replay/solver
                // failure that prevents this method from returning its lists.
                bounded.record(attempt);
                continue;
            }
            TestInput test=new TestInput(inputs,outcome,candidate.query);
            replay.verify(test); // Concrete original Java must agree before using this path to generate more inputs.
            tests.add(test);
            List<Term> prefix=new ArrayList<>();
            for(Decision decision:outcome.decisions) {
                if(System.nanoTime()>=deadlineNanos || Thread.currentThread().isInterrupted()){partial=true;break;}
                List<Term> alternative=new ArrayList<>(inputDomain); alternative.addAll(prefix); alternative.add(Terms.not(decision.constraint()));
                String query=alternative.toString();
                if(seenQueries.add(query)) {
                    long millis=Math.max(1,Math.min(5000,(deadlineNanos-System.nanoTime())/1_000_000));
                    Result result=solver.solve(alternative,millis);
                    queries.add(query+" => "+result.status+" "+result.diagnostic);
                    if(result.status==Status.SAT) {
                        Map<String,ModelValue> next=new TreeMap<>();
                        next.putAll(referenceInputs.decode(result.values));
                        // A candidate must satisfy the requested prefix in our concrete trace before it is accepted.
                        Outcome check=PrimitiveExecution.run(method,graph,next);
                        boolean matched=check.decisions.size()>prefix.size();
                        for(int i=0;matched && i<prefix.size();i++) matched=check.decisions.get(i).taken==outcome.decisions.get(i).taken && check.decisions.get(i).nodeId.equals(outcome.decisions.get(i).nodeId);
                        if(matched) matched=check.decisions.get(prefix.size()).taken!=decision.taken && check.decisions.get(prefix.size()).nodeId.equals(decision.nodeId);
                        if(!matched) {
                            List<String> expected=new ArrayList<>(),actual=new ArrayList<>();
                            for(int i=0;i<prefix.size();i++)expected.add(outcome.decisions.get(i).nodeId+"="+outcome.decisions.get(i).taken);
                            expected.add(decision.nodeId+"="+!decision.taken);
                            for(Decision observed:check.decisions)actual.add(observed.nodeId+"="+observed.taken);
                            throw new PrefixMismatch(method,queries.size()-1,expected,actual,next);
                        }
                        if(!seenInputs.contains(key(method,next)))queue.add(new Candidate(next,queries.size()-1));
                    } else if(result.status==Status.UNKNOWN)partial=true;
                    else if(result.status==Status.ERROR)throw new IllegalStateException("SOLVER_ERROR: "+result.diagnostic);
                }
                prefix.add(decision.constraint());
            }
        }
        return new Exploration(tests,queries,boundedPaths,partial);
    }
    private static String key(Method method,Map<String,ModelValue> values) {
        StringBuilder text=new StringBuilder();for(String id:new TreeSet<>(values.keySet())) {
            ModelValue value=values.get(id);
            text.append(id).append('=').append(value.sort).append(':');
            if(value.sort==Sort.STRING_SEQ) {
                text.append(value.text.length()).append(':');
                for(int i=0;i<value.text.length();i++)text.append((int)value.text.charAt(i)).append(',');
            } else text.append(value.bits);
            text.append(';');
        }
        return text.toString();
    }
}
