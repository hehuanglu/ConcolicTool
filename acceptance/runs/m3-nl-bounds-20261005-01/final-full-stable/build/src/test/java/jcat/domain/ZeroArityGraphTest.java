package jcat.domain;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import jcat.codec.*;
import jcat.domain.PrimitiveIr.Method;
import org.junit.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;
public class ZeroArityGraphTest {
 @Test public void zeroArgumentReferenceReturnHasEmptyPreGraphAndTypedPostGraph() throws Exception {
  Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
  Path out=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("zero-arity-"+UUID.randomUUID());Files.createDirectory(out);
  Path source=out.resolve("project/src/main/java");Files.createDirectories(source);Files.copy(root.resolve("acceptance/fixtures/M3ZeroArity.java"),source.resolve("M3ZeroArity.java"));
  JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(out.resolve("project"),List.of(source),List.of()),out.resolve("snapshot"));assertTrue(f.index.usable());
  for(String name:List.of("array","text","emptyText")) {
   String id=f.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;Method m=new PrimitiveLowerer(f.registry).lower(f.index.methodSources.get(id));
   ReferenceInputs inputs=new ReferenceInputs(m);ValueGraph pre=inputs.preGraph(Map.of());assertTrue(pre.roots.isEmpty());assertTrue(pre.nodes.isEmpty());
   assertEquals(ValueGraphJson.encode(pre),ValueGraphJson.encode(ValueGraphJson.decode(ValueGraphJson.encode(pre))));assertTrue(ValueGraphCodec.runtime(pre).isEmpty());
   PrimitiveExecution.Outcome o=PrimitiveExecution.run(m,Map.of());assertFalse(o.partial);assertEquals("",o.exception);assertEquals(1,inputs.postGraph(Map.of(),o).roots.size());
   new JavaReplay().verify(m,new ConcolicExplorer.TestInput(Map.of(),o),source,out.resolve("replay-"+name));
  }
 }
}
