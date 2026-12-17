package jcat.domain.exploration.algorithms;
import java.util.*;
import jcat.domain.*;
import jcat.domain.ControlFlowGraph.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.SolverContract.*;
import jcat.domain.exploration.ExplorationAlgorithm;
import jcat.domain.exploration.directed.*;
import jcat.domain.exploration.directed.GoalSelector.Goal;
import jcat.domain.exploration.directed.VerifiedPrefixFrontier.Alternative;
/** Missing goal -> weighted DFS -> verified observed divergence -> solve -> Java replay. */
public final class LegacyCoverageDirectedExplorer implements ExplorationAlgorithm {
    private final DirectedObserver observer;
    public LegacyCoverageDirectedExplorer(){this(DirectedObserver.NONE);}
    public LegacyCoverageDirectedExplorer(DirectedObserver observer){this.observer=Objects.requireNonNull(observer);}
    private static final class Events {
        final DirectedObserver observer;int sequence;
        Events(DirectedObserver observer){this.observer=observer;}
        void emit(String type,Map<String,Object> fields)throws Exception {
            Map<String,Object> event=new TreeMap<>(fields);event.put("event",type);event.put("sequence",sequence++);observer.record(Collections.unmodifiableMap(event));
        }
    }
    @Override public Exploration explore(Method method,ControlFlowGraph graph,SolverContract solver,int maxPaths,
            long deadline,ReplayCheck replay,BoundedCheck bounded,Results results)throws Exception {
        if(maxPaths<1)throw new IllegalArgumentException("INVALID_PATH_LIMIT");Objects.requireNonNull(bounded,"bounded evidence sink");
        Events events=new Events(observer);events.emit("START",Map.of("policy",DirectedPolicy.metadata()));
        ReferenceInputs inputs=new ReferenceInputs(method);GoalSelector goals=new GoalSelector(graph);
        VerifiedPrefixFrontier frontier=new VerifiedPrefixFrontier(graph,inputs.constraints());
        Map<String,Integer> penalties=new TreeMap<>();Map<String,String> solved=new TreeMap<>();Set<String> seen=new HashSet<>();
        TargetRoutePlanner planner=new TargetRoutePlanner(method,graph,new Random(0),penalties);
        List<TestInput> tests=new ArrayList<>(),boundedPaths=new ArrayList<>();List<String> queries=new ArrayList<>();boolean partial=false;
        Map<String,ModelValue> candidate=new TreeMap<>(inputs.seed());int producer=-1;Goal target=null;TargetRoutePlanner.Route route=null;String stop="FRONTIER_EXHAUSTED";
        while(true) {
            if(Thread.currentThread().isInterrupted()){partial=true;stop="CANCELLED";break;}
            if(System.nanoTime()>=deadline){partial=true;stop="TIME_LIMIT";break;}
            if(tests.size()+boundedPaths.size()>=maxPaths){partial=true;stop="PATH_LIMIT";break;}
            if(candidate!=null) {
                seen.add(VerifiedPrefixFrontier.inputKey(candidate));Outcome outcome=PrimitiveExecution.run(method,graph,candidate);
                TestInput test=results.testInput(candidate,outcome,producer);candidate=null;
                if(outcome.partial) {
                    boundedPaths.add(test);partial=true;bounded.record(test);
                    events.emit("BOUNDED",Map.of("producerQuery",producer,"bound",outcome.boundReason,"cfgEdges",outcome.cfgEdges));
                    if(target!=null){penalize(route,target,penalties);goals.feedback(target,"BOUNDED",false);}
                } else {
                    replay.verify(test);tests.add(test);frontier.add(test,tests.size()-1);goals.update(graph,tests);
                    boolean hit=target!=null&&goals.witnessed(target);
                    events.emit("VERIFIED",Map.of("input",tests.size()-1,"producerQuery",producer,"cfgEdges",outcome.cfgEdges,
                        "target",target==null?"SEED":target.id,"targetHit",hit));
                    if(target!=null){if(!hit)penalize(route,target,penalties);goals.feedback(target,hit?"TARGET_WITNESSED":"TARGET_MISS",hit);}
                }
                if(target!=null)events.emit("FEEDBACK",Map.of("query",producer,"target",target.id,"disposition",target.last,"penalties",new TreeMap<>(penalties)));
            }
            if(Thread.currentThread().isInterrupted()||System.nanoTime()>=deadline){partial=true;stop=Thread.currentThread().isInterrupted()?"CANCELLED":"TIME_LIMIT";break;}
            if(goals.missing().isEmpty()){stop="GOALS_WITNESSED";break;}
            if(tests.size()+boundedPaths.size()>=maxPaths){partial=true;stop="PATH_LIMIT";break;}
            Alternative next=null;target=null;route=null;String unavailable="FRONTIER_EXHAUSTED";
            for(Goal g:goals.ordered()) {
                TargetRoutePlanner.Route planned=planner.plan(g,deadline);
                if(!planned.disposition.equals("ROUTE_FOUND")) {
                    g.last=planned.disposition;events.emit("PLAN",Map.of("target",g.id,"route",planned.edges,"disposition",planned.disposition));
                    if(Set.of("CANCELLED","TIME_LIMIT","PLANNER_BUDGET").contains(planned.disposition)){partial=true;unavailable=planned.disposition;}
                    if(planned.disposition.equals("CANCELLED")||planned.disposition.equals("TIME_LIMIT"))break;
                    continue;
                }
                Alternative a=frontier.choose(g,planned,solved.keySet(),penalties,deadline);
                if(a!=null){next=a;target=g;route=planned;break;}g.last="NO_NOVEL_VERIFIED_FRONTIER";
            }
            if(Thread.currentThread().isInterrupted()||System.nanoTime()>=deadline){partial=true;stop=Thread.currentThread().isInterrupted()?"CANCELLED":"TIME_LIMIT";break;}
            if(next==null){stop=unavailable;break;}
            int queryId=queries.size();Decision flip=next.decision();List<String> expected=prefix(next,true);
            events.emit("QUERY_REQUEST",Map.of("query",queryId,"target",target.id,"route",route.edges,"sourceInput",next.input,
                "sourceProducerQuery",next.source.producerQuery,"decisionIndex",next.index,"site",flip.nodeId,"occurrence",next.occurrence,
                "mapping",next.mappedNode.isEmpty()?"UNMAPPED_OBSERVED_ALTERNATIVE":next.mappedNode,"expectedPrefix",expected));
            long millis=Math.max(1,Math.min(5000,(deadline-System.nanoTime())/1000000));Result result=solver.solve(next.constraints,millis);
            queries.add(next.key+" => "+result.status+" "+result.diagnostic);solved.put(next.key,result.status.name());
            events.emit("QUERY_RESULT",Map.of("query",queryId,"status",result.status.name()));
            goals.attempt(target,result.status.name(),result.status==Status.SAT);
            if(result.status==Status.ERROR)throw new IllegalStateException("SOLVER_ERROR: "+result.diagnostic);
            if(result.status!=Status.SAT) {
                if(result.status==Status.UNKNOWN)partial=true;
                penalize(route,target,penalties);
                events.emit("PENALTY",Map.of("query",queryId,"target",target.id,"reason",result.status.name(),"penalties",new TreeMap<>(penalties)));
                continue;
            }
            Map<String,ModelValue> decoded=new TreeMap<>(inputs.decode(result.values));Outcome check=PrimitiveExecution.run(method,graph,decoded);
            boolean matched=check.decisions.size()>next.index;
            for(int i=0;matched&&i<=next.index;i++) {
                Decision actual=check.decisions.get(i),original=next.source.outcome.decisions.get(i);
                matched=actual.nodeId.equals(original.nodeId)&&actual.taken==(i==next.index?!original.taken:original.taken);
            }
            if(!matched) {
                List<String> actual=new ArrayList<>();for(Decision d:check.decisions)actual.add(d.nodeId+"="+d.taken);
                throw results.prefixMismatch(method,queryId,expected,actual,decoded);
            }
            if(seen.contains(VerifiedPrefixFrontier.inputKey(decoded))) {
                penalize(route,target,penalties);goals.feedback(target,"DUPLICATE_MODEL",false);
                events.emit("DUPLICATE",Map.of("query",queryId,"target",target.id));continue;
            }
            candidate=decoded;producer=queryId;
        }
        events.emit("FINISH",Map.of("stopReason",stop,"partial",partial,"goals",goals.ledger(stop),"penalties",new TreeMap<>(penalties),"queryCache",new TreeMap<>(solved)));
        return results.exploration(tests,queries,boundedPaths,partial);
    }
    private static List<String> prefix(Alternative a,boolean flip) {
        List<String> p=new ArrayList<>();for(int i=0;i<=a.index;i++){Decision d=a.source.outcome.decisions.get(i);p.add(d.nodeId+"="+(i==a.index&&flip?!d.taken:d.taken));}return p;
    }
    private static void penalize(TargetRoutePlanner.Route route,Goal goal,Map<String,Integer> penalties) {
        if(route!=null)for(String e:route.edges)penalties.merge(e,1,Integer::sum);
        if(!goal.edge.isEmpty())penalties.merge(goal.edge,2,Integer::sum);
    }
}
