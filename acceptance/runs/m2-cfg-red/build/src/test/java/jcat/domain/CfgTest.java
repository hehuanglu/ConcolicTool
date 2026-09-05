package jcat.domain;

import jcat.domain.PrimitiveIr.Method;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class CfgTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Method lower(String body) throws Exception {
        Path root=temp.newFolder().toPath(),src=root.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        assertTrue(parsed.index.usable());
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    @Test public void explicitGraphContractExists() throws Exception {Class.forName("jcat.domain.ControlFlowGraph");}
    @Test public void defaultInMiddleDoesNotStealMatchingCase() throws Exception {
        Method m=lower("int r=0;switch(x){case 1:r=1;break;default:r=4;case 2:r+=2;}return r;");
        assertEquals(2,PrimitiveExecution.run(m,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,2))).value.bits);
        assertEquals(6,PrimitiveExecution.run(m,Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,9))).value.bits);
    }
}
