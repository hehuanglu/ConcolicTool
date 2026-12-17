package jcat.domain;
import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.exploration.directed.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class DirectedMcdcGoalTest {
 private static Semantics.SourceRef ref(String s){return new Semantics.SourceRef("s","S.java",s,0,1,s,"source");}
 private static Expr variable(String id){return new Expr("variable",Sort.BOOL,id,0,List.of(),ref(id));}
 private static Expr op(String op,Expr a,Expr b,String site){return new Expr(op,Sort.BOOL,"",0,List.of(a,b),ref(site));}
 private static Stmt returned(int n){return new Stmt("return",new Expr("literal",Sort.INT32,"",n,List.of(),ref("n"+n)),List.of(),ref("r"+n));}
 @Test public void completeBranchEdgesDoNotEraseMissingMcdcPair() {
  Expr expr=op("||",op("&&",variable("a"),variable("b"),"ab"),op("&&",variable("c"),variable("d"),"cd"),"expression");
  Method m=new Method("S#f(ZZZZ)I","S","f",Sort.INT32,List.of(new Parameter("a","a",Sort.BOOL),new Parameter("b","b",Sort.BOOL),new Parameter("c","c",Sort.BOOL),new Parameter("d","d",Sort.BOOL)),new Stmt("if",expr,List.of(returned(1),returned(0)),ref("if")));
  ControlFlowGraph g=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.MCDC);List<TestInput> tests=new ArrayList<>();
  for(int[] row:new int[][]{{1,0,1,0},{0,0,0,0},{1,1,0,0},{0,0,1,1}}) {
   Map<String,ModelValue> values=new TreeMap<>();for(int i=0;i<4;i++)values.put("abcd".substring(i,i+1),new ModelValue(Sort.BOOL,row[i]));
   tests.add(new TestInput(values,PrimitiveExecution.run(m,g,values)));
  }
  Set<String> edges=new HashSet<>();for(TestInput t:tests)edges.addAll(t.outcome.cfgEdges);
  for(ControlFlowGraph.Node n:g.nodes.values())for(ControlFlowGraph.Edge e:n.edges)if(e.coverageGoal())assertTrue(edges.contains(e.id));
  assertFalse(McDcReport.analyze(g,tests).missing.isEmpty());
  GoalSelector goals=new GoalSelector(g);goals.update(g,tests);assertFalse(goals.missing().isEmpty());
  assertTrue(goals.missing().stream().allMatch(goal->goal.pair));
 }
}
