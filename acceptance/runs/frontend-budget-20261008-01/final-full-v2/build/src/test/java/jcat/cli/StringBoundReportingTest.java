package jcat.cli;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import java.nio.file.*;
import java.net.URLClassLoader;
import java.util.*;
import jcat.reporting.RunReport;

/** Independent bytecode oracle and actual CLI boundary, not an enlarged String domain. */
public class StringBoundReportingTest {
 @Rule public TemporaryFolder temp=new TemporaryFolder();
 private void verify(String mode) throws Exception {
  String saved=System.getProperty("jcat.checkpoint.evidence");
  Path root=saved==null?temp.newFolder().toPath():Paths.get(saved).resolve("string-bound-"+UUID.randomUUID());
  Path src=root.resolve("src/main/java"),classes=root.resolve("oracle-classes");Files.createDirectories(src);Files.createDirectories(classes);
  Path source=src.resolve("Sample.java");
  Files.writeString(source,"public class Sample {public static String f(char c){return \"0123456789abcdef\"+c;}}");
  Process compile=new ProcessBuilder("javac","--release","11","-proc:none","-d",classes.toString(),source.toString()).redirectOutput(root.resolve("oracle-stdout.txt").toFile()).redirectError(root.resolve("oracle-stderr.txt").toFile()).start();
  assertTrue(compile.waitFor(30,java.util.concurrent.TimeUnit.SECONDS));assertEquals(0,compile.exitValue());
  try(URLClassLoader loader=new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()},null)) {
   String actual=(String)loader.loadClass("Sample").getMethod("f",char.class).invoke(null,(char)0);
   assertEquals(17,actual.length());assertEquals(0,actual.charAt(16));
   Files.writeString(root.resolve("independent-java-oracle.txt"),"length=17\nlastUtf16=0000\nexception=NONE\n");
  }
  Path output=root.resolve("run");
  PrimitiveCheck.main(new String[]{root.toString(),src.toString(),"Sample#f(C)Ljava/lang/String;",output.toString(),System.getProperty("jcat.native"),mode});
  String report=Files.readString(output.resolve("run-status.json"));
  assertTrue(report,report.contains("\"process\":\"PASS\""));
  assertTrue(report,report.contains("\"reason\":\"STRING_BOUND\""));
  assertFalse(report,report.contains("INVALID_BOUND_REASON"));
  String bound=Files.readString(output.resolve("bounded-0/bound.txt"));
  assertTrue(bound,bound.startsWith("reason=STRING_BOUND\nstringBound=16\nnode="));
  assertFalse(Files.readString(output.resolve("bounded-0/values.txt")).contains("outcome="));
  assertFalse(Files.exists(output.resolve("bounded-0/JcatReplay.java")));
 }
 @Test public void branchRetainsStringBoundPartial() throws Exception {verify("BRANCH");}
 @Test public void mcdcRetainsStringBoundPartial() throws Exception {verify("MCDC");}
 @Test public void unknownBoundReasonStillRejected() {
  try {new RunReport("Sample#f(C)Ljava/lang/String;").boundedInput(0,-1,"node","ANY_BOUND");fail();}
  catch(IllegalArgumentException expected){assertEquals("INVALID_BOUND_REASON",expected.getMessage());}
 }
}
