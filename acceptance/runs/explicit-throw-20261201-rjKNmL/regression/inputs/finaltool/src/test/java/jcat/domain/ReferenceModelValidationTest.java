package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.Rule;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;
public class ReferenceModelValidationTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Method method() throws Exception {
        Path p=temp.newFolder().toPath(),s=p.resolve("src/main/java");Files.createDirectories(s);Files.writeString(s.resolve("ModelFixture.java"),"class ModelFixture {static int f(byte[] a,boolean b){return a[0];}}");
        JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(p,List.of(s),List.of()),p.resolve("snapshot"));String id=f.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;return new PrimitiveLowerer(f.registry).lower(f.index.methodSources.get(id));
    }
    private void invalid(Runnable action) {try {action.run();fail("corrupt model accepted");}catch(IllegalArgumentException expected){assertFalse(expected.getMessage().isEmpty());}}
    @Test public void wrongReferenceCarrierAndInvalidUnusedPoolAreRejected() throws Exception {
        Method m=method();ReferenceInputs p=new ReferenceInputs(m);Map<String,ModelValue> in=new TreeMap<>(p.seed());String id=m.parameters.get(0).id;
        in.put(id,new ModelValue(Sort.BOOL,1));invalid(()->p.decode(in));
        in.put(id,new ModelValue(Sort.REFERENCE,0));in.put(m.id+"/reference-pool/1/length",new ModelValue(Sort.INT32,9));invalid(()->p.decode(in));
        in.put(m.id+"/reference-pool/1/length",new ModelValue(Sort.INT32,0));in.put(m.id+"/reference-pool/1/element/0",new ModelValue(Sort.INT32,128));invalid(()->p.decode(in));
        in.put(m.id+"/reference-pool/1/element/0",new ModelValue(Sort.INT32,0));in.put(m.parameters.get(1).id,new ModelValue(Sort.BOOL,2));invalid(()->p.decode(in));
    }
}
