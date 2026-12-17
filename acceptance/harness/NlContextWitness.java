package jcat.domain;
import java.nio.file.*;
import java.net.URLClassLoader;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import jcat.frontend.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.reporting.RunReport;

/** Independent unchanged Java bytecode vs integrated domain; no coverage credit. */
public final class NlContextWitness {
 public static void main(String[] args) throws Exception {
  Path project=Paths.get(args[0]),source=Paths.get(args[1]),classes=Paths.get(args[2]),out=Paths.get(args[4]);Files.createDirectory(out);
  JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),out.resolve("snapshot"));
  Method m=new PrimitiveLowerer(f.registry).lower(f.index.methodSources.get(args[3]));
  Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
  for(Parameter p:m.parameters) {
   types.put(p.id,p.valueType.keyword);Object value;
   switch(p.valueType.keyword) {
    case "java.lang.String":value=m.name.equals("characterReplacement")?"AA":"aa";break;
    case "int[]":value=new int[]{2,2};break;
    case "int":value=2;break;
    case "char":value='a';break;
    default:throw new IllegalArgumentException("WITNESS_INPUT_TYPE: "+p.valueType.keyword);
   }
   roots.put(p.id,value);
  }
  ReferenceInputs refs=new ReferenceInputs(m);Map<String,ModelValue> inputs=refs.encode(ValueGraphCodec.fromRuntime(types,roots));
  Map<String,Object> caller=ValueGraphCodec.runtime(refs.preGraph(inputs));Object[] javaArgs=new Object[m.parameters.size()];
  Class<?>[] parameterTypes=new Class<?>[javaArgs.length];
  for(int i=0;i<javaArgs.length;i++) {
   Parameter p=m.parameters.get(i);javaArgs[i]=p.valueType.reference()?caller.get(p.id):roots.get(p.id);
   parameterTypes[i]=p.valueType.keyword.equals("int")?int.class:p.valueType.keyword.equals("char")?char.class:p.valueType.keyword.equals("int[]")?int[].class:String.class;
  }
  Object expected=null;String exception="";
  try(URLClassLoader loader=new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()},null)) {
   Class<?> owner=loader.loadClass(m.owner);java.lang.reflect.Method target=owner.getDeclaredMethod(m.name,parameterTypes);target.setAccessible(true);
   Object receiver=null;if(!m.isStatic){java.lang.reflect.Constructor<?> constructor=owner.getDeclaredConstructor();constructor.setAccessible(true);receiver=constructor.newInstance();}
   try {expected=target.invoke(receiver,javaArgs);}catch(InvocationTargetException e){exception=e.getCause().getClass().getName();}
  }
  Map<String,String> oracleTypes=new TreeMap<>(types);Map<String,Object> oracleRoots=new TreeMap<>();
  for(int i=0;i<javaArgs.length;i++)oracleRoots.put(m.parameters.get(i).id,javaArgs[i]);
  if(exception.isEmpty()){oracleTypes.put("$outcome",m.valueType.keyword);oracleRoots.put("$outcome",expected);}
  Files.writeString(out.resolve("independent-java-post-graph.json"),ValueGraphJson.encode(ValueGraphCodec.fromRuntime(oracleTypes,oracleRoots)));
  PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(m,inputs);
  Map<String,Object> row=new LinkedHashMap<>();row.put("bindingId",m.id);row.put("lowering","SUPPORTED");row.put("independentJavaException",exception);row.put("domainPartial",outcome.partial);row.put("boundReason",outcome.boundReason);
  row.put("scope","UNCHANGED_REVIEWED_SOURCE;NO_PROFILE_GOAL_CREDIT");
  if(outcome.partial)row.put("verdict","PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON");
  else {
   if(!exception.equals(outcome.exception))throw new AssertionError("EXACT_EXCEPTION_MISMATCH");
   Map<String,Object> post=ValueGraphCodec.runtime(refs.postGraph(inputs,outcome));
   if(exception.isEmpty()) {
    if(m.valueType.reference()) {if(!Objects.deepEquals(expected,post.get("$outcome")))throw new AssertionError("REFERENCE_RESULT_MISMATCH");}
    else {long bits=expected instanceof Boolean?((Boolean)expected?1:0):expected instanceof Character?(Character)expected:((Number)expected).longValue();if(bits!=outcome.value.bits)throw new AssertionError("PRIMITIVE_RESULT_MISMATCH");}
   }
   for(int i=0;i<javaArgs.length;i++)if(parameterTypes[i].isArray() && !Objects.deepEquals(javaArgs[i],post.get(m.parameters.get(i).id)))throw new AssertionError("CALLER_MUTATION_MISMATCH");
   new JavaReplay().verify(m,new ConcolicExplorer.TestInput(inputs,outcome),source,out.resolve("original-replay"));
   BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(f.registry,f.index.methodSources.get(m.id),out.resolve("snapshot"),out.resolve("snapshot").resolve(project.relativize(source)),out.resolve("instrumented"),ControlFlowGraph.Coverage.BRANCH);
   new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(inputs,outcome),plan,out.resolve("instrumented-replay"),System.nanoTime()+60_000_000_000L);
   Files.writeString(out.resolve("post-graph.json"),ValueGraphJson.encode(refs.postGraph(inputs,outcome)));row.put("verdict","SCOPED_CONCRETE_ORACLE_REPLAYS_PASS");
  }
  Files.writeString(out.resolve("assessment.json"),RunReport.encode(row)+"\n");
 }
}
