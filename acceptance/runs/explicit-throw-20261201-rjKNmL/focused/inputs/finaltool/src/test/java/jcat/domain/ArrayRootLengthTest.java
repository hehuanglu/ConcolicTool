package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import org.junit.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** A concrete alias in the seed must not substitute one root's symbolic length. */
public class ArrayRootLengthTest {
    @Test public void rootLengthsSurviveAliasedSeedAndHeapWrites() throws Exception {
        Path base=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("array-root-length-"+UUID.randomUUID());
        Path source=base.resolve("project/src/main/java");Files.createDirectories(source);
        Files.writeString(source.resolve("RootLengths.java"),"public class RootLengths { public static int lengths(int[] a,int[] b){a[0]=1;return b.length;} }");
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        Files.copy(root.resolve("acceptance/fixtures/M3Checkpoint.java"),source.resolve("M3Checkpoint.java"));
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(base.resolve("project"),List.of(source),List.of()),base.resolve("snapshot"));
        assertTrue(frontend.index.usable());
        for(String name:List.of("lengths","byteMultiple","shortMultiple","charMultiple","intMultiple","longMultiple")) {
            String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
            Method m=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
            try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
                if(name.equals("lengths")) {
                    Map<String,ModelValue> seed=new TreeMap<>(new ReferenceInputs(m).seed());
                    for(Parameter p:m.parameters)seed.put(p.id,new ModelValue(Sort.REFERENCE,1));
                    seed.put(m.id+"/reference-pool/1/length",new ModelValue(Sort.INT32,1));
                    Outcome o=PrimitiveExecution.run(m,seed);
                    List<Term> constraints=new ArrayList<>(new ReferenceInputs(m).constraints());
                    constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(0).id),Terms.literal(Sort.INT32,1)));
                    constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(1).id),Terms.literal(Sort.INT32,2)));
                    for(int slot=1;slot<=2;slot++)constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.id+"/reference-pool/"+slot+"/length"),Terms.literal(Sort.INT32,slot)));
                    constraints.add(Terms.op("==",Sort.BOOL,o.value.term,Terms.literal(Sort.INT32,2)));
                    Result r=solver.solve(constraints,5000);
                    Files.writeString(base.resolve(name+"-query.smt2"),solver.constraintsEvidence());
                    Files.writeString(base.resolve(name+"-model.txt"),solver.modelEvidence());
                    assertEquals(name,Status.SAT,r.status);
                } else {
                    ConcolicExplorer.Exploration e=new ConcolicExplorer().explore(m,solver,100,System.nanoTime()+60_000_000_000L,input -> {});
                    assertFalse(name,e.partial);assertFalse(e.tests.isEmpty());
                    Files.writeString(base.resolve(name+"-queries.txt"),String.join("\n",e.queries));
                    Files.writeString(base.resolve(name+"-counts.txt"),"inputs="+e.tests.size());
                }
            }
        }
    }
}
