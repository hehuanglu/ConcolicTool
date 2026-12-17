package jcat.domain;
import java.nio.file.*;
import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.exploration.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
public class LegacyCoverageDirectedReplayTest {
 @Rule public TemporaryFolder temporary=new TemporaryFolder();
 private void check(String body,ControlFlowGraph.Coverage mode)throws Exception {
  Path root=temporary.newFolder().toPath(),src=root.resolve("src/main/java");Files.createDirectories(src);
  String java="public class Sample { public static int f(int x,int y){"+body+"} }";
  Files.writeString(src.resolve("Sample.java"),java);
  Path snapshot=root.resolve("snapshot");JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),snapshot);
  assertTrue(parsed.index.usable());String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
  Method method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));ControlFlowGraph g=ControlFlowGraph.build(method,mode);
  BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),snapshot,snapshot.resolve("src/main/java"),root.resolve("instrumented"),mode);
  List<Map<String,Object>> events=new ArrayList<>();int[] run={0};
  try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
   Exploration result=new ConcolicExplorer(ExplorationAlgorithms.defaults(events::add),ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED)
    .explore(method,g,solver,100,System.nanoTime()+120000000000L,input->{
     Path out=root.resolve("input-"+run[0]++);new JavaReplay().verify(method,input,snapshot.resolve("src/main/java"),out,System.nanoTime()+60000000000L);
     new JavaBranchReplay().verify(method,input,plan,out.resolve("branch-replay"),System.nanoTime()+60000000000L);
    });
   assertFalse(result.tests.isEmpty());assertEquals(result.tests.size(),run[0]);assertTrue(result.boundedPaths.isEmpty());
   Set<String> traversed=new HashSet<>();for(TestInput t:result.tests)traversed.addAll(t.outcome.cfgEdges);
   for(ControlFlowGraph.Node n:g.nodes.values())for(ControlFlowGraph.Edge e:n.edges)if(e.coverageGoal())assertTrue("missing "+e.id,traversed.contains(e.id));
   if(mode==ControlFlowGraph.Coverage.MCDC)assertTrue(McDcReport.analyze(g,result.tests).missing.toString(),McDcReport.analyze(g,result.tests).missing.isEmpty());
   assertEquals("GOALS_WITNESSED",events.get(events.size()-1).get("stopReason"));
   assertEquals(java,Files.readString(src.resolve("Sample.java")));
   String destination=System.getProperty("jcat.checkpoint.evidence");
   if(destination!=null) {
    Path saved=Paths.get(destination).resolve("legacy-directed-"+mode+"-"+root.getFileName());
    try(java.util.stream.Stream<Path> files=Files.walk(root)) {
     for(Path p:(Iterable<Path>)files::iterator){Path to=saved.resolve(root.relativize(p));if(Files.isDirectory(p))Files.createDirectories(to);else Files.copy(p,to);}
    }
   }
  }
 }
 @Test public void nestedGuardAndMcdcPairsMatchOriginalAndInstrumentedJava()throws Exception {
  for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values())check("if(x>0 && y>0)return 1;if(x==0)return 2;return 0;",mode);
 }
 @Test public void loopOccurrencesSwitchFallthroughAndLabelsMatchJava()throws Exception {
  check("int s=0;outer:for(int i=0;i<2;i++){switch(x){case 1:s++;continue outer;case 2:s+=2;case 3:s++;break;default:s+=4;}if(s>2)break;}return s;",ControlFlowGraph.Coverage.BRANCH);
 }
 @Test public void runtimeGuardBeforeBranchIsKeptInQueriesAndReplayed()throws Exception {
  check("if(12/x>2)return 1;return 0;",ControlFlowGraph.Coverage.BRANCH);
 }
}
