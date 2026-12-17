package jcat.domain.exploration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import jcat.domain.exploration.algorithms.PrefixNegationExplorer;

/** Immutable caller-owned registry. Registration never replaces an existing ID. */
public final class ExplorationAlgorithms {
    public static final String PREFIX_NEGATION="prefix-negation";
    private final Map<String,ExplorationAlgorithm> algorithms;

    private ExplorationAlgorithms(Map<String,ExplorationAlgorithm> algorithms) {
        this.algorithms=Collections.unmodifiableMap(new LinkedHashMap<>(algorithms));
    }
    public static ExplorationAlgorithms defaults() {
        return new ExplorationAlgorithms(Map.of(PREFIX_NEGATION,new PrefixNegationExplorer()));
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
