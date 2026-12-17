package jcat.driver;

import org.junit.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class ReplayProcessReceiptTest {
    private Path output() throws Exception {
        Path out=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("process-control-"+UUID.randomUUID());Files.createDirectories(out);return out;
    }
    private void failure(List<String> command,long deadline,JavaReplay.ProcessFailureKind wanted) throws Exception {
        Path out=output();
        try {new JavaReplay().command(command,out,"compile",deadline);fail();}
        catch(JavaReplay.ProcessFailure actual){assertEquals(wanted,actual.kind);assertEquals("compile",actual.stage);}
        assertTrue(Files.readString(out.resolve("compile-receipt.txt")).contains("failureKind="+wanted));
        assertTrue(Files.isRegularFile(out.resolve("compile-command.txt")));
    }
    @Test public void deadlineAndCancellationAreNotCompilerErrors() throws Exception {
        failure(List.of("javac","-version"),System.nanoTime()-1,JavaReplay.ProcessFailureKind.DEADLINE);
        Thread.currentThread().interrupt();
        try {failure(List.of("javac","-version"),System.nanoTime()+1_000_000_000L,JavaReplay.ProcessFailureKind.CANCELLED);}
        finally {Thread.interrupted();}
    }
    @Test public void timeoutIsSeparateFromActualCompilerDiagnostics() throws Exception {
        failure(List.of("/bin/sh","-c","sleep 10"),System.nanoTime()+100_000_000L,JavaReplay.ProcessFailureKind.TIMEOUT);
        failure(List.of("javac","--invalid-jcat-control"),System.nanoTime()+15_000_000_000L,JavaReplay.ProcessFailureKind.EXIT_NONZERO);
    }
    @Test public void missingExecutableAndSuccessHaveDistinctReceipts() throws Exception {
        failure(List.of("/nonexistent-jcat-control"),System.nanoTime()+1_000_000_000L,JavaReplay.ProcessFailureKind.START_FAILED);
        Path out=output();new JavaReplay().command(List.of("javac","-version"),out,"compile",System.nanoTime()+15_000_000_000L);
        assertTrue(Files.readString(out.resolve("compile-receipt.txt")).contains("failureKind=NONE"));
    }
    @Test public void cancellationWhileProcessRunsKeepsStructuredReceipt() throws Exception {
        Thread caller=Thread.currentThread();
        Thread interrupt=new Thread(()->{try {Thread.sleep(200);caller.interrupt();}catch(InterruptedException ignored){}});
        interrupt.start();
        try {failure(List.of("/bin/sh","-c","sleep 10"),System.nanoTime()+15_000_000_000L,JavaReplay.ProcessFailureKind.CANCELLED);}
        finally {Thread.interrupted();interrupt.join();}
    }
}
