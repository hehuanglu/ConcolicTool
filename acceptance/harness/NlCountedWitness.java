package jcat.domain;
import java.nio.file.*;
import java.util.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;

/** Diagnostic Java x=3 witness, outside explorer output and coverage credit. */
public final class NlCountedWitness {
 public static void main(String[] args) throws Exception {
  Path project=Paths.get(args[0]),source=Paths.get(args[1]),out=Paths.get(args[2]);Files.createDirectory(out);
  JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),out.resolve("snapshot"));
  String id=f.index.methods.values().stream().filter(m->m.name.equals("counted")).findFirst().get().bindingId;
  Method m=new PrimitiveLowerer(f.registry).lower(f.index.methodSources.get(id));ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
  Files.write(out.resolve("cfg.txt"),cfg.canonical(),StandardOpenOption.CREATE_NEW);
  Map<String,ModelValue> values=Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,3));
  PrimitiveExecution.Outcome observed=PrimitiveExecution.run(m,cfg,values);
  // x=3 yields i=3 and the true result 1 in unchanged Java; keep an explicit
  // source-reviewed expected value rather than using the observed return.
  PrimitiveExecution.Outcome expected=new PrimitiveExecution.Outcome(new PrimitiveExecution.Value(Sort.INT32,1,Terms.literal(Sort.INT32,1)),"",observed.decisions,observed.visited,observed.cfgEdges);
  ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,expected);
  new JavaReplay().verify(m,input,source,out.resolve("original"));
  BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(f.registry,f.index.methodSources.get(id),out.resolve("snapshot"),out.resolve("snapshot").resolve(project.relativize(source)),out.resolve("instrumented"),ControlFlowGraph.Coverage.BRANCH);
  new JavaBranchReplay().verify(m,input,plan,out.resolve("instrumented-replay"),System.nanoTime()+30_000_000_000L);
  Files.writeString(out.resolve("scope.txt"),"DIAGNOSTIC_SOURCE_WITNESS_X3;NO_GENERATED_COVERAGE_CREDIT;NOT_DGN_READY\n",StandardOpenOption.CREATE_NEW);
 }
}
