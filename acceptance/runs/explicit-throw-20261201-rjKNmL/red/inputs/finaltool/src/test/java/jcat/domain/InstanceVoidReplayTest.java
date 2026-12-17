package jcat.domain;

import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.SolverContract.*;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.driver.JavaReplay;
import jcat.frontend.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class InstanceVoidReplayTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private static final String SOURCE="package demo; public class Sample { " +
        "public int instance(int x) { return x < 0 ? -x : x + 1; } " +
        "public void instanceVoid(int x) { if (x < 0) return; int y=x+1; } " +
        "public static void staticVoid(int x) { if (x == 0) return; int y=x+1; } " +
        "public int field() { return this.value; } private int value=7; }";
    private Method lower(JdtFrontend.Result parsed,String name) {
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
        return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    @Test public void instanceAndVoidMethodsReplayAgainstOriginalJava() throws Exception {
        Path root=temp.newFolder().toPath(),src=root.resolve("src/main/java/demo");Files.createDirectories(src);
        Files.writeString(src.resolve("Sample.java"),SOURCE);
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(root.resolve("src/main/java")),List.of()),root.resolve("snapshot"));
        assertTrue(parsed.index.diagnostics.toString(),parsed.index.usable());
        for(String name:List.of("instance","instanceVoid","staticVoid")) {
            Method method=lower(parsed,name);
            assertEquals(name.equals("staticVoid"),method.isStatic);
            assertEquals(!name.equals("instance"),method.isVoid);
            for(int x:List.of(-3,0,2)) {
                Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
                Outcome outcome=PrimitiveExecution.run(method,values);
                assertEquals("",outcome.exception);
                if(method.isVoid)assertNull(outcome.value);
                else assertEquals(x<0?-x:x+1,outcome.value.bits);
                Path out=root.resolve(name+"-"+x);
                new JavaReplay().verify(method,new TestInput(values,outcome),root.resolve("snapshot/src/main/java"),out);
                assertEquals("JAVA_TARGET_EXECUTED\n",Files.readString(out.resolve("replay-stdout.txt")));
                assertTrue(Long.parseLong(Files.readString(out.resolve("target-time-nanos.txt")).trim())>=0);
                String driver=Files.readString(out.resolve("JcatReplay.java"));
                if(!method.isStatic)assertTrue(driver.contains("new demo.Sample()"));
            }
        }
        try {lower(parsed,"field");fail("instance field read must stay unsupported");}
        catch(IllegalArgumentException expected) {assertTrue(expected.getMessage().startsWith("UNSUPPORTED_M2"));}
    }
}
