package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.codec.ValueGraphCodec;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** Backend contract test that also compiles against the saved vector implementation. */
public class StringSequenceContractTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void fourMethodsUseSequenceContent() throws Exception {
        Path project=temp.newFolder().toPath(),source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3References.java"),source.resolve("M3References.java"));
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
        Map<String,Object[]> cases=new LinkedHashMap<>();
        cases.put("basic",new Object[]{"Abc"});
        cases.put("charAt",new Object[]{"Abc",0});
        cases.put("slice",new Object[]{"Abc",1,3});
        cases.put("equalsText",new Object[]{"Abc",new String("Abc")});
        for(Map.Entry<String,Object[]> item:cases.entrySet()) {
            String name=item.getKey();
            String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
            Method m=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
            Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();
            for(int i=0;i<m.parameters.size();i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,item.getValue()[i]);}
            Map<String,ModelValue> input=new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));
            Outcome out=PrimitiveExecution.run(m,input);
            assertEquals(name,"",out.exception);
            String terms=name.equals("slice")?out.value.reference.length.toString():
                out.value.term.toString()+out.decisions.toString();
            assertTrue(name+": "+terms,terms.contains("seq-"));
        }
    }
}
