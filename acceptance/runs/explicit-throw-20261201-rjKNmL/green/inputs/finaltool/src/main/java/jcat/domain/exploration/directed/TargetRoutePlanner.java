package jcat.domain.exploration.directed;
import java.util.*;
import jcat.domain.*;
import jcat.domain.ControlFlowGraph.*;
/** Structural guidance only. Iterative DFS restores occurrence counters on backtracking. */
public final class TargetRoutePlanner {
    public static final class Route {
        public final List<String> edges;public final Set<String> reachable;public final String disposition;
        Route(List<String> edges,Set<String> reachable,String disposition) {
            this.edges=List.copyOf(edges);this.reachable=Set.copyOf(reachable);this.disposition=disposition;
        }
    }
    private final ControlFlowGraph graph;private final PrimitiveIr.Method method;private final Random random;
    private final Map<String,Integer> penalties;private final int cap;
    public TargetRoutePlanner(PrimitiveIr.Method method,ControlFlowGraph graph,Random random,Map<String,Integer> penalties) {
        this(method,graph,random,penalties,DirectedPolicy.MAX_PLANNER_STEPS);
    }
    public TargetRoutePlanner(PrimitiveIr.Method method,ControlFlowGraph graph,Random random,Map<String,Integer> penalties,int cap) {
        this.method=method;this.graph=graph;this.random=random;this.penalties=penalties;this.cap=cap;
    }
    private static class Frame {
        final String node;final List<Edge> edges;final String incoming;int next;
        Frame(String node,List<Edge> edges,String incoming){this.node=node;this.edges=edges;this.incoming=incoming;}
    }
    public Route plan(GoalSelector.Goal goal,long deadline) {
        Map<String,List<String>> predecessors=new HashMap<>();int steps=0;
        for(Node n:graph.nodes.values())for(Edge e:n.edges) {
            String stop=stop(++steps,deadline);if(!stop.isEmpty())return new Route(List.of(),Set.of(),stop);
            predecessors.computeIfAbsent(e.target,k->new ArrayList<>()).add(n.id);
        }
        Set<String> reachable=new HashSet<>();Deque<String> queue=new ArrayDeque<>();queue.add(goal.node);
        while(!queue.isEmpty()) {
            String stop=stop(++steps,deadline);if(!stop.isEmpty())return new Route(List.of(),reachable,stop);
            String n=queue.remove();if(reachable.add(n))queue.addAll(predecessors.getOrDefault(n,List.of()));
        }
        if(!reachable.contains(graph.entry))return new Route(List.of(),reachable,"STRUCTURALLY_UNREACHABLE");
        Map<String,Integer> iterations=new HashMap<>();List<String> path=new ArrayList<>();Deque<Frame> stack=new ArrayDeque<>();
        stack.push(new Frame(graph.entry,ordered(graph.nodes.get(graph.entry).edges),""));
        while(!stack.isEmpty()) {
            String stop=stop(++steps,deadline);if(!stop.isEmpty())return new Route(List.of(),reachable,stop);
            Frame f=stack.peek();Node node=graph.nodes.get(f.node);
            if(goal.pair && node.id.equals(goal.node))return new Route(path,reachable,"ROUTE_FOUND");
            if(f.next>=f.edges.size()) {
                stack.pop();if(!f.incoming.isEmpty()) {path.remove(path.size()-1);
                    Frame parent=stack.peek();Node p=graph.nodes.get(parent.node);
                    if(isLoop(p)&&edge(p,f.incoming).kind==EdgeKind.TRUE)iterations.compute(p.id,(k,v)->v-1);
                }continue;
            }
            Edge e=f.edges.get(f.next++);
            if(isLoop(node)&&e.kind==EdgeKind.TRUE && iterations.getOrDefault(node.id,0)+(node.kind==Kind.DO_LOOP?1:0)>=method.bounds.loopLimit(node.source.start))continue;
            if(e.id.equals(goal.edge)) {path.add(e.id);return new Route(path,reachable,"ROUTE_FOUND");}
            if(!reachable.contains(e.target))continue;
            if(isLoop(node)&&e.kind==EdgeKind.TRUE)iterations.merge(node.id,1,Integer::sum);
            path.add(e.id);stack.push(new Frame(e.target,ordered(graph.nodes.get(e.target).edges),e.id));
        }
        return new Route(List.of(),reachable,"NO_ROUTE_WITHIN_EXECUTION_BOUNDS");
    }
    private String stop(int steps,long deadline) {
        if(Thread.currentThread().isInterrupted())return "CANCELLED";
        if(System.nanoTime()>=deadline)return "TIME_LIMIT";
        return steps>cap?"PLANNER_BUDGET":"";
    }
    private static boolean isLoop(Node n){return n.kind==Kind.LOOP||n.kind==Kind.DO_LOOP;}
    private static Edge edge(Node n,String id){return n.edges.stream().filter(e->e.id.equals(id)).findFirst().orElseThrow();}
    private List<Edge> ordered(List<Edge> edges) {
        List<Edge> remaining=new ArrayList<>(edges);remaining.sort(Comparator.comparing(e->e.id));
        List<Edge> result=new ArrayList<>();boolean uniform=random.nextDouble()<.2;
        while(!remaining.isEmpty()) {
            int pick;
            if(uniform)pick=random.nextInt(remaining.size());else {
                double total=0;for(Edge e:remaining)total+=1.0/(1.0+penalties.getOrDefault(e.id,0));
                double ticket=random.nextDouble()*total;pick=remaining.size()-1;
                for(int i=0;i<remaining.size();i++){ticket-=1.0/(1.0+penalties.getOrDefault(remaining.get(i).id,0));if(ticket<0){pick=i;break;}}
            }
            result.add(remaining.remove(pick));
        }return result;
    }
}
