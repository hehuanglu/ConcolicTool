package jcat.cli;

import jcat.domain.ConcolicExplorer;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.*;

public class ExplorationBudgetTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void exhaustionRetainsVerifiedSeedWithoutCompileTimeout() throws Exception {
        Path root=temp.newFolder().toPath(), source=root.resolve("src");Files.createDirectory(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {public static int f(int x){return x>0?1:0;}}");
        Path output=root.resolve("result");
        String[] args={root.toString(),source.toString(),"Sample#f(I)I",output.toString(),System.getProperty("jcat.native")};
        AtomicLong clock=new AtomicLong(System.nanoTime());
        PrimitiveCheck.run(args,100,(method,graph,solver,paths,deadline,replay,bounded)->{
            assertEquals(120_000_000_000L,deadline-clock.get());
            // Exercise the real default implementation with one admitted seed.
            // Expiry during replay is simulated only in the CLI clock; no 120s sleep.
            return new ConcolicExplorer().explore(method,graph,solver,1,deadline,input->{
                clock.set(deadline+1);
                replay.verify(input);
            },bounded);
        },clock::get);
        String status=Files.readString(output.resolve("run-status.json"));
        assertTrue(status.contains("\"explorationStopReason\":\"TIME_LIMIT\""));
        assertTrue(status.contains("\"exploration\":\"PARTIAL\""));
        assertTrue(status.contains("\"compile\":\"PASS\""));
        assertTrue(status.contains("\"branchTrace\":\"PASS\""));
        assertTrue(status.contains("\"process\":\"PASS\""));
        assertFalse(status.contains("JAVA_COMPILE_FAILED"));
        assertTrue(Files.isRegularFile(output.resolve("cfg-goals.txt")));
        assertTrue(Files.isRegularFile(output.resolve("input-0/input-parameters.json")));
        assertTrue(Files.readString(output.resolve("producer-config.json")).contains("\"jobMillis\":120000"));
    }
}
