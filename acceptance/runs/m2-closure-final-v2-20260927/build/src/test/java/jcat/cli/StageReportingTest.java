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
        assertTrue(text.contains("\"coverage\":{\"status\":\"PARTIAL\""));
        assertTrue(text.contains("\"unwitnessedEdgeIds\":[\""));
        assertTrue(text.contains("\"infeasibilityProof\":\"NOT_PRODUCED\""));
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
    @Test public void boundedPathKeepsProvenanceWithoutReplayOrCoverageCredit() throws Exception {
        PrimitiveCheck.main(args("public static int f(int x){if(x<0){int i=0;while(i<4)i++;return -1;}if(x>0)return 1;return 0;}"));
        String text=report();
        assertTrue(text.contains("\"exploration\":\"PARTIAL\""));
        assertTrue(text.contains("\"boundedPaths\":[{\"id\":\"bounded-0\""));
        assertTrue(text.contains("\"reason\":\"LOOP_BOUND\""));
        Path path=output.resolve("bounded-0");
        assertTrue(Files.isRegularFile(path.resolve("values.txt")));
        assertTrue(Files.isRegularFile(path.resolve("cfg-edge-trace.txt")));
        assertTrue(Files.isRegularFile(path.resolve("bound.txt")));
        assertFalse(Files.exists(path.resolve("JcatReplay.java")));
        assertFalse(Files.exists(path.resolve("branch-replay")));
        assertFalse(Files.readString(path.resolve("values.txt")).contains("outcome="));
        // Goals reached only by the incomplete negative path stay unwitnessed.
        assertTrue(Files.readString(output.resolve("cfg-goals.txt")).contains("NOT_WITNESSED"));
    }
    @Test public void boundedEvidenceSurvivesLaterReplayFailure() throws Exception {
        String[] args=args("public static int f(int x){if(x<0){int i=0;while(i<4)i++;return -1;}if(x>0)return 1;return 0;}");
        java.io.IOException injected=new java.io.IOException("INJECTED_REPLAY_BOUNDARY_FAILURE");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,limit,deadline,replay,bounded)->
                new jcat.domain.ConcolicExplorer().explore(method,graph,solver,limit,deadline,input->{
                    if(input.inputs.get(method.parameters.get(0).id).bits>0)throw injected;
                    replay.verify(input);
                },bounded));
            fail("Failure injection was not reached");
        } catch(java.io.IOException actual) {assertSame(injected,actual);}
        assertBoundedFailureEvidence();
        assertTrue(report().contains("\"producer\":\"query-"));
        assertFalse(Files.exists(output.resolve("input-1")));
    }
    @Test public void boundedSeedIsWrittenBeforeExceptionalCancellation() throws Exception {
        String[] args=args("public static int f(int x){int i=0;while(i<4)i++;return x;}");
        InterruptedException injected=new InterruptedException("INJECTED_CANCEL_AFTER_BOUND");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,limit,deadline,replay,bounded)->
                new jcat.domain.ConcolicExplorer().explore(method,graph,solver,limit,deadline,replay,input->{
                    bounded.record(input);throw injected;
                }));
            fail("Cancellation injection was not reached");
        } catch(InterruptedException actual) {assertSame(injected,actual);}
        assertBoundedFailureEvidence();
        String text=report();assertTrue(text.contains("\"producer\":\"seed\""));
        assertTrue(text.contains("\"inputs\":[]"));assertTrue(text.contains("\"solver\":\"NOT_RUN\""));
    }
    @Test public void cooperativeCancelStopsBeforeTheNextQueuedReplay() throws Exception {
        String[] args=args("public static int f(int x){if(x<0){int i=0;while(i<4)i++;return -1;}if(x>0)return 1;return 0;}");
        int[] replayed={0};
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,limit,deadline,replay,bounded)->
                new jcat.domain.ConcolicExplorer().explore(method,graph,solver,limit,deadline,input->{
                    replayed[0]++;replay.verify(input);
                },input->{bounded.record(input);Thread.currentThread().interrupt();}));
        } finally {Thread.interrupted();}
        assertEquals("Cancellation after bound must prevent queued positive replay",1,replayed[0]);
        assertTrue(report().contains("\"exploration\":\"PARTIAL\""));
        assertTrue(Files.isRegularFile(output.resolve("bounded-0/bound.txt")));
        assertFalse(Files.exists(output.resolve("input-1")));
    }
    private void assertBoundedFailureEvidence() throws Exception {
        String text=report();assertTrue(text.contains("\"process\":\"FAIL\""));
        assertTrue(text.contains("\"exploration\":\"NOT_COMPLETED\""));
        assertTrue("Bounded attempt lost after failure",text.contains("\"boundedPaths\":[{\"id\":\"bounded-0\""));
        Path path=output.resolve("bounded-0");
        for(String name:new String[]{"values.txt","model-trace.txt","cfg-edge-trace.txt","bound.txt"})
            assertTrue("Missing bounded evidence: "+name,Files.isRegularFile(path.resolve(name)));
        assertFalse(Files.readString(path.resolve("values.txt")).contains("outcome="));
        assertFalse(Files.exists(path.resolve("JcatReplay.java")));
        assertFalse(Files.exists(path.resolve("branch-replay")));
        assertFalse("No fabricated coverage completion after failure",Files.exists(output.resolve("cfg-goals.txt")));
    }
}
