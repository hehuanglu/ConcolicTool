package jcat.domain.exploration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import jcat.domain.exploration.algorithms.PrefixNegationExplorer;
import jcat.domain.exploration.algorithms.LegacyCoverageDirectedExplorer;
import jcat.domain.exploration.directed.DirectedObserver;
import jcat.domain.exploration.directed.DirectedPolicy;

/** Immutable caller-owned registry. Registration never replaces an existing ID. */
public final class ExplorationAlgorithms {
    public static final String PREFIX_NEGATION="prefix-negation";
    public static final String LEGACY_COVERAGE_DIRECTED="legacy-coverage-directed";
    private final Map<String,ExplorationAlgorithm> algorithms;

    private ExplorationAlgorithms(Map<String,ExplorationAlgorithm> algorithms) {
        this.algorithms=Collections.unmodifiableMap(new LinkedHashMap<>(algorithms));
    }
    public static ExplorationAlgorithms defaults() {
        return defaults(DirectedObserver.NONE);
    }
    public static ExplorationAlgorithms defaults(DirectedObserver observer) {
        Map<String,ExplorationAlgorithm> builtins=new LinkedHashMap<>();
        builtins.put(PREFIX_NEGATION,new PrefixNegationExplorer());
        builtins.put(LEGACY_COVERAGE_DIRECTED,new LegacyCoverageDirectedExplorer(observer));
        return new ExplorationAlgorithms(builtins);
    }
    /** Product metadata for installed built-ins; custom Java registrations stay caller-owned. */
    public static Map<String,Object> describe(String id) {
        defaults().select(id);
        return Map.of("schemaVersion",1,"explorationAlgorithm",id,"algorithmRevision",
            id.equals(PREFIX_NEGATION)?"prefix-negation-v1":DirectedPolicy.REVISION,"policy",
            id.equals(PREFIX_NEGATION)?Map.of("schemaVersion",1,"revision","prefix-negation-v1","seed",0,"seedInput","ReferenceInputs.seed","boundedExpansion",false):DirectedPolicy.metadata());
    }
    public static Map<String,Object> discovery() {
        return Map.of("schemaVersion",1,"default",PREFIX_NEGATION,"algorithms",
            defaults().ids().stream().map(ExplorationAlgorithms::describe).collect(java.util.stream.Collectors.toList()));
    }
    /** Returns a new registry. Algorithm instances themselves are caller-owned. */
    public ExplorationAlgorithms register(String id,ExplorationAlgorithm algorithm) {
        requireId(id);Objects.requireNonNull(algorithm,"exploration algorithm");
        if(algorithms.containsKey(id))throw new IllegalArgumentException("DUPLICATE_EXPLORATION_ALGORITHM: "+id);
        Map<String,ExplorationAlgorithm> next=new LinkedHashMap<>(algorithms);next.put(id,algorithm);
        return new ExplorationAlgorithms(next);
    }
    public ExplorationAlgorithm select(String id) {
        requireId(id);ExplorationAlgorithm algorithm=algorithms.get(id);
        if(algorithm==null)throw new IllegalArgumentException("UNKNOWN_EXPLORATION_ALGORITHM: "+id);
        return algorithm;
    }
    public Set<String> ids() {return algorithms.keySet();}
    private static void requireId(String id) {
        Objects.requireNonNull(id,"exploration algorithm ID");
        if(id.isBlank())throw new IllegalArgumentException("EMPTY_EXPLORATION_ALGORITHM_ID");
    }
}
