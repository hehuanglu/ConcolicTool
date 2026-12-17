package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class IntegralArrayInitializerTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void typedInitializersReplay() throws Exception {
        Path project=temp.newFolder().toPath(),source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3IntegralArrayInitializers.java"),source.resolve("M3IntegralArrayInitializers.java"));
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
        Map<String,Long> cases=new LinkedHashMap<>();
        cases.put("bytes",-128L);cases.put("shorts",-32768L);cases.put("chars",65535L);cases.put("longs",Long.MIN_VALUE);
        for(Map.Entry<String,Long> item:cases.entrySet()) {
            String name=item.getKey();
            String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
            Method m=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
            Outcome out=PrimitiveExecution.run(m,Map.of());
            assertEquals(name,"",out.exception);
            assertEquals(name,item.getValue().longValue(),out.value.bits);
            assertTrue(name,out.value.term.toString().contains("array-select"));
            assertTrue(name,out.value.term.toString().contains("array-store"));
            new JavaReplay().verify(m,new ConcolicExplorer.TestInput(Map.of(),out),source,
                temp.newFolder().toPath().resolve("replay"));
        }
    }
}
