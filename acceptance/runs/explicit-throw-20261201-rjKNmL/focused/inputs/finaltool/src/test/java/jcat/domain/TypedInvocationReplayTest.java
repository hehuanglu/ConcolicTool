package jcat.domain;

import jcat.driver.JavaReplay;

import jcat.domain.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import org.junit.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class TypedInvocationReplayTest {
    private Path replay(String type,String body,String runtimeBody,String exception) throws Exception {
        Path root=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir")))
            .resolve("typed-invocation-"+UUID.randomUUID());Files.createDirectories(root);
        Path src=root.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static "+type+" f(){"+body+"}}");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        Method method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
        PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,Map.of());
        if(exception!=null)outcome=new PrimitiveExecution.Outcome(null,exception,outcome.decisions,outcome.visited,outcome.cfgEdges);
        // Synthetic driver control only: counter/exception fixture independent of interpreter.
        if(runtimeBody!=null)Files.writeString(src.resolve("Sample.java"),runtimeBody);
        Path out=root.resolve("replay");
        try {new JavaReplay().verify(method,new ConcolicExplorer.TestInput(Map.of(),outcome),src,out);
            if(exception!=null)fail("wrong exception accepted");}
        catch(java.io.IOException failure){if(exception==null)throw failure;assertTrue(failure.getMessage().contains("JAVA_REPLAY_FAILED"));}
        assertTrue(Files.exists(out.resolve("actual-pre-state.json")));
        return out;
    }
    @Test public void widthsAndEmptyRootsAreObserved() throws Exception {
        for(String[] c:new String[][]{{"long","return -9223372036854775808L;","-9223372036854775808"},
                {"long","return 9223372036854775807L;","9223372036854775807"},{"char","return (char)65535;","65535"},{"boolean","return true;","1"}}) {
            Path out=replay(c[0],c[1],null,null);String actual=Files.readString(out.resolve("actual-post-state.json"));
            assertTrue(actual.contains("\"type\":\""+c[0]+"\",\"kind\":\"PRIMITIVE\",\"bits\":\""+c[2]+"\""));
            assertTrue(actual.contains("\"outcomeKind\":\"VALUE\""));
        }
        Path out=replay("void","return;",null,null);
        assertTrue(Files.readString(out.resolve("actual-post-state.json")).contains("\"returnType\":\"void\",\"outcomeKind\":\"VOID\""));
    }
    @Test public void exactExceptionClassIsObservedEvenWhenSubtypeMatchesCatch() throws Exception {
        Path out=replay("int","return 1;","public class Sample {public static int f(){throw new StringIndexOutOfBoundsException();}}","java.lang.IndexOutOfBoundsException");
        assertTrue(Files.readString(out.resolve("actual-post-state.json")).contains("java.lang.StringIndexOutOfBoundsException"));
        assertTrue(Files.readString(out.resolve("post-state-verdict.txt")).startsWith("FAIL"));
    }
    @Test public void actualCounterProvesOneInvocation() throws Exception {
        Path out=replay("int","return 1;","public class Sample {static int count;public static int f(){if(++count!=1)throw new AssertionError(\"second invocation\");System.out.println(\"COUNT=\"+count);return count;}}",null);
        assertEquals("COUNT=1\nJAVA_TARGET_EXECUTED\n",Files.readString(out.resolve("replay-stdout.txt")));
    }
}
