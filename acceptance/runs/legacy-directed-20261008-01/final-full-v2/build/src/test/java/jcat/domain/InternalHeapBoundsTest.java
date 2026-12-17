package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import static org.junit.Assert.*;
import java.nio.file.*;
import java.util.*;

/** Extra sources are independent test controls, not additions to data scope. */
public class InternalHeapBoundsTest {
 private Path base,source;private JdtFrontend.Result parsed;
 @Before public void setup() throws Exception {
  base=Paths.get(System.getProperty("jcat.checkpoint.evidence")).resolve("heap-bound-"+UUID.randomUUID());source=base.resolve("project/src");Files.createDirectories(source);
  Files.writeString(source.resolve("HeapBoundControl.java"),"public class HeapBoundControl {"+
   "public static int[] returned(int n){int[] a=new int[n];int[] b=a;b[n-1]=17;return a;}"+
   "public static byte[] narrow(){byte[] a=new byte[128];a[127]=(byte)257;return a;}"+
   "public static int two(int n,int m){int[] a=new int[n];int[] b=new int[m];return a.length+b.length;}"+
   "public static int order(int[] side,int n){int[] a=new int[n+side[0]++];return a.length;}"+
   "public static int init(int[] side){int[] a=new int[]{side[0]++,1};return a.length;}"+
   "public static int untouched(int n){int[] a=new int[n];return a.length;}"+"}");
  parsed=new JdtFrontend().parse(new ProjectEnvironment(base.resolve("project"),List.of(source),List.of()),base.resolve("snapshot"));assertTrue(parsed.index.usable());
 }
 private Method method(String name,long cells,int count) {
  String id=parsed.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
  Method m=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
  return new Method(m.id,m.owner,m.name,m.packageName,m.isStatic,m.isVoid,m.valueType,m.parameters,m.body,new ExecutionBounds("TEST_ONLY_HEAP_BUDGET",128,cells,count,Map.of()));
 }
 private Map<String,ModelValue> input(Method m,Object... args) {
  Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();for(int i=0;i<args.length;i++){types.put(m.parameters.get(i).id,m.parameters.get(i).valueType.keyword);roots.put(m.parameters.get(i).id,args[i]);}
  return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,roots));
 }
 private void invalid(Runnable action){try{action.run();fail("invalid input accepted");}catch(IllegalArgumentException expected){}}
 @Test public void post128RoundTripKeepsAliasAndNarrowingAndCannotBecomeInput() throws Exception {
  Method m=method("returned",128,1);Map<String,ModelValue> in=input(m,128);Outcome o=PrimitiveExecution.run(m,in);assertFalse(o.partial);
  ValueGraph post=new ReferenceInputs(m).postGraph(in,o);String json=ValueGraphJson.encode(post);
  invalid(()->ValueGraphJson.decode(json));assertEquals(json,ValueGraphJson.encode(ValueGraphJson.decode(json,ValueGraph.Purpose.POST_STATE)));
  int[] result=(int[])ValueGraphCodec.runtime(post).get("$outcome");assertEquals(128,result.length);assertEquals(17,result[127]);
  invalid(()->ValueGraphCodec.fromRuntime(Map.of("x","int[]"),Map.of("x",new int[9])));
  ValueGraph heap=ValueGraphCodec.fromRuntime(Map.of("x","int[]","y","int[]"),Map.of("x",result,"y",result),ValueGraph.Purpose.POST_STATE);
  assertEquals(1,heap.nodes.size());Map<String,Object> runtime=ValueGraphCodec.runtime(heap);assertSame(runtime.get("x"),runtime.get("y"));
  invalid(()->new ValueGraph(heap.roots,heap.nodes));assertTrue(ValueGraphCodec.source(heap).declarations.contains("17"));
  ValueGraphCodec.Source emitted=ValueGraphCodec.source(heap);Path emission=base.resolve("Emission.java");
  Files.writeString(emission,"public class Emission {public static void main(String[] a){"+emitted.declarations+
    "if("+emitted.roots.get("x")+"!="+emitted.roots.get("y")+" || "+emitted.roots.get("x")+".length!=128 || "+emitted.roots.get("y")+"[127]!=17)throw new AssertionError();System.out.println(\"SOURCE128_ALIAS_CONTENT_PASS\");}}");
  Path classes=base.resolve("emission-classes");Files.createDirectory(classes);
  Process compiler=new ProcessBuilder("javac","--release","11","-proc:none","-d",classes.toString(),emission.toString()).redirectOutput(base.resolve("emission-compile.out").toFile()).redirectError(base.resolve("emission-compile.err").toFile()).start();assertEquals(0,compiler.waitFor());
  Process execution=new ProcessBuilder("java","-cp",classes.toString(),"Emission").redirectOutput(base.resolve("emission-run.out").toFile()).redirectError(base.resolve("emission-run.err").toFile()).start();assertEquals(0,execution.waitFor());
  assertEquals("SOURCE128_ALIAS_CONTENT_PASS",Files.readString(base.resolve("emission-run.out")).trim());
  new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,o),source,base.resolve("original-return128"));
  Method b=method("narrow",128,1);Outcome bo=PrimitiveExecution.run(b,input(b));assertEquals(1,((byte[])ValueGraphCodec.runtime(new ReferenceInputs(b).postGraph(input(b),bo)).get("$outcome"))[127]);
  new JavaReplay().verify(b,new ConcolicExplorer.TestInput(input(b),bo),source,base.resolve("original-byte128"));
  Outcome again=PrimitiveExecution.run(m,in);assertFalse(again.partial);assertEquals(json,ValueGraphJson.encode(new ReferenceInputs(m).postGraph(in,again)));
 }
 @Test public void budgetsArePartialWithNoFabricatedExceptionOrPostState() throws Exception {
  for(int[] sizes:new int[][]{{129,0},{64,65},{0,0}}){Method m=method("two",128,sizes[0]==0?1:2);Outcome o=PrimitiveExecution.run(m,input(m,sizes[0],sizes[1]));
   assertTrue(o.partial);assertEquals("INTERNAL_HEAP_BOUND",o.boundReason);assertEquals("",o.exception);assertNull(o.value);assertTrue(o.boundDetails.containsKey("requestedLength"));invalid(()->new ReferenceInputs(m).postGraph(input(m,sizes[0],sizes[1]),o));}
  Method m=method("returned",128,1);Outcome negative=PrimitiveExecution.run(m,input(m,-1));assertFalse(negative.partial);assertEquals("java.lang.NegativeArraySizeException",negative.exception);
  new JavaReplay().verify(m,new ConcolicExplorer.TestInput(input(m,-1),negative),source,base.resolve("negative-size"));
 }
 @Test public void allocationLengthAndCumulativeGuardRemainSymbolic() throws Exception {
  Method m=method("two",128,2);Map<String,ModelValue> in=input(m,63,64);Outcome o=PrimitiveExecution.run(m,in);assertFalse(o.partial);
  List<Term> terms=new ArrayList<>(new ReferenceInputs(m).constraints());for(Decision d:o.decisions)terms.add(d.constraint());
  for(int i=0;i<2;i++)terms.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(i).id),Terms.literal(Sort.INT32,64)));
  try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {Result r=solver.solve(terms,5000);assertEquals(r.diagnostic,Status.SAT,r.status);Outcome changed=PrimitiveExecution.run(m,new ReferenceInputs(m).decode(r.values));assertFalse(changed.partial);assertEquals(128,changed.value.bits);
   new JavaReplay().verify(m,new ConcolicExplorer.TestInput(new ReferenceInputs(m).decode(r.values),changed),source,base.resolve("sat-total128"));}
 }
 @Test public void negativeSizeEvaluationAndNeighborPolicyStayExact() throws Exception {
  Method m=method("order",128,1);Map<String,ModelValue> in=input(m,new int[]{0},-1);Outcome o=PrimitiveExecution.run(m,in);assertEquals("java.lang.NegativeArraySizeException",o.exception);
  assertEquals(1,((int[])ValueGraphCodec.runtime(new ReferenceInputs(m).postGraph(in,o)).get(m.parameters.get(0).id))[0]);
  new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,o),source,base.resolve("negative-size-order"));
  Method init=method("init",1,1);Map<String,ModelValue> initIn=input(init,new int[]{0});Outcome partial=PrimitiveExecution.run(init,initIn);assertTrue(partial.partial);assertEquals(0,partial.heapNodes.values().iterator().next().elements.get(0).bits);
  assertSame(ExecutionBounds.DEFAULT,ExecutionBounds.reviewed("Lprob_0242;.isAnagram(Ljava/lang/String;Ljava/lang/String;)Z","0".repeat(64)));
  String id=parsed.index.methods.values().stream().filter(x->x.name.equals("untouched")).findFirst().get().bindingId;Method neighbor=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
  Outcome bound=PrimitiveExecution.run(neighbor,input(neighbor,9));assertTrue(bound.partial);assertEquals("CONTAINER_BOUND",bound.boundReason);
 }
}
