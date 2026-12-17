package jcat.cli;
import org.junit.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;
public class ReferenceArtifactIntegrationTest {
 @Test public void cliSealsCompletedGraphsWithoutRecreatingReplayOwnedFiles() throws Exception {
  Path root=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("cli-graph-"+UUID.randomUUID());Files.createDirectory(root);
  Path source=root.resolve("src/main/java");Files.createDirectories(source);Files.writeString(source.resolve("CliState.java"),"public class CliState {public static int f(int[] a){if(a==null)return 0;int old=a[0];a[0]=old+1;return old;}}");
  Path out=root.resolve("run");PrimitiveCheck.main(new String[]{root.toString(),source.toString(),"CliState#f([I)I",out.toString(),System.getProperty("jcat.native")});
  assertTrue(Files.readString(out.resolve("run-status.json")).contains("\"process\":\"PASS\""));
  String inventory=Files.readString(out.resolve("producer-semantic.json"));assertTrue(inventory.contains("actual-post-state.json"));assertTrue(inventory.contains("actual-pre-state.json"));
  for(Path p:(Iterable<Path>)Files.list(out).filter(x->x.getFileName().toString().startsWith("input-"))::iterator) {
   assertEquals("PASS_TYPED_POST_STATE_AND_SUPPORTED_ALIAS\n",Files.readString(p.resolve("post-state-verdict.txt")));
   assertEquals(Files.readString(p.resolve("pre-input-contract.json")),Files.readString(p.resolve("actual-pre-state.json")));
   assertEquals(Files.readString(p.resolve("replay-contract.json")),Files.readString(p.resolve("actual-post-state.json")));
  }
 }
}
