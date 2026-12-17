package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.codec.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import java.nio.file.*;
import java.net.URLClassLoader;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import static org.junit.Assert.*;

/** Unchanged Java11 bytecode oracle is independent of lowering/execution/SMT. */
public class NlContextOperationsTest {
 private Path base,source;private JdtFrontend.Result parsed;private Class<?> oracle;
 @Before public void prepare() throws Exception {
  base=Paths.get(System.getProperty("jcat.checkpoint.evidence")).resolve("nl-context-"+UUID.randomUUID());
  source=base.resolve("project/src");Files.createDirectories(source);
  Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
  Files.copy(root.resolve("acceptance/fixtures/NlContexts.java"),source.resolve("NlContexts.java"));
  parsed=new JdtFrontend().parse(new ProjectEnvironment(base.resolve("project"),List.of(source),List.of()),base.resolve("snapshot"));
  assertTrue(parsed.index.usable());Path classes=base.resolve("oracle-classes");Files.createDirectories(classes);
  List<String> argv=List.of("javac","--release","11","-proc:none","-d",classes.toString(),source.resolve("NlContexts.java").toString());
  long start=System.nanoTime();Process p=new ProcessBuilder(argv).redirectOutput(base.resolve("oracle-stdout.txt").toFile()).redirectError(base.resolve("oracle-stderr.txt").toFile()).start();
  int code=p.waitFor();Files.writeString(base.resolve("oracle-compile-receipt.txt"),argv+"\nexit="+code+"\nseconds="+(System.nanoTime()-start)/1e9+"\njava="+System.getProperty("java.version"));
  assertEquals(Files.readString(base.resolve("oracle-stderr.txt")),0,code);
  oracle=new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()},null).loadClass("NlContexts");
 }
 private Method method(String name) {
  String id=parsed.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
  return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
 }
 private Map<String,ModelValue> inputs(Method m,Object... args) {
  Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
  for(int i=0;i<args.length;i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);roots.put(p.id,args[i]);}
  return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,roots));
 }
 private Outcome check(String name,boolean replay,Object... args) throws Exception {
  Method m=method(name);Map<String,ModelValue> in=inputs(m,args);ReferenceInputs refs=new ReferenceInputs(m);
  Map<String,Object> actual=ValueGraphCodec.runtime(refs.preGraph(in));Object[] javaArgs=new Object[args.length];
  for(int i=0;i<args.length;i++)javaArgs[i]=m.parameters.get(i).valueType.reference()?actual.get(m.parameters.get(i).id):args[i];
  Object expected=null;String exception="";
  try {expected=Arrays.stream(oracle.getMethods()).filter(x->x.getName().equals(name)).findFirst().get().invoke(null,javaArgs);}
  catch(InvocationTargetException e){exception=e.getCause().getClass().getName();}
  Outcome out=PrimitiveExecution.run(m,in);assertFalse("unexpected bound: "+name,out.partial);assertEquals(name,exception,out.exception);
  Map<String,Object> post=ValueGraphCodec.runtime(refs.postGraph(in,out));
  if(exception.isEmpty()) {
   if(m.valueType.reference())assertEquals(name,expected,post.get("$outcome"));
   else assertEquals(name,expected instanceof Boolean?((Boolean)expected?1:0):expected instanceof Character?(Character)expected:((Number)expected).longValue(),out.value.bits);
  }
  for(int i=0;i<args.length;i++)if(args[i]!=null && args[i].getClass().isArray())
   assertTrue(name+" post mutation",Objects.deepEquals(javaArgs[i],post.get(m.parameters.get(i).id)));
  Files.writeString(base.resolve("observation-"+UUID.randomUUID()+".txt"),name+"\nexpected="+String.valueOf(expected).chars().mapToObj(x->String.format("%04x",x)).collect(java.util.stream.Collectors.joining())+"\nexception="+exception+"\npostGraph="+ValueGraphJson.encode(refs.postGraph(in,out)));
  if(replay) {
   new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,base.resolve("original-"+UUID.randomUUID()));
   ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.BRANCH);
   BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(m.id),base.resolve("snapshot"),base.resolve("snapshot/src"),base.resolve("instrumented-"+UUID.randomUUID()),cfg.coverage);
   new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(in,out),plan,base.resolve("branch-"+UUID.randomUUID()),System.nanoTime()+60_000_000_000L);
  }
  return out;
 }
 @Test public void integralLvaluesHaveIndependentReturnExceptionAndMutationOracle() throws Exception {
  check("compound",true,new int[]{3},0,7);check("oldBeforeRhs",false,new int[]{3});
  check("controlled",true,new int[]{3},new int[]{9},true);check("controlled",false,null,new int[]{9},true);check("controlled",false,new int[]{3},new int[]{9},false);
  check("rebind",false,new int[]{3},new int[]{7});check("indexOnce",true,new int[]{4,8},new int[]{0});
  check("baseOnce",false,new int[]{4},new int[]{8},new int[]{0});
  check("prefix",false,new int[]{Integer.MAX_VALUE},0);check("postfix",false,new int[]{Integer.MIN_VALUE},0);
  check("divide",true,null,new int[]{4},0,0);check("divide",false,new int[0],new int[]{4},0,0);
  check("divide",false,new int[]{8},new int[]{0},0,1);check("divide",false,new int[]{8},new int[]{4},0,0);
  check("simple",false,null,new int[]{4},0,0);check("simple",false,null,new int[]{4},0,1);
  check("indexFault",false,null,0);check("compound",false,new int[]{1},-1,4);
  check("byteAdd",false,new byte[]{127},257L);check("shortMul",false,new short[]{32767},2);
  check("charPre",false,new char[]{'\uffff'});check("longPost",false,new long[]{Long.MAX_VALUE});
  check("shifts",false,new byte[]{-3},33L);check("operators",false,new int[]{-67},3);
  int[] same={5};check("alias",false,same,same,7);check("alias",false,new int[]{5},new int[]{5},7);
 }
 @Test public void boundedConcatHasIndependentUtf16NullOrderAndIdentityOracle() throws Exception {
  for(char c:new char[]{0,'Q','\ud800','\udfff','\uffff'})check("chars",false,"x",c);
  check("chars",true,null,'!');
  for(int x:new int[]{0,1,-1,9,10,-12,100,Integer.MIN_VALUE,Integer.MAX_VALUE})check("ints",false,"x",x);
  check("plusAssign",true,"",'\ud800',-12);check("order",true,null,new int[]{7});
  check("controlledString",true,"a",true);check("controlledString",false,"a",false);
  check("compoundString",false,"a");check("numericFirst",false,1,2,"x");check("charArithmetic",false,'a','b',"x");
  check("nullLiteral",false,"x");check("identity",false,"a",'b');check("constant",false);
  Method m=method("chars");Outcome bound=PrimitiveExecution.run(m,inputs(m,"0123456789abcdef",'x'));
  assertTrue(bound.partial);assertEquals("STRING_BOUND",bound.boundReason);
 }
 @Test public void symbolicDependenciesAreNotConcreteSeedConstants() throws Exception {
  Path nativePath=Paths.get(System.getProperty("jcat.native"));
  for(String name:List.of("charGoal","intGoal","nullGoal","alias")) {
   Method m=method(name);Object[] args=name.equals("charGoal")?new Object[]{'Q'}:name.equals("intGoal")?new Object[]{-12}:name.equals("nullGoal")?new Object[]{null}:new Object[]{new int[]{5},new int[]{5},7};
   Map<String,ModelValue> in=inputs(m,args);Outcome out=PrimitiveExecution.run(m,in);
   List<Term> terms=new ArrayList<>(new ReferenceInputs(m).constraints());
   for(Decision d:out.decisions)terms.add(d.constraint());
   // Pin a fresh input differing from the seed: a frozen concat or stale store must fail.
   Parameter p=m.parameters.get(0);
   if(name.equals("charGoal") || name.equals("intGoal")) {
    terms.add(Terms.op("==",Sort.BOOL,Terms.variable(p.sort,p.id),Terms.literal(p.sort,name.equals("charGoal")?'R':-13)));
    // Remove boolean-value decisions; they would constrain the deliberately changed result.
    terms.removeIf(t->t.toString().equals(out.value.term.toString()));terms.add(Terms.not(out.value.term));
   }
   try(Z3Solver solver=new Z3Solver(nativePath)) {
    Result result=solver.solve(terms,5000);assertEquals(name+": "+result.diagnostic,Status.SAT,result.status);
    Map<String,ModelValue> decodedInputs=new ReferenceInputs(m).decode(result.values);Outcome decoded=PrimitiveExecution.run(m,decodedInputs);assertEquals(name, name.equals("nullGoal")?1:0,decoded.value.bits);
    new JavaReplay().verify(m,new ConcolicExplorer.TestInput(decodedInputs,decoded),source,base.resolve("decoded-"+name));
    Files.writeString(base.resolve(name+".smt"),solver.constraintsEvidence());Files.writeString(base.resolve(name+".model"),solver.modelEvidence());
   }
  }
 }
 @Test public void decimalEncodingMatchesIndependentJava11AtSignedBoundaries() throws Exception {
  Method m=method("ints");
  for(int x:new int[]{Integer.MIN_VALUE,-1000000000,-100,-10,-1,0,9,10,99,100,1000000000,Integer.MAX_VALUE}) {
   Map<String,ModelValue> in=inputs(m,"x",x);Outcome out=PrimitiveExecution.run(m,in);
   String expected=(String)oracle.getMethod("ints",String.class,int.class).invoke(null,"x",x);
   List<Term> terms=new ArrayList<>(new ReferenceInputs(m).constraints());
   for(Map.Entry<String,ModelValue> e:in.entrySet()) {
    ModelValue v=e.getValue();Sort sort=v.sort==Sort.REFERENCE?Sort.INT32:v.sort;
    Term literal=sort==Sort.STRING_SEQ?StringTerm.literal(v.text).term:Terms.literal(sort,v.bits);
    terms.add(Terms.op("==",Sort.BOOL,Terms.variable(sort,e.getKey()),literal));
   }
   terms.add(Terms.not(out.value.reference.stringContent.equal(StringTerm.literal(expected))));
   try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
    Result result=solver.solve(terms,5000);assertEquals(x+": "+result.diagnostic,Status.UNSAT,result.status);
    Files.writeString(base.resolve("decimal-"+x+".smt"),solver.constraintsEvidence());
   }
  }
 }
 @Test public void originalReplayRejectsWrongUpdateResult() throws Exception {
  Method m=method("compound");Map<String,ModelValue> in=inputs(m,new int[]{3},0,7);Outcome out=PrimitiveExecution.run(m,in);
  Outcome wrong=new Outcome(new Value(Sort.INT32,3,Terms.literal(Sort.INT32,3)),"",out.decisions,out.visited,out.cfgEdges,false,"",out.heapNodes);
  try {new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,wrong),source,base.resolve("wrong"));fail("stale result accepted");}
  catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
 }
}
