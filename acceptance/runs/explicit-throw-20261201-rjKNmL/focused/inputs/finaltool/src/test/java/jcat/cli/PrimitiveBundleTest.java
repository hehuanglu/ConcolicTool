package jcat.cli;

import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import static org.junit.Assert.*;

public class PrimitiveBundleTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void producerSealsSourceConfigToolsValuesAndActualStageReport() throws Exception {
        Path project=temp.newFolder().toPath(),src=project.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){return x+1;}}");
        Path out=project.resolve("run");
        PrimitiveCheck.run(new String[]{project.toString(),src.toString(),"Sample#f(I)I",out.toString(),System.getProperty("jcat.native")},1);
        String manifest=Files.readString(out.resolve("producer-bundle.json"));
        assertTrue(manifest.contains("\"schemaVersion\":1"));
        for(String role:new String[]{"producer-source.json","producer-config.json","producer-toolchain.json","producer-oracle.json",
                "producer-semantic.json","run-status.json","typed-values.jsonl","model-trace.txt","JcatReplay.java"})
            assertTrue(role,manifest.contains(role));
        assertTrue(manifest.contains("\"stageReport\":"+Files.readString(out.resolve("run-status.json")).trim()));
        assertTrue(Files.readString(out.resolve("producer-toolchain.json")).contains("sha256"));
        assertTrue(Files.readString(out.resolve("producer-oracle.json")).contains("NOT_ATTACHED"));
    }
    @Test public void failedFrontendStillSealsFailureWithMissingCapabilitiesExplicit() throws Exception {
        Path project=temp.newFolder().toPath(),src=project.resolve("src");Files.createDirectory(src);
        Files.writeString(src.resolve("Sample.java"),"public class Sample {public static int f(int x){int y;return y;}}");
        Path out=project.resolve("run");
        try {PrimitiveCheck.run(new String[]{project.toString(),src.toString(),"Sample#f(I)I",out.toString(),System.getProperty("jcat.native")},1);fail();}
        catch(IllegalArgumentException expected) {assertTrue(expected.getMessage().startsWith("FRONTEND_DIAGNOSTICS:"));}
        String manifest=Files.readString(out.resolve("producer-bundle.json"));
        assertTrue(manifest.contains("\"process\":\"FAIL\""));
        assertTrue(manifest.contains("run-status.json"));
        assertFalse(Files.exists(out.resolve("input-0/typed-values.jsonl")));
    }
}
