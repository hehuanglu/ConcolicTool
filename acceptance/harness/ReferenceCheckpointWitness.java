package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.codec.*;
import jcat.driver.*;
import java.nio.file.*;
import java.util.*;
/** Assertions authored from Java source, not generated solver outputs. */
public class ReferenceCheckpointWitness {
 private static Path project,source,out;private static JdtFrontend.Result frontend;private static int count;
 private static Method method(String name){String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));}
 private static void check(String name,String exception,long expected,Object... args) throws Exception {
  Method m=method(name);Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();for(int i=0;i<args.length;i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,args[i]);}
  Map<String,ModelValue> in=new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));Outcome o=PrimitiveExecution.run(m,in);
  if(o.partial || !o.exception.equals(exception) || exception.isEmpty() && !m.valueType.reference() && o.value.bits!=expected)throw new AssertionError(name+": source oracle mismatch");
  Path evidence=out.resolve(name+"-"+count++);new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,o),source,evidence);
  BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),evidence.resolve("instrumented"),ControlFlowGraph.Coverage.BRANCH);
  new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(in,o),plan,evidence.resolve("branch-replay"),System.nanoTime()+30_000_000_000L);
  if(m.valueType.reference() && o.value.reference.node!=null) {
   SymbolicReference r=o.value.reference;SymbolicReference copy=new SymbolicReference("corrupt-copy",r.type,r.node,r.length,r.elements,r.nullElements,true,r.arrayContent);
   Outcome wrong=new Outcome(new Value(-999,Terms.literal(Sort.INT32,-999),copy),"",o.decisions,o.visited,o.cfgEdges,false,"",o.heapNodes);
   try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,evidence.resolve("wrong-alias"));throw new AssertionError("copied return accepted");}
   catch(java.io.IOException rejected){if(!rejected.getMessage().contains("JAVA_REPLAY_FAILED"))throw rejected;}
  }
 }
 public static void main(String[] args) throws Exception {
  project=Paths.get(args[0]);source=project.resolve("src/main/java");out=Paths.get(args[1]);Files.createDirectory(out);
  frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));if(!frontend.index.usable())throw new AssertionError("frontend");
  int[] same={1};check("shadow","",6,same,same);check("shadow","",7,new int[]{1},new int[]{3});
  check("choose","",0,new int[]{1},new int[]{1},true);check("choose","",0,new int[]{1},new int[]{1},false);check("choose","",0,null,new int[0],true);
  check("chooseText","",0,new String("same"),new String("same"),true);check("chooseText","",0,new String("same"),new String("same"),false);
  check("argumentOrder","java.lang.ArithmeticException",0,null,0);check("argumentOrder","java.lang.NullPointerException",0,null,1);check("argumentOrder","",'b',"abc",1);
  System.out.println("REFERENCE_SOURCE_ASSERTIONS="+count+";ORIGINAL_AND_INSTRUMENTED_REPLAYS="+count+"+"+count+";ALIAS_NEGATIVE_CONTROLS=4");
 }
}
