package jcat.cli;

import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.List;
import jcat.domain.ConcolicExplorer;
import jcat.domain.SolverContract;
import jcat.domain.Terms;

/** Synthetic failure controls using the real CLI, explorer, native queries and replay. */
public final class BoundedFailureCapture {
    public static void main(String[] args) throws Exception {
        if(args.length!=7)throw new IllegalArgumentException("CLI arguments plus control");
        String control=args[6];Path output=Paths.get(args[3]);
        boolean[] observed={false};
        try {
            PrimitiveCheck.run(Arrays.copyOf(args,6),100,(method,graph,solver,limit,deadline,replay,bounded)-> {
                SolverContract controlled=new SolverContract() {
                    public Result solve(List<Term> constraints,long timeout) {
                        // A real adapter rejection is recorded as ERROR by the
                        // CLI recorder; only this synthetic control changes input.
                        return solver.solve(control.equals("solver-error") && observed[0]?
                            List.of(Terms.literal(Sort.INT32,0)):constraints,timeout);
                    }
                    public void close() { }
                };
                return new ConcolicExplorer().explore(method,graph,controlled,limit,deadline,input->{
                    if(control.equals("replay-error") && input.inputs.get(method.parameters.get(0).id).bits>0)
                        throw new IOException("INJECTED_REPLAY_BOUNDARY_FAILURE");
                    replay.verify(input);
                },input->{
                    bounded.record(input);
                    observed[0]=true;
                    Files.writeString(output.resolve("observed-at-bound.txt"),"bounded artifacts emitted before next candidate\n",StandardOpenOption.CREATE_NEW);
                    if(control.equals("cancel-error"))throw new InterruptedException("INJECTED_CANCEL_AFTER_BOUND");
                    if(control.equals("cooperative-cancel"))Thread.currentThread().interrupt();
                });
            });
            if(!control.equals("cooperative-cancel"))throw new AssertionError("FAILURE_CONTROL_NOT_REACHED");
            System.out.println("SYNTHETIC_COOPERATIVE_CANCEL_COMPLETE");
        } catch(IOException|InterruptedException failure) {
            if(!String.valueOf(failure.getMessage()).startsWith("INJECTED_"))throw failure;
            System.err.println("EXPECTED_SYNTHETIC_FAILURE: "+failure.getMessage());
            throw failure;
        } catch(IllegalStateException failure) {
            if(!control.equals("solver-error") || !failure.getMessage().startsWith("SOLVER_ERROR:"))throw failure;
            System.err.println("EXPECTED_SYNTHETIC_SOLVER_REJECTION: "+failure.getMessage());
            throw failure;
        } finally {Thread.interrupted();}
    }
}
