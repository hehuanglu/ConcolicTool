package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** Java11 context/API review v1. Actual Java replay observes immutable caller inputs. */
@SuppressWarnings("deprecation")
public class WrapperMathTest {
 Path source,project,evidence;JdtFrontend.Result frontend;int ordinal;
 @Before public void prepare() throws Exception {
  evidence=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("wrapper-"+UUID.randomUUID());Files.createDirectory(evidence);
  project=evidence.resolve("project");source=project.resolve("src/main/java");Files.createDirectories(source);
  Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
  for(String file:List.of("M3WrapperMath","M3References"))Files.copy(root.resolve("acceptance/fixtures/"+file+".java"),source.resolve(file+".java"));
  frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));assertTrue(frontend.index.usable());
 }
 Method method(String name){String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));}
 Map<String,ModelValue> inputs(Method m,Object... args){Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();for(int i=0;i<args.length;i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,args[i]);}return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));}
 Outcome check(String name,Object expected,String exception,Object... args) throws Exception {
  Method m=method(name);Map<String,ModelValue> in=inputs(m,args);Outcome o=PrimitiveExecution.run(m,in);assertFalse(name,o.partial);assertEquals(name,exception,o.exception);
  if(exception.isEmpty()){
   if(m.valueType.reference())assertEquals(name,expected,ValueGraphCodec.runtime(new ReferenceInputs(m).postGraph(in,o)).get("$outcome"));
   else assertEquals(name,expected instanceof Boolean?((Boolean)expected?1:0):expected instanceof Character?(Character)expected:((Number)expected).longValue(),o.value.bits);
  }
  Path out=evidence.resolve(name+"-"+ordinal++);ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(in,o);
  new JavaReplay().verify(m,input,source,out);
  BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),out.resolve("instrumented"),ControlFlowGraph.Coverage.BRANCH);
  new JavaBranchReplay().verify(m,input,plan,out.resolve("branch"),System.nanoTime()+30_000_000_000L);return o;
 }
 @Test public void listTernaryRuntimeRedAndNull(){
  Method m=method("first");assertEquals(7,PrimitiveExecution.run(m,inputs(m,Arrays.asList(7,9))).value.bits);
  assertEquals(-1,PrimitiveExecution.run(m,inputs(m,List.of())).value.bits);
  assertEquals("java.lang.NullPointerException",PrimitiveExecution.run(m,inputs(m,Arrays.asList((Integer)null))).exception);
 }
 @Test public void listNullSourceMaterialization() throws Exception {
  check("first",null,"java.lang.NullPointerException",Arrays.asList((Integer)null));
  check("get",null,"java.lang.NullPointerException",Arrays.asList((Integer)null),0);
  check("first",7,"",Arrays.asList(7,9));check("get",null,"java.lang.IndexOutOfBoundsException",List.of(),0);
 }
 @Test public void wrapperBoundariesAndNull() throws Exception {
  for(int n:new int[]{Integer.MIN_VALUE,-129,-128,0,127,128,Integer.MAX_VALUE})check("integerRead",n,"",new Integer(n));
  for(boolean b:new boolean[]{false,true})check("booleanRead",b,"",new Boolean(b));
  for(char c:new char[]{0,'A',0xc190,0xd800,0xd83d,0xde00,0xffff})check("characterRead",c+1,"",new Character(c));
  for(String name:List.of("integerRead","booleanRead","characterRead"))check(name,null,"java.lang.NullPointerException",(Object)null);
 }
 @Test public void identityEqualsAliasRebindingAndReturnedInput() throws Exception {
  Integer a=new Integer(7),b=new Integer(7);Boolean x=new Boolean(true),y=new Boolean(true);Character c=new Character((char)0xffff),d=new Character((char)0xffff);
  Object[][] cases={{"integer",a,b},{"boolean",x,y},{"character",c,d}};
  for(Object[] row:cases){String p=(String)row[0];check(p+"Identity",true,"",row[1],row[1]);check(p+"Identity",false,"",row[1],row[2]);check(p+"Identity",true,"",null,null);check(p+"Equals",true,"",row[1],row[2]);check(p+"Equals",false,"",row[1],null);check(p+"Return",row[1],"",row[1]);check(p+"Return",null,"",(Object)null);check(p+"Equals",null,"java.lang.NullPointerException",null,row[1]);}
  check("rebind",b,"",a,b);check("wrongType",false,"",a,x);check("wrongChar",false,"",c,"x");check("wrongBool",false,"",x,new int[]{1});
 }
 @Test public void reviewedConversionsAndConditionalPromotion() throws Exception {
  check("integerContext",Integer.MIN_VALUE,"",Integer.MAX_VALUE);check("booleanContext",false,"",true);check("characterContext",65535,"",(char)65535);
  check("integerTernary",7,"",false,new Integer(7));check("integerTernary",0,"",true,null);check("integerTernary",null,"java.lang.NullPointerException",false,null);
  check("booleanTernary",false,"",false,new Boolean(false));check("booleanTernary",true,"",true,null);check("booleanTernary",null,"java.lang.NullPointerException",false,null);
  check("characterTernary",65535,"",false,new Character((char)65535));check("characterTernary",65,"",true,null);check("characterTernary",null,"java.lang.NullPointerException",false,null);
  check("referenceTernary",7,"",true,new Integer(7),null);check("unboxCast",-1,"",new Integer(65535));
  check("boxedReturn",7,"",7);check("boxedBooleanReturn",true,"",true);check("boxedCharacterReturn",(char)65,"",(char)65);
 }
 @Test public void apiFactoriesNarrowingAndComparison() throws Exception {
  check("factoryI",Integer.MIN_VALUE,"",Integer.MIN_VALUE);check("factoryB",false,"",false);check("factoryC",(char)65535,"",(char)65535);
  check("byteValue",(byte)-1,"",new Integer(65535));check("shortValue",(short)-1,"",new Integer(65535));check("longValue",(long)Integer.MIN_VALUE,"",new Integer(Integer.MIN_VALUE));
  check("compareI",-1,"",Integer.MIN_VALUE,Integer.MAX_VALUE);check("compareI",0,"",7,7);check("compareB",1,"",true,false);check("compareB",0,"",false,false);check("compareC",65535,"",(char)65535,(char)0);
 }
 @Test public void pinnedCacheAndGuardPolicy() throws Exception {
  for(int n:new int[]{-128,0,127})check("cacheI",true,"",n);for(boolean b:new boolean[]{false,true})check("cacheB",true,"",b);for(char c:new char[]{0,127})check("cacheC",true,"",c);
  for(Object[] row:new Object[][]{{"cacheI",-129},{"cacheI",128},{"cacheC",(char)128},{"boxedReturn",128},{"boxedCharacterReturn",(char)65535}}){Method m=method((String)row[0]);try{PrimitiveExecution.run(m,inputs(m,row[1]));fail("unproven identity accepted");}catch(IllegalArgumentException ex){assertTrue(ex.getMessage(),ex.getMessage().contains("IDENTITY"));}}
 }
 @Test public void orderAndNullConversionsBeforeLaterArguments() throws Exception {
  for(String name:List.of("argumentOrder","mixedOrder")){int[] state={0};check(name,null,"java.lang.NullPointerException",null,state);check(name,8,"",new Integer(7),new int[]{0});}
  check("ternaryOrder",null,"java.lang.NullPointerException",null,new int[]{0},false);check("ternaryOrder",1,"",null,new int[]{0},true);
  check("instanceOrder",null,"java.lang.NullPointerException",null,new int[]{0});check("instanceOrder",0,"",new Integer(7),new int[]{0});
  check("qualified",8,"",7,8);check("imported",15,"",7,8);
 }
 @Test public void mathBoundariesWrappingAndExactExceptions() throws Exception {
  for(String suffix:List.of("I","L")){
   boolean wide=suffix.equals("L");long lo=wide?Long.MIN_VALUE:Integer.MIN_VALUE,hi=wide?Long.MAX_VALUE:Integer.MAX_VALUE;
   Object min=wide?(Object)Long.valueOf(lo):Integer.valueOf((int)lo),max=wide?(Object)Long.valueOf(hi):Integer.valueOf((int)hi),one=wide?(Object)Long.valueOf(1):Integer.valueOf(1),zero=wide?(Object)Long.valueOf(0):Integer.valueOf(0),minus=wide?(Object)Long.valueOf(-1):Integer.valueOf(-1);
   check("abs"+suffix,min,"",min);check("abs"+suffix,1L,"",minus);check("min"+suffix,min,"",min,max);check("max"+suffix,max,"",min,max);check("min"+suffix,0L,"",zero,zero);
   check("add"+suffix,0L,"",one,minus);check("sub"+suffix,0L,"",max,max);check("mul"+suffix,hi,"",max,one);
   check("add"+suffix,null,"java.lang.ArithmeticException",max,one);check("sub"+suffix,null,"java.lang.ArithmeticException",min,one);check("mul"+suffix,null,"java.lang.ArithmeticException",min,minus);
  }
  check("ordinary",Integer.MIN_VALUE,"",Integer.MAX_VALUE,1);check("ordinaryL",-2L,"",Long.MAX_VALUE,2L);
 }
 @Test public void codecsInvalidModelsAndReplayCorruption() throws Exception {
  Integer a=new Integer(7),b=new Integer(7);Map<String,String> types=Map.of("a","java.lang.Integer","b","java.lang.Integer","c","java.lang.Integer","d","java.lang.Boolean","e","java.lang.Character");Map<String,Object> values=new TreeMap<>();values.put("a",a);values.put("b",b);values.put("c",a);values.put("d",new Boolean(false));values.put("e",new Character((char)65535));
  ValueGraph graph=ValueGraphCodec.fromRuntime(types,values);String json=ValueGraphJson.encode(graph);assertEquals(json,ValueGraphJson.encode(ValueGraphJson.decode(json)));Map<String,Object> decoded=ValueGraphCodec.runtime(graph);assertSame(decoded.get("a"),decoded.get("c"));assertNotSame(decoded.get("a"),decoded.get("b"));
  Files.writeString(evidence.resolve("wrapper-codec-graph.json"),json);ValueGraphCodec.Source emitted=ValueGraphCodec.source(graph);Files.writeString(evidence.resolve("wrapper-source-declarations.java.txt"),emitted.declarations);assertTrue(emitted.declarations.contains("new java.lang.Integer"));
  Method m=method("integerRead");Map<String,ModelValue> in=inputs(m,a);Outcome o=PrimitiveExecution.run(m,in);Outcome wrong=new Outcome(new Value(Sort.INT32,0,Terms.literal(Sort.INT32,0)),"",o.decisions,o.visited,o.cfgEdges);reject(m,in,wrong,"wrong-payload");
  in=inputs(m,(Object)null);o=PrimitiveExecution.run(m,in);reject(m,in,new Outcome(new Value(Sort.INT32,0,Terms.literal(Sort.INT32,0)),"",o.decisions,o.visited,o.cfgEdges),"null-default");reject(m,in,new Outcome(null,"java.lang.ArithmeticException",o.decisions,o.visited,o.cfgEdges),"wrong-exception");
  Map<String,ModelValue> invalid=new TreeMap<>(inputs(m,a));invalid.put(m.parameters.get(0).id,new ModelValue(Sort.REFERENCE,999));try{new ReferenceInputs(m).decode(invalid);fail();}catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("REFERENCE_ID_TYPE"));}
 }
 void reject(Method m,Map<String,ModelValue> in,Outcome o,String label)throws Exception{try{new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,o),source,evidence.resolve(label));fail("corrupt oracle accepted");}catch(java.io.IOException ex){assertTrue(ex.getMessage().contains("JAVA_REPLAY_FAILED"));}}
 @Test public void explicitUnsupportedDeclarationsSignaturesAndQualifiers(){for(String name:List.of("unsupportedParse","unsupportedString","unsupportedConstructor","unsupportedQualifier","receiverOrder","unsupportedDouble","unsupportedMixed","unsupportedIncrement","unsupportedObject")){try{method(name);fail(name+" accepted");}catch(IllegalArgumentException ex){assertFalse(ex.getMessage().isEmpty());}}}
 @Test public void remainingContextRuntimeReds() throws Exception {
  check("arrayContext",13,"",new Integer(1),new Character((char)6),new int[]{0,0});
  check("arrayContext",null,"java.lang.NullPointerException",null,new Character((char)6),new int[]{0,0});
  check("narrowConstant",65,"",new Object[]{});check("widened",65534,"",new Integer(-1),new Character((char)65535));
  check("boolControls",1,"",new Boolean(true));check("boolControls",null,"java.lang.NullPointerException",(Object)null);
  check("boolCondition",0,"",new Boolean(true),null);check("boolCondition",null,"java.lang.NullPointerException",null,new Integer(7));
  check("bothArgumentOrder",-1,"",new int[]{0});check("wrapperArgumentOrder",1,"",new Integer(7),new int[]{0});check("wrapperArgumentOrder",null,"java.lang.NullPointerException",null,new int[]{0});
  for(String name:List.of("unsupportedCustom","unsupportedCompound")){try{method(name);fail(name);}catch(IllegalArgumentException ex){assertFalse(ex.getMessage().isEmpty());}}
 }
 @Test public void corruptAliasesAndMalformedWrapperGraphsModels() throws Exception {
  Method m=method("integerReturn");Map<String,ModelValue> in=inputs(m,new Integer(7));Outcome o=PrimitiveExecution.run(m,in);
  SymbolicReference clone=new SymbolicReference(RefValue.of("java.lang.Integer",new ObjectId(ObjectId.Kind.BOXED,"clone")),ValueGraph.Node.boxed("java.lang.Integer",7),new BoxedRecord("java.lang.Integer",7,Terms.literal(Sort.INT32,7)),true);
  reject(m,in,new Outcome(new Value(-9,Terms.literal(Sort.INT32,-9),clone),"",o.decisions,o.visited,o.cfgEdges),"wrong-return-alias");
  ValueGraph g=new ReferenceInputs(m).preGraph(in);String json=ValueGraphJson.encode(g);
  for(String corrupt:List.of(json.replace("\"int\"","\"char\""),json.replace("\"7\"","\"2147483648\""))){try{ValueGraphJson.decode(corrupt);fail("invalid graph");}catch(IllegalArgumentException ex){assertFalse(ex.getMessage().isEmpty());}}
  for(Object[] row:new Object[][]{{"booleanRead",Sort.BOOL,2L},{"characterRead",Sort.CHAR16,65536L},{"integerRead",Sort.INT32,2147483648L}}){Method mm=method((String)row[0]);ReferenceInputs pool=new ReferenceInputs(mm);Map<String,ModelValue> values=new TreeMap<>(pool.seed());String payload=values.keySet().stream().filter(k->k.endsWith("/payload")).findFirst().get();values.put(payload,new ModelValue((Sort)row[1],(Long)row[2]));try{pool.decode(values);fail("invalid model");}catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("RANGE"));}}
  try{ValueGraphCodec.fromRuntime(Map.of("a","java.lang.Boolean"),Map.of("a",7));fail();}catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("TYPE"));}
  try{new ValueGraph(Map.of("a",ValueGraph.Value.ref("java.lang.Integer","missing")),Map.of());fail();}catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("REFERENCE"));}
 }
 @Test public void boxedBooleanAtomicControlTrace() throws Exception {
  Method m=method("branch");
  for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
   Path out=evidence.resolve("atomic-"+mode);Files.createDirectory(out);
   BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),out.resolve("instrumented"),mode);
   int index=0;
   for(Object[] args:new Object[][]{{new Integer(7),new Boolean(false),new Character('A')},{new Integer(7),new Boolean(true),new Character('A')},{null,new Boolean(true),new Character('A')},{new Integer(7),null,new Character('A')},{new Integer(7),new Boolean(true),null}}) {
    Map<String,ModelValue> in=inputs(m,args);Outcome o=PrimitiveExecution.run(m,ControlFlowGraph.build(m,mode),in);assertEquals("",o.exception);
    assertEquals(index==1?1:0,o.value.bits);ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(in,o);
    new JavaReplay().verify(m,input,source,out.resolve("original-"+index));
    new JavaBranchReplay().verify(m,input,plan,out.resolve("trace-"+index++),System.nanoTime()+30_000_000_000L);
   }
  }
 }
 @Test public void multiplyQueriesFindBothJavaOutcomesWithinBound() throws Exception {
  for(Sort sort:List.of(Sort.INT32,Sort.INT64))for(boolean normal:new boolean[]{false,true})
   try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
    Term predicate=Terms.op("exact:*",Sort.BOOL,Terms.variable(sort,"a"),Terms.variable(sort,"b"));
    Result r=solver.solve(List.of(normal?predicate:Terms.not(predicate)),5000);
    String label="multiply-"+sort+"-"+normal;
    Files.writeString(evidence.resolve(label+".smt2"),solver.constraintsEvidence());
    Files.writeString(evidence.resolve(label+"-model.txt"),solver.modelEvidence());
    Files.writeString(evidence.resolve(label+"-status.txt"),r.status+":"+r.diagnostic);
    assertEquals(label,Status.SAT,r.status);
    long a=r.values.get("a").bits,b=r.values.get("b").bits;boolean actual=true;
    try{if(sort==Sort.INT32)Math.multiplyExact((int)a,(int)b);else Math.multiplyExact(a,b);}
    catch(ArithmeticException expected){actual=false;}
    assertEquals(label,normal,actual);
   }
 }
 @Test public void exactPredicatesMatchPinnedJavaRuntime() throws Exception {
  int assertions=0;
  for(Sort sort:List.of(Sort.INT32,Sort.INT64)) {
   long min=sort==Sort.INT32?Integer.MIN_VALUE:Long.MIN_VALUE,max=sort==Sort.INT32?Integer.MAX_VALUE:Long.MAX_VALUE;
   long[] values={min,min+1,-1,0,1,max};
   try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
    for(String op:List.of("+","-","*"))for(long a:values)for(long b:values) {
     boolean actual=true;
     try {
      if(sort==Sort.INT32){if(op.equals("+"))Math.addExact((int)a,(int)b);else if(op.equals("-"))Math.subtractExact((int)a,(int)b);else Math.multiplyExact((int)a,(int)b);}
      else {if(op.equals("+"))Math.addExact(a,b);else if(op.equals("-"))Math.subtractExact(a,b);else Math.multiplyExact(a,b);}
     }catch(ArithmeticException expected){actual=false;}
     Term predicate=Terms.op("exact:"+op,Sort.BOOL,Terms.literal(sort,a),Terms.literal(sort,b));
     assertEquals(sort+op+a+","+b,Status.SAT,solver.solve(List.of(actual?predicate:Terms.not(predicate)),5000).status);
     assertEquals("wrong outcome must be UNSAT",Status.UNSAT,solver.solve(List.of(actual?Terms.not(predicate):predicate),5000).status);
     assertions++;
    }
   }
  }
  Files.writeString(evidence.resolve("exact-pinned-java-runtime-oracle.txt"),"ASSERTIONS="+assertions+";WRONG_OUTCOME_UNSAT="+assertions+"\n");
 }
 @Test public void solverRuntimeWitnesses() throws Exception {
  for(String name:List.of("integerTernary","booleanTernary","characterTernary","addI","addL","mulI","mulL","branch")){
   Method m=method(name);ControlFlowGraph cfg=ControlFlowGraph.build(m,ControlFlowGraph.Coverage.MCDC);
   try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))){
    ConcolicExplorer.Exploration e=new ConcolicExplorer().explore(m,cfg,solver,100,System.nanoTime()+60_000_000_000L,input->{new JavaReplay().verify(m,input,source,evidence.resolve(name+"-sat-"+ordinal++));});assertFalse(name,e.tests.isEmpty());
    Files.writeString(evidence.resolve(name+"-query.smt2"),solver.constraintsEvidence());Files.writeString(evidence.resolve(name+"-model.txt"),solver.modelEvidence());
   }
  }
 }
}
