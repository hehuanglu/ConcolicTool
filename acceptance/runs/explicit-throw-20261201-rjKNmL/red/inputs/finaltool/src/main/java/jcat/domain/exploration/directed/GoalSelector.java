package jcat.domain.exploration.directed;
import java.util.*;
import jcat.domain.*;
import jcat.domain.ControlFlowGraph.*;
import jcat.domain.ConcolicExplorer.TestInput;
/** Per-invocation catalog/fair retry ledger. Only verified traces/analyzer credit goals. */
public final class GoalSelector {
    public static final class Goal {
        public final String id,node,edge;public final int sourceStart;public final boolean pair;
        public int attempts,roundAttempts,round;public String last="NOT_WITNESSED";
        Goal(String id,String node,String edge,int sourceStart,boolean pair) {
            this.id=id;this.node=node;this.edge=edge;this.sourceStart=sourceStart;this.pair=pair;
        }
    }
    private final List<Goal> catalog=new ArrayList<>();
    private final Set<String> covered=new HashSet<>();private String failed="";
    public GoalSelector(ControlFlowGraph graph) {
        for(Node n:graph.nodes.values())for(Edge e:n.edges)if(e.coverageGoal())
            catalog.add(new Goal(e.id,n.id,e.id,n.source.start,false));
        if(graph.coverage==Coverage.MCDC)for(DecisionGroup g:graph.decisionGroups.values())for(String c:g.conditions)
            catalog.add(new Goal(g.id+"|"+c,c,"",graph.nodes.get(c).source.start,true));
        catalog.sort(Comparator.comparingInt((Goal g)->g.sourceStart).thenComparing(g->g.id));
    }
    public void update(ControlFlowGraph graph,List<TestInput> tests) {
        for(TestInput t:tests)covered.addAll(t.outcome.cfgEdges);
        if(graph.coverage==Coverage.MCDC)covered.addAll(McDcReport.analyze(graph,tests).witnesses.keySet());
    }
    public boolean witnessed(Goal goal){return covered.contains(goal.id);}
    public List<Goal> missing() {
        List<Goal> result=new ArrayList<>();for(Goal g:catalog)if(!covered.contains(g.id))result.add(g);return result;
    }
    public List<Goal> ordered() {
        List<Goal> result=missing();
        result.sort(Comparator.comparingInt((Goal g)->g.round).thenComparing(g->g.roundAttempts>=DirectedPolicy.RETRIES)
            .thenComparing(g->g.id.equals(failed)).thenComparingInt(g->g.sourceStart).thenComparing(g->g.id));return result;
    }
    public void attempt(Goal g,String disposition,boolean success) {
        g.attempts++;g.roundAttempts++;g.last=disposition;failed=success?"":g.id;
        if(g.roundAttempts>=DirectedPolicy.RETRIES) {g.round++;g.roundAttempts=0;g.last="DEFERRED_"+disposition;}
    }
    public void feedback(Goal g,String disposition,boolean success) {
        g.last=(g.roundAttempts==0 && g.attempts>0?"DEFERRED_":"")+disposition;failed=success?"":g.id;
    }
    public List<Map<String,Object>> ledger(String stop) {
        List<Map<String,Object>> rows=new ArrayList<>();
        for(Goal g:catalog)rows.add(Map.of("goal",g.id,"kind",g.pair?"MCDC_PAIR":"EDGE","attempts",g.attempts,
            "round",g.round,"status",covered.contains(g.id)?"WITNESSED":"NOT_WITNESSED",
            "lastDisposition",g.last,"stopDisposition",covered.contains(g.id)?"WITNESSED":stop));
        return List.copyOf(rows);
    }
}
