package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.frontend.*;
import org.junit.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class ReplayPostStateTest {
    private Path project,source,evidence;private JdtFrontend.Result frontend;private int ordinal;
    @Before public void prepare() throws Exception {
        evidence=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("replay-state-"+UUID.randomUUID());
        Files.createDirectory(evidence);project=evidence.resolve("project");source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3ReplayState.java"),source.resolve("M3ReplayState.java"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));assertTrue(frontend.index.usable());
    }
    private Method method(String name) {String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));}
    private Map<String,ModelValue> inputs(Method m,Object... args) {Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();for(int i=0;i<args.length;i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,args[i]);}return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));}
    private Path replay(Method m,Map<String,ModelValue> in,Outcome out) throws Exception {Path p=evidence.resolve("original-"+ordinal++);new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,p);return p;}
    private Outcome corrupt(Outcome o,Value v,Map<String,ValueGraph.Node> heap) {return new Outcome(v,o.exception,o.decisions,o.visited,o.cfgEdges,false,"",heap);}
    private void rejected(Method m,Map<String,ModelValue> in,Outcome out) throws Exception {try {replay(m,in,out);fail("corrupted post-state/alias accepted");}catch(java.io.IOException expected){assertTrue(expected.getMessage(),expected.getMessage().contains("JAVA_REPLAY_FAILED"));}}
    private Map<String,ValueGraph.Node> wrongHeap(Outcome o) {Map<String,ValueGraph.Node> h=new TreeMap<>(o.heapNodes);h.replaceAll((id,node)->node.type.equals("int[]")?ValueGraph.Node.array(JavaPrimitive.INT,List.of(ValueGraph.Value.primitive(JavaPrimitive.INT,9))):node);return h;}
    @Test public void startsAtImmutableInputAndFinishesAtMutatedState() throws Exception {Method m=method("mutate");Map<String,ModelValue> in=inputs(m,new int[]{1});Outcome o=PrimitiveExecution.run(m,in);assertEquals(1,o.value.bits);assertEquals(2,o.heapNodes.values().iterator().next().elements.get(0).bits);replay(m,in,o);}
    @Test public void aliasAndDistinctNonIdempotentMutation() throws Exception {Method m=method("alias");int[] same={1};for(Object[] args:List.of(new Object[]{same,same},new Object[]{new int[]{1},new int[]{4}})){Map<String,ModelValue> in=inputs(m,args);Outcome o=PrimitiveExecution.run(m,in);replay(m,in,o);}}
    @Test public void missingAndWrongMutationAreRejected() throws Exception {Method m=method("mutationOnly");Map<String,ModelValue> in=inputs(m,new int[]{1});Outcome o=PrimitiveExecution.run(m,in);rejected(m,in,corrupt(o,o.value,Map.of()));rejected(m,in,corrupt(o,o.value,wrongHeap(o)));}
    @Test public void capturesAndChecksMutationBeforeException() throws Exception {Method m=method("exception");Map<String,ModelValue> in=inputs(m,new int[]{1});Outcome o=PrimitiveExecution.run(m,in);assertEquals("java.lang.ArithmeticException",o.exception);replay(m,in,o);rejected(m,in,corrupt(o,null,wrongHeap(o)));}
    @Test public void returnedInputMustAliasAndCopiedReturnMustBeDistinct() throws Exception {
        Method m=method("identity");Map<String,ModelValue> in=inputs(m,new int[]{1});Outcome o=PrimitiveExecution.run(m,in);replay(m,in,o);
        SymbolicReference r=o.value.reference;SymbolicReference copy=new SymbolicReference("corrupt-copy",r.type,r.node,r.length,r.elements,r.nullElements,true,r.arrayContent);
        rejected(m,in,corrupt(o,new Value(-999,Terms.literal(Sort.INT32,-999),copy),o.heapNodes));
        m=method("copy");in=inputs(m,new int[]{1});o=PrimitiveExecution.run(m,in);replay(m,in,o);
        SymbolicReference input=new ReferenceInputs(m).reference(m.parameters.get(0),in);
        rejected(m,in,corrupt(o,new Value(1,Terms.literal(Sort.INT32,1),input),o.heapNodes));
    }
    @Test public void voidAndRebindingPreserveOriginalParameterRoots() throws Exception {for(String name:List.of("voidMutation","rebind")){Method m=method(name);Map<String,ModelValue> in=inputs(m,new int[]{1});replay(m,in,PrimitiveExecution.run(m,in));}}
    @Test public void instrumentedReplaySharesPostStateContract() throws Exception {Method m=method("mutate");Map<String,ModelValue> in=inputs(m,new int[]{1});Outcome o=PrimitiveExecution.run(m,in);BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(m.id),project.resolve("snapshot"),project.resolve("snapshot/src/main/java"),evidence.resolve("instrumented"),ControlFlowGraph.Coverage.BRANCH);new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(in,o),plan,evidence.resolve("branch"),System.nanoTime()+30_000_000_000L);}
}
