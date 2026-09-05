package jcat.cli;

import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import static org.junit.Assert.*;

public class BranchTraceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path run(String body) throws Exception {
        Path root=temp.newFolder().toPath(),source=root.resolve("src/main/java");Files.createDirectories(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        Path out=root.resolve("run");
        PrimitiveCheck.main(new String[]{root.toString(),source.toString(),"Sample#f(I)I",out.toString(),System.getProperty("jcat.native")});
        return out;
    }
    @Test public void sameOutputStillHasActualBranchEvidence() throws Exception {
        Path out=run("if(x>0)return 1;else return 1;");
        assertTrue("Runtime trace must be produced independently",Files.isRegularFile(out.resolve("input-0/branch-replay/branch-trace.txt")));
        String first=Files.readString(out.resolve("input-0/branch-replay/branch-trace.txt"));
        String second=Files.readString(out.resolve("input-1/branch-replay/branch-trace.txt"));
        assertTrue(first.endsWith("=false\n"));assertTrue(second.endsWith("=true\n"));
    }
    @Test public void shortCircuitTraceIsNotCopiedFromModel() throws Exception {
        Path out=run("return x!=0 && 10/x>1 ? 1:0;");
        Path trace=out.resolve("input-0/branch-replay/branch-trace.txt");
        assertTrue("Short-circuit runtime trace missing",Files.isRegularFile(trace));
        String text=Files.readString(trace);assertTrue(text.contains("/short-circuit/1=false"));
        assertEquals(2,text.lines().count());
    }
}
