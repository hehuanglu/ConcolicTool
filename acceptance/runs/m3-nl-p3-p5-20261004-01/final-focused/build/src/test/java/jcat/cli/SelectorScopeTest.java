package jcat.cli;
import java.nio.file.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class SelectorScopeTest {
    private Path root(String source)throws Exception {
        String configured=System.getProperty("jcat.checkpoint.evidence");
        Path p=configured==null?Files.createTempDirectory("selector-scope-"):
            Files.createDirectory(Paths.get(configured).resolve("selector-"+UUID.randomUUID()));
        Files.createDirectory(p.resolve("src"));Files.writeString(p.resolve("src/SelectorFixture.java"),source);return p;
    }
    @Test public void unusedHelperDiagnosticDoesNotBlockIndependentSelector()throws Exception {
        Path p=root("public class SelectorFixture { public static int safe(int x){if(x>0)return 1;return 0;} int helper(int x){return leaf(x);} int leaf(int x){return x+1;} }");
        PrimitiveCheck.main(new String[]{p.toString(),p.resolve("src").toString(),"SelectorFixture#safe(I)I",p.resolve("run").toString(),System.getProperty("jcat.native"),"BRANCH"});
        assertTrue(Files.readString(p.resolve("run/run-status.json")).contains("\"process\":\"PASS\""));
    }
    @Test public void selectedHelperAndWholeCompilationErrorsRemainRejected()throws Exception {
        Path p=root("public class SelectorFixture { public static int safe(int x){return x;} int helper(int x){return leaf(x);} int leaf(int x){return x+1;} }");
        try {PrimitiveCheck.main(new String[]{p.toString(),p.resolve("src").toString(),"SelectorFixture#helper(I)I",p.resolve("run").toString(),System.getProperty("jcat.native")});fail("selected helper accepted");}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("FRONTEND_DIAGNOSTICS"));}
        Path q=root("public class SelectorFixture { public static int safe(int x){return x;} int invalid(){return missing;} }");
        try {PrimitiveCheck.main(new String[]{q.toString(),q.resolve("src").toString(),"SelectorFixture#safe(I)I",q.resolve("run").toString(),System.getProperty("jcat.native")});fail("compile error hidden");}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("FRONTEND_DIAGNOSTICS"));}
    }
}
