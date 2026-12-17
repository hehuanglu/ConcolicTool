package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import jcat.codec.ValueGraphCodec;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class StringObjectArgumentTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path source,project;
    private JdtFrontend.Result frontend;
    @Before public void prepare() throws Exception {
        project=temp.newFolder().toPath();source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3StringObjectArg.java"),source.resolve("M3StringObjectArg.java"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }
    private void check(String name,String exception,Object... arguments) throws Exception {
        String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
        Method m=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
        Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();
        for(int i=0;i<m.parameters.size();i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,arguments[i]);}
        Map<String,ModelValue> in=new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));
        Outcome out=PrimitiveExecution.run(m,in);
        assertEquals(exception,out.exception);
        if(exception.isEmpty())assertEquals(0,out.value.bits);
        new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,out),source,temp.newFolder().toPath().resolve("replay"));
    }
    @Test public void equalsObjectRejectsOtherKindAndHandlesNull() throws Exception {
        check("equalsArray","","x",new int[]{120});
        check("equalsArray","","",new int[0]);
        check("equalsArray","java.lang.NullPointerException",null,new int[]{1});
        check("equalsNull","","x");
    }
}
