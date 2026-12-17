package jcat.domain.exploration.directed;
import java.util.*;
/** Versioned scheduling policy; does not change execution or solver budgets. */
public final class DirectedPolicy {
    public static final String REVISION="legacy-directed-v1";
    public static final int RETRIES=5, MAX_PLANNER_STEPS=10000;
    public static Map<String,Object> metadata() {
        Map<String,Object> p=new TreeMap<>();
        p.put("schemaVersion",1);p.put("revision",REVISION);p.put("seed",0);
        p.put("randomPercent",20);p.put("weight","1/(1+penalty)");
        p.put("successorOrder","EDGE_ID_ASCENDING_BEFORE_SEEDED_PERMUTATION");
        p.put("retryQueriesPerGoalRound",RETRIES);p.put("maxPlannerSteps",MAX_PLANNER_STEPS);
        p.put("seedInput","ReferenceInputs.seed");p.put("boundedExpansion",false);
        p.put("constraints","INPUT_DOMAIN_AND_VERIFIED_OBSERVED_PREFIX_NEGATION");
        return Collections.unmodifiableMap(p);
    }
    private DirectedPolicy(){}
}
