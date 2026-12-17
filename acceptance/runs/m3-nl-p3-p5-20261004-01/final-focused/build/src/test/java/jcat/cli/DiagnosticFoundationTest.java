package jcat.cli;

import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import jcat.domain.*;
import jcat.domain.SolverContract.*;
import jcat.reporting.*;
import static org.junit.Assert.*;

public class DiagnosticFoundationTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path output;
    private String[] args(String method) throws Exception {
        String saved=System.getProperty("jcat.checkpoint.evidence");
        Path root=saved==null?temp.newFolder().toPath():Paths.get(saved).resolve("diagnostic-"+UUID.randomUUID());
        Path source=root.resolve("src/main/java");Files.createDirectories(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {"+method+"}");
        output=root.resolve("run");
        return new String[]{root.toString(),source.toString(),"Sample#f(I)I",output.toString(),System.getProperty("jcat.native")};
    }
    private String ledger() throws Exception {return Files.readString(output.resolve("failure-events.jsonl"));}
    private void hasOnly(String wanted,String forbidden) throws Exception {
        String text=ledger();assertTrue(text,text.contains("\"code\":\""+wanted+"\""));
        assertFalse(text,text.contains("\"code\":\""+forbidden+"\""));
        assertTrue(Files.isRegularFile(output.resolve("run-status.json")));
    }
    @Test public void loopBoundIsPartialAndNotSolverFailure() throws Exception {
        String[] args=args("public static int f(int x){int i=0;while(i<x)i++;return i==3?1:0;}");
        PrimitiveCheck.main(args);
        hasOnly("EXP-002","SOL-002");
        String status=Files.readString(output.resolve("run-status.json"));
        assertTrue(status.contains("\"diagnosticStatus\":\"PARTIAL\""));
        assertTrue(status.contains("\"infeasibilityProof\":\"NOT_PRODUCED\""));
        assertTrue(Files.readString(output.resolve("cfg-goals.txt")).contains("NOT_WITNESSED"));
    }
    @Test public void pathLimitHasItsOwnReceiptAndNoLoopDiagnosis() throws Exception {
        String[] args=args("public static int f(int x){return x>0?1:0;}");
        PrimitiveCheck.run(args,1);
        hasOnly("EXP-001","EXP-005");
        assertTrue(Files.readString(output.resolve("exploration-receipt.txt")).contains("pathLimit=1"));
        assertTrue(Files.readString(output.resolve("run-status.json")).contains("\"exploration\":\"PARTIAL\""));
    }
    @Test public void compileFailureIsDriverFailureNotTraceFailure() throws Exception {
        String[] args=args("private static int f(int x){return x;}");
        try {PrimitiveCheck.main(args);fail();}catch(java.io.IOException expected) { }
        hasOnly("DRV-002","TRC-004");
        assertTrue(Files.isRegularFile(output.resolve("diagnostic-exception.txt")));
    }
    @Test public void replayDeadlineAndCancellationCannotBecomeCompilerDefects() throws Exception {
        for(boolean cancel:List.of(false,true)) {
            String[] args=args("public static int f(int x){return x;}");
            try {
                PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->{
                    ConcolicExplorer.TestInput input=new ConcolicExplorer().explore(method,graph,
                        new SolverContract(){public Result solve(List<Term> t,long n){return new Result(Status.UNSAT,Map.of(),"control");}public void close(){}},
                        1,System.nanoTime()+60_000_000_000L,attempt->{},attempt->{}).tests.get(0);
                    // Run the actual replay boundary with an exhausted/cancelled
                    // control budget, rather than throwing a text-only fake error.
                    try {
                        if(cancel)Thread.currentThread().interrupt();
                        new jcat.driver.JavaReplay().verify(method,input,Paths.get(args[1]),output.resolve("resource-control"),cancel?deadline:0);
                    } finally {Thread.interrupted();}
                    throw new AssertionError("resource failure accepted");
                });fail();
            }catch(jcat.driver.JavaReplay.ProcessFailure failure) { }
            hasOnly(cancel?"SYS-004":"SYS-003","DRV-002");
            assertTrue(ledger().contains("\"classification\":\"SYSTEM_FAILURE\""));
        }
    }
    @Test public void frontendFailureIsNotSolverFailure() throws Exception {
        String[] args=args("public static int f(int x){return missing;}");
        try {PrimitiveCheck.main(args);fail();}catch(IllegalArgumentException expected) { }
        hasOnly("FRT-001","SOL-002");
    }
    @Test public void satReceiptAloneCannotClaimPrefixMismatch() throws Exception {
        String[] args=args("public static int f(int x){return x>0?1:0;}");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->{
                assertEquals(Status.SAT,solver.solve(List.of(Terms.literal(Sort.BOOL,1)),5000).status);
                throw new IllegalStateException("SOLVER_REPLAY_PREFIX_MISMATCH");
            });
            fail();
        }catch(IllegalStateException expected) {assertEquals("SOLVER_REPLAY_PREFIX_MISMATCH",expected.getMessage());}
        hasOnly("DIA-002","SOL-005");
        assertTrue(Files.readString(output.resolve("query-0/status.txt")).startsWith("SAT"));
    }
    @Test public void solverUnknownRemainsPartialWithoutInfeasibilityClaim() throws Exception {
        String[] args=args("public static int f(int x){return x+1;}");
        PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->{
            Thread.currentThread().interrupt();
            try {assertEquals(Status.UNKNOWN,solver.solve(List.of(Terms.literal(Sort.BOOL,1)),5000).status);}
            finally {Thread.interrupted();}
            return new ConcolicExplorer().explore(method,graph,solver,maxPaths,deadline,replay,bounded);
        });
        hasOnly("SOL-003","SOL-002");
        String status=Files.readString(output.resolve("run-status.json"));
        assertTrue(status.contains("\"solver\":\"PARTIAL\""));
        assertTrue(status.contains("\"SOLVER\":\"PARTIAL\""));
        assertTrue(status.contains("\"infeasibilityProof\":\"NOT_PRODUCED\""));
    }
    @Test public void concreteSatPrefixMismatchHasRequestedAndObservedDecisions() throws Exception {
        String[] args=args("public static int f(int x){return x>0?1:0;}");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->{
                String id=method.parameters.get(0).id;
                SolverContract faulty=new SolverContract() {
                    public Result solve(List<Term> constraints,long timeoutMillis) {
                        Result receipt=solver.solve(constraints,timeoutMillis);
                        return receipt.status==Status.SAT?new Result(Status.SAT,
                            Map.of(id,new ModelValue(Sort.INT32,0)),"injected wrong SAT model"):receipt;
                    }
                    public void close() { }
                };
                return new ConcolicExplorer().explore(method,graph,faulty,maxPaths,deadline,replay,bounded);
            });
            fail();
        }catch(ConcolicExplorer.PrefixMismatch expected) { }
        hasOnly("SOL-005","EXP-005");
        assertTrue(Files.readString(output.resolve("prefix-replay.json")).contains("concreteInput"));
        assertTrue(Files.readString(output.resolve("prefix-replay.json")).contains("\"queryId\":\"query-0\""));
        assertTrue(ledger().contains("query-0/status.txt"));
        assertTrue(ledger().contains("\"queryId\":\"query-0\""));
    }
    @Test public void ledgerDoesNotOverwriteAndRejectsBadPaths() throws Exception {
        Path root=temp.newFolder().toPath();
        FailureLedger ledger=new FailureLedger(root,"run");
        Files.writeString(root.resolve("raw.txt"),"loopBound=3\n");
        FailureEvent event=ledger.append(FailureCode.EXP_002,RunReport.Verdict.PARTIAL,
            "ALGORITHM_LIMITATION_SUSPECTED",DiagnosticConfidence.CONFIRMED,"bound",List.of(),
            List.of("raw.txt"),null,null,Map.of());
        assertEquals("run/event-000",event.eventId);
        try {ledger.append(FailureCode.EXP_002,RunReport.Verdict.PARTIAL,
            "ALGORITHM_LIMITATION_SUSPECTED",DiagnosticConfidence.CONFIRMED,"bad",List.of(),
            List.of("../escape"),null,null,Map.of());fail();}catch(IllegalArgumentException expected) { }
        assertEquals(1,Files.readAllLines(root.resolve("failure-events.jsonl")).size());
        try {new FailureLedger(root,"another");fail();}catch(FileAlreadyExistsException expected) { }
    }
    @Test public void notRunCausesFollowBlockingFailureAfterEarlierPartial() throws Exception {
        Path root=temp.newFolder().toPath();
        Files.writeString(root.resolve("raw.txt"),"loopBound=3\n");
        FailureLedger ledger=new FailureLedger(root,"run");
        ledger.append(FailureCode.EXP_002,RunReport.Verdict.PARTIAL,"ALGORITHM_LIMITATION_SUSPECTED",
            DiagnosticConfidence.CONFIRMED,"bound",List.of(),List.of("raw.txt"),null,null,Map.of());
        FailureEvent blocking=ledger.append(FailureCode.DRV_002,RunReport.Verdict.FAIL,"PRODUCT_DEFECT",
            DiagnosticConfidence.CONFIRMED,"compile failed",List.of(),List.of("raw.txt"),null,null,Map.of());
        assertTrue(RunReport.encode(ledger.summary().get("notRunCauses")).contains(blocking.eventId));
        StageTransitionPolicy policy=new StageTransitionPolicy();
        policy.transition(FailureCode.Stage.DRIVER,RunReport.Verdict.FAIL);
        try {policy.transition(FailureCode.Stage.DRIVER,RunReport.Verdict.PASS);fail();}
        catch(IllegalStateException expected) { }
    }
    @Test public void missingTraceIsNotClaimedAsMismatch() throws Exception {
        String[] args=args("public static int f(int x){return x>0?1:0;}");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->
                new ConcolicExplorer().explore(method,graph,solver,maxPaths,deadline,input->{
                    replay.verify(input);
                    Files.delete(output.resolve("input-0/branch-replay/branch-trace.txt"));
                    throw new java.io.IOException("TRACE_MISSING");
                },bounded));
            fail();
        }catch(java.io.IOException expected) {assertEquals("TRACE_MISSING",expected.getMessage());}
        hasOnly("TRC-002","TRC-004");
        assertFalse(Files.exists(output.resolve("input-0/branch-replay/branch-trace.txt")));
    }
    @Test public void malformedTraceHasExpectedAndActualEvidence() throws Exception {
        String[] args=args("public static int f(int x){return x>0?1:0;}");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->
                new ConcolicExplorer().explore(method,graph,solver,maxPaths,deadline,input->{
                    replay.verify(input);
                    Files.writeString(output.resolve("input-0/branch-replay/branch-trace.txt"),"MALFORMED\n");
                    throw new java.io.IOException("JAVA_BRANCH_TRACE_MISMATCH");
                },bounded));
            fail();
        }catch(java.io.IOException expected) {assertEquals("JAVA_BRANCH_TRACE_MISMATCH",expected.getMessage());}
        hasOnly("TRC-004","TRC-002");
        assertTrue(ledger().contains("expected-control-trace.txt"));
        assertTrue(ledger().contains("branch-trace.txt"));
    }
    @Test public void artifactWriteConflictIsNotSolverFailure() throws Exception {
        String[] args=args("public static int f(int x){return x+1;}");
        try {
            PrimitiveCheck.run(args,100,(method,graph,solver,maxPaths,deadline,replay,bounded)->{
                ConcolicExplorer.Exploration result=new ConcolicExplorer().explore(method,graph,solver,maxPaths,deadline,replay,bounded);
                Files.writeString(output.resolve("queries.txt"),"INJECTED_WRITE_CONFLICT\n",StandardOpenOption.CREATE_NEW);
                return result;
            });
            fail();
        }catch(FileAlreadyExistsException expected) { }
        hasOnly("EVD-002","SOL-002");
        assertEquals("INJECTED_WRITE_CONFLICT\n",Files.readString(output.resolve("queries.txt")));
    }
    @Test public void outputCreateFailureUsesFreshFallbackAndPreservesExistingOutput() throws Exception {
        String[] args=args("public static int f(int x){return x;}");
        Files.createDirectory(output);
        Files.writeString(output.resolve("run-status.json"),"protected\n");
        try {PrimitiveCheck.main(args);fail();}catch(FileAlreadyExistsException expected) { }
        assertEquals("protected\n",Files.readString(output.resolve("run-status.json")));
        try(java.util.stream.Stream<Path> files=Files.list(output.getParent())) {
            Path fallback=files.filter(path->path.getFileName().toString().startsWith("run.diagnostic-"))
                .findFirst().orElseThrow(AssertionError::new);
            String text=Files.readString(fallback.resolve("failure-events.jsonl"));
            assertTrue(text.contains("\"code\":\"EVD-001\""));
            assertFalse(text.contains("\"code\":\"EVD-002\""));
            assertTrue(Files.readString(fallback.resolve("run-status.json")).contains("\"diagnosticStatus\":\"FAIL\""));
        }
    }
}
