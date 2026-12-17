package jcat.cli;

import java.nio.file.*;
import java.util.function.LongSupplier;
import jcat.domain.ConcolicExplorer;

/** Operational witness: shorten only the test clock, run real compile/replay. */
public final class ExplorationBudgetWitness {
    public static void main(String[] args) throws Exception {
        Path project=Paths.get(args[0]),source=project.resolve("src");Files.createDirectories(source);
        Files.writeString(source.resolve("BudgetFixture.java"),"public class BudgetFixture {public static int f(int x){return x>0?1:0;}}\n",StandardOpenOption.CREATE_NEW);
        Path output=Paths.get(args[1]);
        long[] shiftedStart={0},observedDeadline={0};
        LongSupplier clock=()->{
            if(shiftedStart[0]==0) {shiftedStart[0]=System.nanoTime()-119_500_000_000L;return shiftedStart[0];}
            return System.nanoTime();
        };
        PrimitiveCheck.run(new String[]{project.toString(),source.toString(),"BudgetFixture#f(I)I",output.toString(),args[2]},100,
            (method,graph,solver,paths,deadline,replay,bounded)->{
                observedDeadline[0]=deadline;
                if(deadline-shiftedStart[0]!=120_000_000_000L || paths!=100)throw new AssertionError("DEFAULT_POLICY");
                return new ConcolicExplorer().explore(method,graph,solver,paths,deadline,replay,bounded);
            },clock);
        String status=Files.readString(output.resolve("run-status.json"));
        for(String expected:new String[]{"\"explorationStopReason\":\"TIME_LIMIT\"","\"compile\":\"PASS\"","\"branchTrace\":\"PASS\"","\"exploration\":\"PARTIAL\"","\"queries\":[]"})
            if(!status.contains(expected))throw new AssertionError(expected);
        if(System.nanoTime()<observedDeadline[0] || !Files.isRegularFile(output.resolve("cfg-goals.txt")))throw new AssertionError("EXPIRY_OR_FINALIZATION");
        String metadata=Files.readString(output.resolve("input-0/input-parameters.json"));
        if(!metadata.startsWith("[{\"id\":"))throw new AssertionError("NONCANONICAL_METADATA_KEYS");
        System.out.println("OPERATIONAL_WITNESS_PASS:120s declared budget;test-clock500ms;real compile+replay complete across exploration expiry;no query after expiry;partial finalized;canonical metadata");
    }
}
