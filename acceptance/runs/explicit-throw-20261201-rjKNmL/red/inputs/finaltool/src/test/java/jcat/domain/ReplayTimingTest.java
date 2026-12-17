package jcat.domain;

import jcat.driver.JavaReplay;

import jcat.domain.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class ReplayTimingTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path replay(String body,int x,boolean wrong) throws Exception {
        Path root=temp.newFolder().toPath(),src=root.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        Method method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
        Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
        PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,values);
        if(wrong)outcome=new PrimitiveExecution.Outcome(new PrimitiveExecution.Value(Sort.INT32,999,null),"",outcome.decisions,outcome.visited,outcome.cfgEdges);
        Path out=root.resolve("replay");
        try {new JavaReplay().verify(method,new ConcolicExplorer.TestInput(values,outcome),root.resolve("snapshot/src"),out);if(wrong)fail("wrong outcome accepted");}
        catch(java.io.IOException failure) {if(!wrong)throw failure;assertTrue(failure.getMessage().contains("JAVA_REPLAY_FAILED"));}
        assertTrue("target timing missing",Files.exists(out.resolve("target-time-nanos.txt")));
        assertTrue(Long.parseLong(Files.readString(out.resolve("target-time-nanos.txt")).trim())>=0);
        assertTrue("actual typed outcome missing",Files.isRegularFile(out.resolve("actual-post-state.json")));
        assertTrue("actual typed input missing",Files.isRegularFile(out.resolve("actual-pre-state.json")));
        return out;
    }
    @Test public void valueReplayHasTimingWithoutChangingAssertionOrCallingTwice() throws Exception {
        Path out=replay("return x++ + x;",3,false);
        String driver=Files.readString(out.resolve("JcatReplay.java"));
        assertEquals(1,driver.split("Sample.f\\(",-1).length-1);
        assertEquals("JAVA_TARGET_EXECUTED\n",Files.readString(out.resolve("replay-stdout.txt")));
    }
    @Test public void targetExceptionStillHasTiming() throws Exception {replay("return 10/x;",0,false);}
    @Test public void wrongExpectedValueStillFailsAndKeepsTiming() throws Exception {replay("return x+1;",1,true);}
}
