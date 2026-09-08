package jcat.domain;

import java.util.*;
import jcat.domain.ControlFlowGraph.*;
import jcat.domain.ConcolicExplorer.TestInput;

/** Masking MC/DC witnesses over observed Java-short-circuit executions.
 * Missing conditions remain NOT_EVALUATED; no infeasibility is inferred. */
public final class McDcReport {
    public static final String POLICY="MASKING_SHORT_CIRCUIT";
    public static final class Witness {
        public final String groupId,conditionId;
        public final int leftInput,rightInput;
        public final boolean leftCondition,rightCondition,leftDecision,rightDecision;
        Witness(String group,String condition,int left,int right,boolean lc,boolean rc,boolean ld,boolean rd) {
            groupId=group;conditionId=condition;leftInput=left;rightInput=right;
            leftCondition=lc;rightCondition=rc;leftDecision=ld;rightDecision=rd;
        }
    }
    private static final class Observation {
        final int input;final Map<String,Boolean> values;final Boolean outcome;
        Observation(int input,Map<String,Boolean> values,Boolean outcome) {this.input=input;this.values=values;this.outcome=outcome;}
    }
    public final Map<String,Witness> witnesses;
    public final Set<String> missing;
    private McDcReport(Map<String,Witness> witnesses,Set<String> missing) {
        this.witnesses=Collections.unmodifiableMap(new TreeMap<>(witnesses));this.missing=Collections.unmodifiableSet(new TreeSet<>(missing));
    }
    public static McDcReport analyze(ControlFlowGraph graph,List<TestInput> tests) {
        if(graph.coverage!=Coverage.MCDC)throw new IllegalArgumentException("MCDC_GRAPH_REQUIRED");
        Map<String,Edge> edges=new HashMap<>();Map<String,String> sources=new HashMap<>();
        for(Node node:graph.nodes.values())for(Edge edge:node.edges){edges.put(edge.id,edge);sources.put(edge.id,node.id);}
        Map<String,Witness> found=new TreeMap<>();Set<String> missing=new TreeSet<>();
        for(DecisionGroup group:graph.decisionGroups.values()) {
            if(group.trueTarget.equals(group.falseTarget)) {
                for(String condition:group.conditions)missing.add(key(group.id,condition));
                continue;
            }
            List<Observation> observations=new ArrayList<>();
            for(int i=0;i<tests.size();i++) {
                Map<String,Boolean> values=new LinkedHashMap<>();Boolean outcome=null;
                for(String edgeId:tests.get(i).outcome.cfgEdges) {
                    Edge edge=edges.get(edgeId);String source=sources.get(edgeId);
                    if(!group.conditions.contains(source))continue;
                    if(edge.kind!=EdgeKind.TRUE && edge.kind!=EdgeKind.FALSE)throw new IllegalStateException("INVALID_MCDC_CONDITION_EDGE");
                    values.put(source,edge.kind==EdgeKind.TRUE);
                    if(edge.target.equals(group.trueTarget))outcome=true;
                    if(edge.target.equals(group.falseTarget))outcome=false;
                }
                if(!values.isEmpty() && outcome==null)throw new IllegalStateException("MISSING_MCDC_DECISION_OUTCOME: "+group.id);
                observations.add(new Observation(i,values,outcome));
            }
            for(String condition:group.conditions) {
                Witness witness=find(group,condition,observations);
                if(witness==null)missing.add(key(group.id,condition));else found.put(key(group.id,condition),witness);
            }
        }
        return new McDcReport(found,missing);
    }
    private static Witness find(DecisionGroup group,String condition,List<Observation> values) {
        for(int left=0;left<values.size();left++)for(int right=left+1;right<values.size();right++) {
            Observation a=values.get(left),b=values.get(right);
            if(a.outcome==null || b.outcome==null || a.outcome.equals(b.outcome))continue;
            Boolean av=a.values.get(condition),bv=b.values.get(condition);
            if(av==null || bv==null || av.equals(bv))continue;
            boolean conflict=false;
            for(String other:group.conditions)if(!other.equals(condition)) {
                Boolean ao=a.values.get(other),bo=b.values.get(other);
                if(ao!=null && bo!=null && !ao.equals(bo)){conflict=true;break;}
            }
            if(!conflict)return new Witness(group.id,condition,a.input,b.input,av,bv,a.outcome,b.outcome);
        }
        return null;
    }
    private static String key(String group,String condition) {return group+"|"+condition;}
    public List<String> canonical() {
        List<String> lines=new ArrayList<>(List.of("policy="+POLICY,"scope=observed-witness-pairs;not-infeasibility-proof"));
        for(Map.Entry<String,Witness> item:witnesses.entrySet()) {
            Witness w=item.getValue();lines.add("WITNESS\t"+w.groupId+"\t"+w.conditionId+"\tinput-"+w.leftInput+"\tinput-"+w.rightInput+
                "\tcondition="+w.leftCondition+"->"+w.rightCondition+"\tdecision="+w.leftDecision+"->"+w.rightDecision);
        }
        for(String value:missing) {int split=value.indexOf('|');lines.add("NOT_WITNESSED\t"+value.substring(0,split)+"\t"+value.substring(split+1));}
        return List.copyOf(lines);
    }
}
