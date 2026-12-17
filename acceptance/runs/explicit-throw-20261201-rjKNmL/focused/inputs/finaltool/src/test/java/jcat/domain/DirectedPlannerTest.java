package jcat.domain;
import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.Sort;
import jcat.domain.exploration.directed.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class DirectedPlannerTest {
 private static Semantics.SourceRef ref(String s){return new Semantics.SourceRef("s","S.java",s,0,1,s,"source");}
 private static Expr literal(long x){return new Expr("literal",Sort.INT32,"",x,List.of(),ref("n"+x));}
 private static Expr condition(String site){return new Expr(">",Sort.BOOL,"",0,List.of(new Expr("variable",Sort.INT32,"x",0,List.of(),ref("x")),literal(0)),ref(site));}
 private static Stmt empty(String site){return new Stmt("block",null,List.of(),ref(site));}
 @Test public void penaltyChangesWeightedReconvergingRoutePreferenceAndSeedPinsOrder() {
  Stmt split=new Stmt("if",condition("splitCondition"),List.of(empty("yes"),empty("no")),ref("split"));
  Stmt target=new Stmt("if",condition("targetCondition"),List.of(empty("targetYes"),empty("targetNo")),ref("target"));
  Method m=new Method("S#f(I)I","S","f",Sort.INT32,List.of(new Parameter("x","x",Sort.INT32)),new Stmt("block",null,List.of(split,target,new Stmt("return",literal(0),List.of(),ref("return"))),ref("body")));
  ControlFlowGraph g=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);GoalSelector.Goal goal=new GoalSelector(g).missing().stream().filter(x->x.node.contains("target/cfg")&&x.edge.contains("/TRUE/")).findFirst().get();
  String punished=g.nodes.values().stream().filter(n->n.id.contains("split/cfg")).findFirst().get().edges.get(0).id;
  int unbiased=0,penalized=0;Random a=new Random(0),b=new Random(0);
  for(int i=0;i<200;i++) {
   if(new TargetRoutePlanner(m,g,a,Map.of()).plan(goal,Long.MAX_VALUE).edges.contains(punished))unbiased++;
   if(new TargetRoutePlanner(m,g,b,Map.of(punished,100)).plan(goal,Long.MAX_VALUE).edges.contains(punished))penalized++;
  }assertTrue(unbiased>65&&unbiased<135);assertTrue("penalty must change route preference",penalized<unbiased/2);
  assertEquals(new TargetRoutePlanner(m,g,new Random(0),Map.of()).plan(goal,Long.MAX_VALUE).edges,new TargetRoutePlanner(m,g,new Random(0),Map.of()).plan(goal,Long.MAX_VALUE).edges);
 }
 @Test public void actualLoopBoundsAndDoInitialBodyRestrictRepeatedOccurrences() {
  for(String op:List.of("while","do","for")) {
   Stmt loop=op.equals("for")?new Stmt(op,condition("cond"),List.of(empty("init"),empty("bodyLoop"),empty("update")),ref("loop")):new Stmt(op,condition("cond"),List.of(empty("bodyLoop")),ref("loop"));
   Method m=new Method("S#f(I)I","S","f",Sort.INT32,List.of(new Parameter("x","x",Sort.INT32)),new Stmt("block",null,List.of(loop,new Stmt("return",literal(0),List.of(),ref("r"))),ref("body")));
   ControlFlowGraph g=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
   GoalSelector.Goal goal=new GoalSelector(g).missing().stream().filter(x->x.edge.contains("/FALSE/")).findFirst().get();
   for(int seed=0;seed<30;seed++) {
    TargetRoutePlanner.Route route=new TargetRoutePlanner(m,g,new Random(seed),Map.of()).plan(goal,Long.MAX_VALUE);
    assertEquals("ROUTE_FOUND",route.disposition);assertEquals(goal.edge,route.edges.get(route.edges.size()-1));
    long repeats=route.edges.stream().filter(e->e.contains("/TRUE/")).count();assertTrue(repeats<=m.bounds.loopLimit(0)-(op.equals("do")?1:0));
   }
  }
 }
}
