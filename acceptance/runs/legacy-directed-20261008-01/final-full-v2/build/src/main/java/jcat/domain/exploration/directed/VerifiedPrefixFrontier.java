package jcat.domain.exploration.directed;
import java.util.*;
import jcat.domain.*;
import jcat.domain.ControlFlowGraph.*;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.domain.PrimitiveExecution.Decision;
import jcat.domain.SolverContract.*;
/** Alternatives are built only from complete, replay-verified observed executions. */
public final class VerifiedPrefixFrontier {
    public static final class Alternative {
        public final int input,index,edgeIndex,occurrence;public final String mappedNode;
        public final TestInput source;public final List<Term> constraints;public final String key;
        Alternative(int input,int index,int edgeIndex,int occurrence,String mappedNode,TestInput source,List<Term> constraints) {
            this.input=input;this.index=index;this.edgeIndex=edgeIndex;this.occurrence=occurrence;this.mappedNode=mappedNode;
            this.source=source;this.constraints=List.copyOf(constraints);this.key=constraints.toString();
        }
        public Decision decision(){return source.outcome.decisions.get(index);}
    }
    private final ControlFlowGraph graph;private final Map<String,Node> edgeNodes=new HashMap<>();
    private final List<Alternative> alternatives=new ArrayList<>();private final List<Term> domain;
    public VerifiedPrefixFrontier(ControlFlowGraph graph,List<Term> domain) {
        this.graph=graph;this.domain=List.copyOf(domain);
        for(Node n:graph.nodes.values())for(Edge e:n.edges)edgeNodes.put(e.id,n);
    }
    public void add(TestInput verified,int input) {
        if(verified.outcome.partial)throw new IllegalArgumentException("BOUNDED_FRONTIER_FORBIDDEN");
        List<Decision> decisions=verified.outcome.decisions;int[] positions=new int[decisions.size()];Arrays.fill(positions,-1);
        String[] nodes=new String[decisions.size()];Arrays.fill(nodes,"");int cursor=0;
        for(int edgeIndex=0;edgeIndex<verified.outcome.cfgEdges.size();edgeIndex++) {
            Node n=edgeNodes.get(verified.outcome.cfgEdges.get(edgeIndex));List<String> sites=new ArrayList<>();
            if(n.kind==Kind.SWITCH) {
                for(Edge e:n.edges)if(e.conditionSource!=null && e.kind!=EdgeKind.THROW)sites.add(e.conditionSource.nodeId);
            }
            if(n.kind==Kind.DECISION||n.kind==Kind.LOOP||n.kind==Kind.DO_LOOP)sites.add(n.decisionSource.nodeId);
            for(String site:sites) {
                int found=cursor;while(found<decisions.size()&&!decisions.get(found).nodeId.equals(site))found++;
                // Exceptional expression can terminate before control/dispatch.
                if(found==decisions.size())continue;
                positions[found]=edgeIndex;nodes[found]=n.id;cursor=found+1;
            }
        }
        // Unmapped runtime/boolean alternatives keep their identity. Nearest
        // following control segment is guidance, never a fabricated mapping.
        int nearest=-1;for(int i=positions.length-1;i>=0;i--) {if(positions[i]>=0)nearest=positions[i];else positions[i]=nearest;}
        List<Term> prefix=new ArrayList<>();Map<String,Integer> occurrences=new HashMap<>();
        for(int i=0;i<decisions.size();i++) {
            Decision d=decisions.get(i);int occurrence=occurrences.merge(d.nodeId,1,Integer::sum)-1;
            List<Term> query=new ArrayList<>(domain);query.addAll(prefix);query.add(Terms.not(d.constraint()));
            alternatives.add(new Alternative(input,i,positions[i],occurrence,nodes[i],verified,query));prefix.add(d.constraint());
        }
    }
    public Alternative choose(GoalSelector.Goal goal,TargetRoutePlanner.Route route,Set<String> solved,Map<String,Integer> penalties) {
        return choose(goal,route,solved,penalties,Long.MAX_VALUE);
    }
    public Alternative choose(GoalSelector.Goal goal,TargetRoutePlanner.Route route,Set<String> solved,Map<String,Integer> penalties,long deadline) {
        Alternative best=null;long bestScore=Long.MIN_VALUE,bestCost=Long.MAX_VALUE;
        for(Alternative a:alternatives) {
            if(Thread.currentThread().isInterrupted()||System.nanoTime()>=deadline)break;
            if(solved.contains(a.key))continue;
            List<String> actual=a.source.outcome.cfgEdges;int common=0;
            while(common<actual.size()&&common<route.edges.size()&&actual.get(common).equals(route.edges.get(common)))common++;
            long score=common*100000L;
            if(a.edgeIndex==common)score+=40000;
            else if(a.edgeIndex>=0 && a.edgeIndex<common)score-=20000L+(common-a.edgeIndex)*100;
            else score-=10000;
            if(goal.pair && a.mappedNode.equals(goal.node))score+=30000;
            if(!a.mappedNode.isEmpty()) {
                Node n=graph.nodes.get(a.mappedNode);
                if(n.kind==Kind.SWITCH) {
                    for(Edge e:n.edges)if(e.conditionSource!=null && e.conditionSource.nodeId.equals(a.decision().nodeId)) {
                        if(!a.decision().taken && route.edges.contains(e.id))score+=15000;
                    }
                } else {
                    Edge opposite=n.edges.get(a.decision().taken?1:0);
                    if(route.edges.contains(opposite.id))score+=12000;
                    else if(route.reachable.contains(opposite.target))score+=5000;
                }
            } else if(a.edgeIndex==common)score+=13000; // earlier guards/boolean aliases can unlock the control flip
            long cost=0;for(int i=0;i<common;i++)cost+=penalties.getOrDefault(actual.get(i),0);
            if(a.edgeIndex>=0 && a.edgeIndex<actual.size())cost+=penalties.getOrDefault(actual.get(a.edgeIndex),0);
            score-=a.index; // stable ordered occurrence tie-break
            if(score>bestScore || score==bestScore && (cost<bestCost || cost==bestCost && (best==null||a.input<best.input))) {best=a;bestScore=score;bestCost=cost;}
        }return best;
    }
    public static String inputKey(Map<String,ModelValue> values) {
        StringBuilder key=new StringBuilder();for(String id:new TreeSet<>(values.keySet())) {
            ModelValue v=values.get(id);key.append(id).append('=').append(v.sort).append(':');
            if(v.sort==Sort.STRING_SEQ){key.append(v.text.length()).append(':');for(int i=0;i<v.text.length();i++)key.append((int)v.text.charAt(i)).append(',');}
            else key.append(v.bits);key.append(';');
        }return key.toString();
    }
}
