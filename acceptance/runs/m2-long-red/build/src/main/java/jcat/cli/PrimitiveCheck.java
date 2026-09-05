package jcat.cli;

import jcat.domain.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import jcat.solver.Z3Solver;
import java.nio.file.*;
import java.util.*;

/** Internal M2 CLI, not the M6 service API. Only explicitly supported source is executed. */
public final class PrimitiveCheck {
    public static void main(String[] args) throws Exception {
        long deadline=System.nanoTime()+60_000_000_000L;
        if(args.length!=5)throw new IllegalArgumentException("project-root source-root owner#method(descriptor) output-new native-directory");
        Path project=Paths.get(args[0]).toRealPath(), source=Paths.get(args[1]).toRealPath(), output=Paths.get(args[3]).toAbsolutePath();
        Files.createDirectory(output);
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),output.resolve("snapshot"));
        if(!frontend.index.usable())throw new IllegalArgumentException("FRONTEND_DIAGNOSTICS: "+frontend.index.diagnostics.get(0).message);
        String id=frontend.index.methods.values().stream().filter(m -> m.signature().equals(args[2])).map(m -> m.bindingId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("UNKNOWN_METHOD_SIGNATURE"));
        Method method=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
        Path snapshotSource=output.resolve("snapshot").resolve(project.relativize(source));
        Files.writeString(output.resolve("method.txt"),args[2]+"\nsnapshot="+frontend.index.snapshotId+"\n",StandardOpenOption.CREATE_NEW);
        List<String> ir=new ArrayList<>();dump(method.body,ir);Files.write(output.resolve("structured-ir.txt"),ir,StandardOpenOption.CREATE_NEW);
        final int[] run={0},query={0};
        try(Z3Solver nativeSolver=new Z3Solver(Paths.get(args[4]))) {
            SolverContract recording=new SolverContract() {
                public Result solve(List<Term> constraints,long timeoutMillis) {
                    Result result=nativeSolver.solve(constraints,timeoutMillis);
                    try {
                        Path path=output.resolve("query-"+query[0]++);Files.createDirectory(path);
                        Files.writeString(path.resolve("constraints.smt2"),nativeSolver.constraintsEvidence(),StandardOpenOption.CREATE_NEW);
                        Files.writeString(path.resolve("model.txt"),nativeSolver.modelEvidence(),StandardOpenOption.CREATE_NEW);
                        Files.writeString(path.resolve("status.txt"),result.status+"\n"+result.diagnostic,StandardOpenOption.CREATE_NEW);
                    } catch(java.io.IOException failure) {throw new java.io.UncheckedIOException(failure);}
                    return result;
                }
                public void close() { }
            };
            ConcolicExplorer.Exploration exploration=new ConcolicExplorer().explore(method,recording,100,deadline,input -> {
                Path path=output.resolve("input-"+run[0]++);
                new JavaReplay().verify(method,input,snapshotSource,path,deadline);
                List<String> values=new ArrayList<>();
                for(Parameter parameter:method.parameters)values.add(parameter.name+":"+parameter.javaType.keyword+"/"+parameter.sort+"="+input.inputs.get(parameter.id).bits);
                values.add("returnType="+method.returnType.keyword);
                values.add("outcome="+(input.outcome.exception.isEmpty()?input.outcome.value.bits:input.outcome.exception));
                Files.write(path.resolve("values.txt"),values,StandardOpenOption.CREATE_NEW);
                List<String> trace=new ArrayList<>(input.outcome.visited);
                input.outcome.decisions.forEach(d -> trace.add(d.toString()));
                Files.write(path.resolve("model-trace.txt"),trace,StandardOpenOption.CREATE_NEW);
            });
            Files.write(output.resolve("queries.txt"),exploration.queries,StandardOpenOption.CREATE_NEW);
            Files.writeString(output.resolve("result.txt"),"replays="+exploration.tests.size()+"\npartial="+exploration.partial+
                "\noriginalBranchTrace=NOT_PRODUCED\nfullM2=NOT_COMPLETE\n",StandardOpenOption.CREATE_NEW);
            System.out.println("REPLAYS="+exploration.tests.size()+" PARTIAL="+exploration.partial);
        }
    }
    private static void dump(Stmt stmt,List<String> output) {
        output.add("STMT "+stmt.source.nodeId+" "+stmt.op);if(stmt.expression!=null)dump(stmt.expression,output);
        for(Stmt child:stmt.children)dump(child,output);
    }
    private static void dump(Expr expr,List<String> output) {
        output.add("EXPR "+expr.source.nodeId+" "+expr.sort+" "+expr.op+" "+expr.variable+" "+expr.literal+" storage="+expr.storageType.keyword);
        for(Expr child:expr.args)dump(child,output);
    }
}
