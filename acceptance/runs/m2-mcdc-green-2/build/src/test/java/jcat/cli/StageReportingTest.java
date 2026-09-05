package jcat.cli;

import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import static org.junit.Assert.*;

public class StageReportingTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path output;
    private String[] args(String method) throws Exception {
        Path root=temp.newFolder().toPath(),source=root.resolve("src/main/java");Files.createDirectories(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {"+method+"}");
        output=root.resolve("run");
        return new String[]{root.toString(),source.toString(),"Sample#f(I)I",output.toString(),System.getProperty("jcat.native")};
    }
    private String report() throws Exception {
        assertTrue("Structured report must survive completion/failure",Files.isRegularFile(output.resolve("run-status.json")));
        return Files.readString(output.resolve("run-status.json"));
    }
    @Test public void noQueryIsNotSolverPassAndReplayIsNotCoveragePass() throws Exception {
        PrimitiveCheck.main(args("public static int f(int x){return x+1;}"));
        String text=report();assertTrue(text.contains("\"solver\":\"NOT_RUN\""));
        assertTrue(text.contains("\"replay\":\"PASS\""));assertTrue(text.contains("\"oracle\":\"PARTIAL\""));
    }
    @Test public void solverInputsLinkToActualQuery() throws Exception {
        PrimitiveCheck.main(args("public static int f(int x){return x>0?1:0;}"));
        String text=report();assertTrue(text.contains("\"producer\":\"seed\""));
        assertTrue(text.contains("\"producer\":\"query-0\""));
    }
    @Test public void unsupportedDoesNotMarkDownstreamPassed() throws Exception {
        String[] args=args("public static int f(int x){return (int)(double)x;}");
        try {PrimitiveCheck.main(args);fail();}catch(IllegalArgumentException expected) { }
        String text=report();assertTrue(text.contains("\"process\":\"UNSUPPORTED\""));
        assertTrue(text.contains("\"driver\":\"NOT_RUN\""));
    }
    @Test public void compileFailureIsNotReplayOrOracleFailure() throws Exception {
        String[] args=args("private static int f(int x){return x;}");
        try {PrimitiveCheck.main(args);fail();}catch(java.io.IOException expected) { }
        String text=report();assertTrue(text.contains("\"compile\":\"FAIL\""));
        assertTrue(text.contains("\"replay\":\"NOT_RUN\""));assertTrue(text.contains("\"oracle\":\"NOT_RUN\""));
    }
    @Test public void frontendFailureStillWritesReport() throws Exception {
        String[] args=args("public static int f(int x){return missing;}");
        try {PrimitiveCheck.main(args);fail();}catch(IllegalArgumentException expected) { }
        assertTrue(report().contains("\"process\":\"FAIL\""));
    }
    @Test public void existingOutputIsNotRewritten() throws Exception {
        String[] args=args("public static int f(int x){return x;}");
        Files.createDirectory(output);Files.writeString(output.resolve("run-status.json"),"protected");
        try {PrimitiveCheck.main(args);fail();}catch(java.nio.file.FileAlreadyExistsException expected) { }
        assertEquals("protected",Files.readString(output.resolve("run-status.json")));
    }
    @Test public void actualPathLimitStaysPartialDespiteSuccessfulReplay() throws Exception {
        PrimitiveCheck.run(args("public static int f(int x){return x>0?1:0;}"),1);
        String text=report();assertTrue(text.contains("\"exploration\":\"PARTIAL\""));
        assertTrue(text.contains("\"pathLimit\":1"));assertTrue(text.contains("\"oracle\":\"PARTIAL\""));
    }
    @Test public void unknownAndErrorCannotBecomeSolverPass() {
        jcat.reporting.RunReport report=new jcat.reporting.RunReport("test\"\nmethod");
        report.query(0,new jcat.domain.SolverContract.Result(jcat.domain.SolverContract.Status.UNKNOWN,java.util.Map.of(),"test timeout"));
        assertTrue(report.json().contains("\"solver\":\"PARTIAL\""));
        assertTrue(report.json().contains("test\\\"\\u000amethod"));
        try {report.startInput(0,0,"VALUE");fail();}catch(IllegalArgumentException expected) { }
        report.query(1,new jcat.domain.SolverContract.Result(jcat.domain.SolverContract.Status.ERROR,java.util.Map.of(),"test error"));
        assertTrue(report.json().contains("\"solver\":\"FAIL\""));
    }
}
