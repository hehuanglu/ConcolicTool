package jcat.solver;

import jcat.domain.SolverContract.*;
import jcat.domain.Terms;
import org.junit.Test;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

public class NativeLifecycleTest {
    private Z3Solver solver() throws Exception {return new Z3Solver(Paths.get(System.getProperty("jcat.native")));}
    private long nativeHandle(Z3Solver solver) throws Exception {
        Field context=Z3Solver.class.getDeclaredField("context");context.setAccessible(true);
        Object value=context.get(solver);
        Field handle=value.getClass().getDeclaredField("m_ctx");handle.setAccessible(true);
        return handle.getLong(value);
    }
    @Test public void cancellationDisposesTheNativeContextWithoutASecondCallerAction() throws Exception {
        Z3Solver solver=solver();assertNotEquals(0,nativeHandle(solver));
        try {
            solver.cancel();
            assertEquals("Cancel must dispose, not merely set a Java flag",0,nativeHandle(solver));
            assertEquals(Status.UNKNOWN,solver.solve(List.of(),5000).status);
            solver.cancel();solver.close();solver.close();
            assertEquals(Status.ERROR,solver.solve(List.of(),5000).status);
        } finally {solver.close();}
    }
    private List<Term> hardBooleanProblem() {
        int pigeons=22,holes=21;
        List<Term> constraints=new ArrayList<>();
        Term[][] cell=new Term[pigeons][holes];
        for(int p=0;p<pigeons;p++) {
            for(int h=0;h<holes;h++)cell[p][h]=Terms.variable(Sort.BOOL,"p"+p+"h"+h);
            Term atLeastOne=cell[p][0];
            for(int h=1;h<holes;h++)atLeastOne=Terms.op("|",Sort.BOOL,atLeastOne,cell[p][h]);
            constraints.add(atLeastOne);
        }
        for(int h=0;h<holes;h++)for(int p=0;p<pigeons;p++)for(int q=p+1;q<pigeons;q++)
            constraints.add(Terms.not(Terms.op("&",Sort.BOOL,cell[p][h],cell[q][h])));
        return constraints;
    }
    private String awaitNativeCheck(Future<?> future,AtomicReference<Thread> thread) throws Exception {
        long deadline=System.nanoTime()+10_000_000_000L;
        while(System.nanoTime()<deadline && !future.isDone()) {
            Thread worker=thread.get();
            if(worker!=null)for(StackTraceElement frame:worker.getStackTrace())
                if(frame.isNativeMethod() && frame.getClassName().equals("com.microsoft.z3.Native")
                        && frame.getMethodName().toLowerCase(Locale.ROOT).contains("solvercheck")) {
                    System.out.println("OBSERVED_IN_FLIGHT_NATIVE_FRAME="+frame);
                    return frame.toString();
                }
            Thread.sleep(5);
        }
        fail("Native solver.check was not observed; not an in-flight cancellation proof");return "";
    }
    @Test public void cancelWhileActuallyInsideNativeCheckClosesAfterCheckReturns() throws Exception {
        ExecutorService executor=Executors.newSingleThreadExecutor();Z3Solver solver=solver();
        AtomicReference<Thread> thread=new AtomicReference<>();
        try {
            List<Term> constraints=hardBooleanProblem();
            Future<Result> future=executor.submit(()->{thread.set(Thread.currentThread());return solver.solve(constraints,5000);});
            awaitNativeCheck(future,thread);
            long start=System.nanoTime();solver.cancel();
            Result result=future.get(3,TimeUnit.SECONDS);
            assertEquals(Status.UNKNOWN,result.status);
            assertEquals(0,nativeHandle(solver));
            System.out.println("CANCEL_DRAIN_NANOS="+(System.nanoTime()-start));
        } finally {solver.close();executor.shutdownNow();assertTrue(executor.awaitTermination(5,TimeUnit.SECONDS));}
    }
    @Test public void nativeErrorAndNormalCompletionDisposeUnderCallerOwnership() throws Exception {
        Z3Solver failed=solver();
        try {assertEquals(Status.ERROR,failed.solve(List.of(Terms.literal(Sort.INT32,1)),5000).status);}
        finally {failed.close();}
        assertEquals(0,nativeHandle(failed));
        Z3Solver normal=solver();
        try {assertEquals(Status.SAT,normal.solve(List.of(),5000).status);}
        finally {normal.close();}
        assertEquals(0,nativeHandle(normal));
    }
    @Test public void symbolicIndexBoundsCanBeTheFirstPathConstraint() throws Exception {
        Term index=Terms.variable(Sort.INT32,"index");
        Term bounds=Terms.op("&",Sort.BOOL,
            Terms.op(">=",Sort.BOOL,index,Terms.literal(Sort.INT32,0)),
            Terms.op("<",Sort.BOOL,index,Terms.literal(Sort.INT32,3)));
        try(Z3Solver solver=solver()) {
            assertEquals(Status.SAT,solver.solve(List.of(bounds),5000).status);
            assertEquals(Status.UNSAT,solver.solve(List.of(bounds,
                Terms.op("==",Sort.BOOL,index,Terms.literal(Sort.INT32,-1))),5000).status);
        }
    }
    @Test public void concurrentCloseAndCancelDrainTheSameInFlightNativeOperation() throws Exception {
        ExecutorService executor=Executors.newFixedThreadPool(2);Z3Solver solver=solver();
        AtomicReference<Thread> thread=new AtomicReference<>();
        try {
            List<Term> constraints=hardBooleanProblem();
            Future<Result> solve=executor.submit(()->{thread.set(Thread.currentThread());return solver.solve(constraints,5000);});
            awaitNativeCheck(solve,thread);
            Future<?> cancel=executor.submit(solver::cancel);
            solver.close();cancel.get(3,TimeUnit.SECONDS);
            assertEquals(Status.UNKNOWN,solve.get(3,TimeUnit.SECONDS).status);
            assertEquals(0,nativeHandle(solver));
            assertEquals(Status.ERROR,solver.solve(List.of(),5000).status);
        } finally {solver.close();executor.shutdownNow();assertTrue(executor.awaitTermination(5,TimeUnit.SECONDS));}
    }
}
