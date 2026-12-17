package jcat.cli;

import jcat.domain.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import jcat.driver.JavaBranchReplay;
import jcat.solver.Z3Solver;
import jcat.reporting.RunReport;
import jcat.reporting.ProducerBundle;
import jcat.codec.PrimitiveCodec;
import java.nio.file.*;
import java.util.*;

/** Internal M2 CLI, not the M6 service API. Only explicitly supported source is executed. */
public final class PrimitiveCheck {
    interface ExplorationRunner {
        ConcolicExplorer.Exploration explore(Method method,ControlFlowGraph graph,SolverContract solver,int maxPaths,long deadline,
            ConcolicExplorer.ReplayCheck replay,ConcolicExplorer.BoundedCheck bounded) throws Exception;
    }
    public static void main(String[] args) throws Exception {
        run(args,100);
    }
    static void run(String[] args,int maxPaths) throws Exception {
        run(args,maxPaths,new ConcolicExplorer()::explore);
    }
    static void run(String[] args,int maxPaths,ExplorationRunner runner) throws Exception {
        long deadline=System.nanoTime()+60_000_000_000L;
        if(maxPaths<1 || maxPaths>100)throw new IllegalArgumentException("INVALID_PATH_LIMIT");
        if(args.length!=5 && args.length!=6)throw new IllegalArgumentException("project-root source-root owner#method(descriptor) output-new native-directory [BRANCH|MCDC]");
        Path project=Paths.get(args[0]).toRealPath(), source=Paths.get(args[1]).toRealPath(), output=Paths.get(args[3]).toAbsolutePath();
        Files.createDirectory(output);
        RunReport report=new RunReport(args[2],maxPaths);
        ProducerBundle bundle=null;
        Throwable primary=null;
        try {
            bundle=new ProducerBundle(output,args[2],args.length==6?args[5]:"BRANCH",maxPaths,Paths.get(args[4]));
            execute(args,project,source,output,deadline,maxPaths,report,runner);
        }
        catch(Exception|LinkageError failure) {primary=failure;report.failed(failure);throw failure;}
        finally {
            try {
                String status=report.json();
                Files.writeString(output.resolve("run-status.json"),status,StandardOpenOption.CREATE_NEW);
                if(bundle!=null)bundle.seal(status);
            }
            catch(java.io.IOException saveFailure) {if(primary!=null)primary.addSuppressed(saveFailure);else throw saveFailure;}
        }
    }
    private static void execute(String[] args,Path project,Path source,Path output,long deadline,int maxPaths,RunReport report,ExplorationRunner runner) throws Exception {
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),output.resolve("snapshot"));
        if(!frontend.index.usable())throw new IllegalArgumentException("FRONTEND_DIAGNOSTICS: "+frontend.index.diagnostics.get(0).message);
        String id=frontend.index.methods.values().stream().filter(m -> m.signature().equals(args[2])).map(m -> m.bindingId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("UNKNOWN_METHOD_SIGNATURE"));
        Method method=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
        ControlFlowGraph.Coverage coverage=args.length==6?ControlFlowGraph.Coverage.valueOf(args[5]):ControlFlowGraph.Coverage.BRANCH;
        ControlFlowGraph graph=ControlFlowGraph.build(method,coverage);
        Files.write(output.resolve("cfg-"+coverage+".txt"),graph.canonical(),StandardOpenOption.CREATE_NEW);
        Files.write(output.resolve("cfg-source-map.txt"),frontend.registry.provenance(graph.sources()),StandardOpenOption.CREATE_NEW);
        Files.writeString(output.resolve("coverage-config.txt"),"coverage="+coverage+"\nscope=recursive-primitive-control;while-do-for;labeled-break-continue\nloopBound=3\nmcdcPolicy="+(coverage==ControlFlowGraph.Coverage.MCDC?McDcReport.POLICY:"NOT_APPLICABLE")+"\nmcdcProof=OBSERVED_PAIRS_NOT_INFEASIBILITY\nnoMatchWithoutDefault=EXECUTION_ONLY\ntraceContract=CFG_CONTROL_SITES_V2\n",StandardOpenOption.CREATE_NEW);
        Path snapshotSource=output.resolve("snapshot").resolve(project.relativize(source));
        BranchInstrumentation.Plan tracePlan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(id),
                output.resolve("snapshot"),snapshotSource,output.resolve("instrumented-source"),coverage);
        Files.writeString(output.resolve("method.txt"),args[2]+"\nsnapshot="+frontend.index.snapshotId+"\n",StandardOpenOption.CREATE_NEW);
        List<String> ir=new ArrayList<>();dump(method.body,ir);Files.write(output.resolve("structured-ir.txt"),ir,StandardOpenOption.CREATE_NEW);
        final int[] run={0},query={0},boundedId={0};
        report.solverOpening();
        try(Z3Solver nativeSolver=new Z3Solver(Paths.get(args[4]))) {
            report.solverReady();
            SolverContract recording=new SolverContract() {
                public Result solve(List<Term> constraints,long timeoutMillis) {
                    Result result=nativeSolver.solve(constraints,timeoutMillis);
                    report.query(query[0],result);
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
            ConcolicExplorer.Exploration exploration=runner.explore(method,graph,recording,maxPaths,deadline,input -> {
                int inputId=run[0]++;Path path=output.resolve("input-"+inputId);
                report.startInput(inputId,input.producerQuery,input.outcome.exception.isEmpty()?"VALUE":"TARGET_EXCEPTION:"+input.outcome.exception);
                new JavaReplay().verify(method,input,snapshotSource,path,deadline,report::stage);
                report.traceStarted();
                new JavaBranchReplay().verify(method,input,tracePlan,path.resolve("branch-replay"),deadline);
                report.traceComplete();
                writePath(method,input,path);
                report.inputComplete();
            },input -> {
                int i=boundedId[0]++;
                report.boundedInput(i,input.producerQuery,input.outcome.boundNode);
                Path path=output.resolve("bounded-"+i);Files.createDirectory(path);
                writePath(method,input,path);
                Files.writeString(path.resolve("bound.txt"),"reason=LOOP_BOUND\nloopBound=3\nnode="+input.outcome.boundNode+"\n",StandardOpenOption.CREATE_NEW);
            });
            Files.write(output.resolve("queries.txt"),exploration.queries,StandardOpenOption.CREATE_NEW);
            if(coverage==ControlFlowGraph.Coverage.MCDC)
                Files.write(output.resolve("mcdc-witnesses.txt"),McDcReport.analyze(graph,exploration.tests).canonical(),StandardOpenOption.CREATE_NEW);
            else Files.writeString(output.resolve("mcdc-witnesses.txt"),"NOT_APPLICABLE: coverage=BRANCH\n",StandardOpenOption.CREATE_NEW);
            Set<String> traversed=new HashSet<>();exploration.tests.forEach(t->traversed.addAll(t.outcome.cfgEdges));
            List<String> goals=new ArrayList<>(List.of("scope=CFG-edge-witnesses;not-full-coverage-certificate",
                "mcdcPairs="+(coverage==ControlFlowGraph.Coverage.MCDC?"OBSERVED_WITNESS_REPORT":"NOT_APPLICABLE")));
            List<String> missing=new ArrayList<>();int total=0;
            for(ControlFlowGraph.Node n:graph.nodes.values())for(ControlFlowGraph.Edge e:n.edges)if(e.coverageGoal()) {
                total++;if(!traversed.contains(e.id))missing.add(e.id);
                goals.add(e.id+"\t"+(traversed.contains(e.id)?"WITNESSED":"NOT_WITNESSED"));
            }
            report.coverage(total,missing,coverage==ControlFlowGraph.Coverage.MCDC?
                new ArrayList<>(McDcReport.analyze(graph,exploration.tests).missing):List.of(),exploration.partial);
            Files.write(output.resolve("cfg-goals.txt"),goals,StandardOpenOption.CREATE_NEW);
            Files.writeString(output.resolve("result.txt"),"replays="+exploration.tests.size()+"\npartial="+exploration.partial+
                "\noriginalBranchTrace=PARTIAL_CONTROL_DECISIONS\nmcdc="+(coverage==ControlFlowGraph.Coverage.MCDC?"OBSERVED_WITNESS_REPORT":"NOT_APPLICABLE")+"\nfullM2=NOT_COMPLETE\n",StandardOpenOption.CREATE_NEW);
            System.out.println("REPLAYS="+exploration.tests.size()+" PARTIAL="+exploration.partial);
            report.complete(exploration.partial);
        }
    }
    private static void writePath(Method method,ConcolicExplorer.TestInput input,Path path) throws java.io.IOException {
        List<String> values=new ArrayList<>();
        for(Parameter parameter:method.parameters)values.add(parameter.name+":"+parameter.javaType.keyword+"/"+parameter.sort+"="+input.inputs.get(parameter.id).bits);
        values.add("returnType="+method.returnType.keyword);
        if(!input.outcome.partial)values.add("outcome="+(input.outcome.exception.isEmpty()?input.outcome.value.bits:input.outcome.exception));
        Files.write(path.resolve("values.txt"),values,StandardOpenOption.CREATE_NEW);
        List<String> typed=new ArrayList<>();
        for(Parameter parameter:method.parameters)
            typed.add(PrimitiveCodec.encodeJson(parameter.javaType,input.inputs.get(parameter.id)));
        if(!input.outcome.partial && input.outcome.exception.isEmpty())
            typed.add(PrimitiveCodec.encodeJson(method.returnType,new ModelValue(input.outcome.value.sort,input.outcome.value.bits)));
        Files.write(path.resolve("typed-values.jsonl"),typed,StandardOpenOption.CREATE_NEW);
        List<String> trace=new ArrayList<>(input.outcome.visited);
        input.outcome.decisions.forEach(d -> trace.add(d.toString()));
        Files.write(path.resolve("model-trace.txt"),trace,StandardOpenOption.CREATE_NEW);
        Files.write(path.resolve("cfg-edge-trace.txt"),input.outcome.cfgEdges,StandardOpenOption.CREATE_NEW);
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
