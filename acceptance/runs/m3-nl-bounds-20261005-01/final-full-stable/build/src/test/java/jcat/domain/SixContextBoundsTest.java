package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import static org.junit.Assert.*;
import java.nio.file.*;
import java.net.URLClassLoader;
import java.lang.reflect.InvocationTargetException;
import java.util.*;

/** Exact unchanged scoped sources compiled independently under Java11. */
public class SixContextBoundsTest {
 private static Path base,source;private static JdtFrontend.Result parsed;private static URLClassLoader loader;
 private static final String[] owners={"prob_0003","prob_0242","prob_0383","prob_0387","prob_0389","prob_0424"};
 @BeforeClass public static void prepare() throws Exception {
  base=Paths.get(System.getProperty("jcat.checkpoint.evidence")).resolve("six-bounds-"+UUID.randomUUID());
  source=base.resolve("project/src");Files.createDirectories(source);
  Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
  for(String owner:owners)Files.copy(root.resolve("original-tool/experienceData/String.LeetCode/java/"+owner+".java"),source.resolve(owner+".java"));
  parsed=new JdtFrontend().parse(new ProjectEnvironment(base.resolve("project"),List.of(source),List.of()),base.resolve("snapshot"));assertTrue(parsed.index.usable());
  Path classes=base.resolve("oracle-classes");Files.createDirectory(classes);List<String> cmd=new ArrayList<>(List.of("javac","--release","11","-proc:none","-d",classes.toString()));
  for(String owner:owners)cmd.add(source.resolve(owner+".java").toString());
  Process p=new ProcessBuilder(cmd).redirectOutput(base.resolve("oracle-stdout.txt").toFile()).redirectError(base.resolve("oracle-stderr.txt").toFile()).start();int code=p.waitFor();
  Files.writeString(base.resolve("oracle-command.txt"),cmd+"\nexit="+code+"\njava="+System.getProperty("java.version"));assertEquals(0,code);
  loader=new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()},null);
 }
 @AfterClass public static void close() throws Exception {if(loader!=null)loader.close();}
 private Method method(String owner) {
  String id=parsed.index.methods.values().stream().filter(m->m.owner.equals(owner)&&!m.name.equals(owner)).findFirst().get().bindingId;
  return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
 }
 private Outcome check(String owner,boolean solverCheck,boolean replay,Object... args) throws Exception {
  Method m=method(owner);ReferenceInputs refs=new ReferenceInputs(m);Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
  Class<?>[] classes=new Class<?>[args.length];for(int i=0;i<args.length;i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);roots.put(p.id,args[i]);classes[i]=p.valueType.keyword.equals("int")?int.class:String.class;}
  Map<String,ModelValue> inputs=refs.encode(ValueGraphCodec.fromRuntime(types,roots));Class<?> type=loader.loadClass(owner);
  java.lang.reflect.Constructor<?> ctor=type.getDeclaredConstructor();ctor.setAccessible(true);java.lang.reflect.Method target=type.getDeclaredMethod(m.name,classes);target.setAccessible(true);
  Object expected=null;String exception="";try{expected=target.invoke(ctor.newInstance(),args);}catch(InvocationTargetException e){exception=e.getCause().getClass().getName();}
  long start=System.nanoTime();Outcome out=PrimitiveExecution.run(m,inputs);long nanos=System.nanoTime()-start;
  Files.writeString(base.resolve("attempt-"+UUID.randomUUID()+".txt"),m.id+"\npartial="+out.partial+"\nbound="+out.boundReason+"\nexception="+out.exception+"\nexecutionNanos="+nanos+"\nvisited="+out.visited.size()+"\n");
  assertFalse(owner+" cannot compare mandatory Java outcome: "+out.boundReason,out.partial);assertEquals(exception,out.exception);
  if(exception.isEmpty()){long bits=expected instanceof Boolean?((Boolean)expected?1:0):expected instanceof Character?(Character)expected:((Number)expected).longValue();assertEquals(owner,bits,out.value.bits);}
  if(solverCheck) {
   List<Term> terms=new ArrayList<>(refs.constraints());for(Map.Entry<String,ModelValue> e:inputs.entrySet()){
    ModelValue v=e.getValue();Sort sort=v.sort==Sort.REFERENCE?Sort.INT32:v.sort;
    terms.add(Terms.op("==",Sort.BOOL,Terms.variable(sort,e.getKey()),sort==Sort.STRING_SEQ?StringTerm.literal(v.text).term:Terms.literal(sort,v.bits)));
   }
   for(Decision d:out.decisions)terms.add(d.constraint());
   try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
    Result r=solver.solve(terms,5000);String key=owner+"-"+UUID.randomUUID();Files.writeString(base.resolve(key+".smt2"),solver.constraintsEvidence());Files.writeString(base.resolve(key+".model"),solver.modelEvidence());
    assertEquals(owner+" pinned Java witness falsely infeasible: "+r.diagnostic,Status.SAT,r.status);
    Outcome decoded=PrimitiveExecution.run(m,refs.decode(r.values));assertFalse(decoded.partial);assertEquals(out.exception,decoded.exception);
    if(exception.isEmpty()) {
     List<Term> wrong=new ArrayList<>(terms);wrong.add(Terms.not(Terms.op("==",Sort.BOOL,out.value.term,Terms.literal(out.value.sort,out.value.bits))));
     Result negative=solver.solve(wrong,5000);Files.writeString(base.resolve(key+"-wrong.smt2"),solver.constraintsEvidence());assertEquals(owner+" unconstrained return",Status.UNSAT,negative.status);
    }
   }
  }
  if(replay){new JavaReplay().verify(m,new ConcolicExplorer.TestInput(inputs,out),source,base.resolve("original-"+UUID.randomUUID()));
   BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(m.id),base.resolve("snapshot"),base.resolve("snapshot/src"),base.resolve("instrumented-"+UUID.randomUUID()),ControlFlowGraph.Coverage.BRANCH);
   new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(inputs,out),plan,base.resolve("branch-"+UUID.randomUUID()),System.nanoTime()+60_000_000_000L);
  }
  return out;
 }
 @Test public void longest128AndSlidingLoop16() throws Exception {check("prob_0003",true,true,"");check("prob_0003",false,false,"abcdefghijklmnop");check("prob_0003",false,false,"aaaaaaaaaaaaaaaa");check("prob_0003",false,false,(Object)null);check("prob_0003",true,false,"\ud800");}
 @Test public void anagram26ScanAndInput16() throws Exception {check("prob_0242",true,true,"","");check("prob_0242",true,false,"a","b");check("prob_0242",false,false,"aaaaaaaaaaaaaaaa","aaaaaaaaaaaaaaaa");check("prob_0242",false,false,null,"");check("prob_0242",false,false,"\ud800","\ud800");}
 @Test public void construct26AndTwoLoops16() throws Exception {check("prob_0383",true,true,"a","a");check("prob_0383",false,false,"aaaaaaaaaaaaaaaa","aaaaaaaaaaaaaaaa");check("prob_0383",false,false,"a","");check("prob_0383",false,false,null,"");check("prob_0383",true,false,"\udfff","");}
 @Test public void unique26AndTwoLoops16() throws Exception {check("prob_0387",true,true,"a");check("prob_0387",false,false,"aaaaaaaaaaaaaaaa");check("prob_0387",false,false,(Object)null);check("prob_0387",true,false,"\ud800");}
 @Test public void difference26And17thBodyException() throws Exception {check("prob_0389",true,true,"","a");check("prob_0389",false,false,"abcdefghijklmnop","abcdefghijklmnop");check("prob_0389",false,false,"","");check("prob_0389",false,false,null,"");check("prob_0389",true,false,"","\ud800");}
 @Test public void replacement26AndLoop16() throws Exception {check("prob_0424",true,true,"AA",0);check("prob_0424",false,false,"AAAAAAAAAAAAAAAA",0);check("prob_0424",false,false,"ABABABABABABABAB",-1);check("prob_0424",false,false,null,0);check("prob_0424",true,false,"\ud800",0);}
}
