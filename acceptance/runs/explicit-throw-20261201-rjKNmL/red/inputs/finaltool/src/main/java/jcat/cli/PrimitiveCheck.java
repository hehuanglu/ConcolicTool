package jcat.cli;

import jcat.domain.*;
import jcat.domain.exploration.ExplorationAlgorithms;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.JavaReplay;
import jcat.driver.JavaBranchReplay;
import jcat.solver.Z3Solver;
import jcat.reporting.RunReport;
import jcat.reporting.ProducerBundle;
import jcat.reporting.FailureLedger;
import jcat.reporting.FailureCode;
import jcat.reporting.DiagnosticConfidence;
import jcat.codec.PrimitiveCodec;
import jcat.codec.ValueGraphJson;
import jcat.domain.ValueGraph;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import jcat.reporting.FailureCode.Stage;
import jcat.reporting.RunReport.Verdict;

/** Internal M2 CLI, not the M6 service API. Only explicitly supported source is executed. */
public final class PrimitiveCheck {
    interface ExplorationRunner {
        ConcolicExplorer.Exploration explore(Method method,ControlFlowGraph graph,SolverContract solver,int maxPaths,long deadline,
            ConcolicExplorer.ReplayCheck replay,ConcolicExplorer.BoundedCheck bounded) throws Exception;
    }
    public static void main(String[] args) throws Exception {
        if(args.length==1 && args[0].equals("--list-exploration")) {System.out.println(RunReport.encode(ExplorationAlgorithms.discovery()));return;}
        run(args,100);
    }
    static void run(String[] args,int maxPaths) throws Exception {
        run(args,maxPaths,null);
    }
    static void run(String[] args,int maxPaths,ExplorationRunner runner) throws Exception {
        run(args,maxPaths,runner,System::nanoTime);
    }
    static void run(String[] args,int maxPaths,ExplorationRunner runner,java.util.function.LongSupplier clock) throws Exception {
        List<String> positional=new ArrayList<>();String algorithmId=ExplorationAlgorithms.PREFIX_NEGATION;boolean specified=false;
        for(int i=0;i<args.length;i++) {
            if(args[i].equals("--exploration")) {
                if(specified || ++i>=args.length)throw new IllegalArgumentException("INVALID_EXPLORATION_OPTION");
                specified=true;algorithmId=args[i];
            } else positional.add(args[i]);
        }
        ExplorationAlgorithms.defaults().select(algorithmId); // reject before output/front-end/solver
        args=positional.toArray(new String[0]);
        jcat.reporting.PhaseMetrics.begin();
        if(maxPaths<1 || maxPaths>100)throw new IllegalArgumentException("INVALID_PATH_LIMIT");
        if(args.length!=5 && args.length!=6)throw new IllegalArgumentException("project-root source-root owner#method(descriptor) output-new native-directory [BRANCH|MCDC]");
        Path project=Paths.get(args[0]).toRealPath(), source=Paths.get(args[1]).toRealPath(), output=Paths.get(args[3]).toAbsolutePath();
        try {Files.createDirectory(output);}
        catch(IOException creationFailure) {
            recordOutputCreationFailure(output,args[2],maxPaths,algorithmId,creationFailure);
            throw creationFailure;
        }
        RunReport report=new RunReport(args[2],maxPaths);
        report.explorationAlgorithm(algorithmId);
        FailureLedger ledger=new FailureLedger(output,UUID.randomUUID().toString());
        report.diagnosticLedger(ledger);
        ProducerBundle bundle=null;
        Throwable primary=null;
        Stage[] boundary={Stage.SYSTEM};
        try {
            bundle=new ProducerBundle(output,args[2],args.length==6?args[5]:"BRANCH",maxPaths,Paths.get(args[4]),ledger.runId(),algorithmId);
            ledger.stage(Stage.SYSTEM,Verdict.PASS);ledger.stage(Stage.INPUT,Verdict.PASS);
            ExplorationRunner selectedRunner=runner;
            if(selectedRunner==null)selectedRunner=new ConcolicExplorer(ExplorationAlgorithms.defaults(event->{
                Files.writeString(output.resolve("directed-events.jsonl"),RunReport.encode(event)+"\n",StandardOpenOption.APPEND);
                if(event.get("event").equals("FINISH")) {
                    report.explorationStopReason(event.get("stopReason").toString());
                    Files.writeString(output.resolve("directed-goals.json"),RunReport.encode(event)+"\n",StandardOpenOption.CREATE_NEW);
                }
            }),algorithmId)::explore;
            execute(args,project,source,output,maxPaths,report,ledger,boundary,selectedRunner,clock);
        }
        catch(Exception|LinkageError failure) {
            primary=failure;report.failed(failure);
            try {recordFailure(output,ledger,boundary[0],failure);}catch(Exception saveFailure) {
                failure.addSuppressed(saveFailure);
                try {
                    Files.writeString(output.resolve("diagnostic-detector-error.txt"),saveFailure.toString()+"\n",
                        StandardOpenOption.CREATE_NEW);
                    ledger.append(FailureCode.DIA_003,Verdict.FAIL,"PRODUCT_DEFECT",DiagnosticConfidence.CONFIRMED,
                        "Diagnostic detector failed",List.of(),List.of("diagnostic-detector-error.txt"),null,null,Map.of());
                }catch(Exception secondary) {failure.addSuppressed(secondary);}
            }
            throw failure;
        }
        finally {
            try {
                if(primary==null && ledger.events().isEmpty() && ledger.stages().entrySet().stream()
                        .anyMatch(e->e.getKey()!=Stage.EVIDENCE && e.getValue()==Verdict.NOT_RUN)) {
                    Files.writeString(output.resolve("diagnostic-incomplete.txt"),"No solver query or replay exercised all diagnostic stages.\n",
                        StandardOpenOption.CREATE_NEW);
                    ledger.append(FailureCode.DIA_002,Verdict.PARTIAL,"DIAGNOSTIC_INSUFFICIENT_EVIDENCE",
                        DiagnosticConfidence.INSUFFICIENT,"Diagnostic stages not exercised",List.of(),
                        List.of("diagnostic-incomplete.txt"),null,null,Map.of());
                }
                if(ledger.stages().get(Stage.EVIDENCE)==Verdict.NOT_RUN)ledger.stage(Stage.EVIDENCE,Verdict.PASS);
                jcat.reporting.PhaseMetrics.write(output);
                String status=report.json();
                Files.writeString(output.resolve("run-status.json"),status,StandardOpenOption.CREATE_NEW);
                Files.writeString(output.resolve("run-status-canonical.json"),report.canonicalJson(),StandardOpenOption.CREATE_NEW);
                if(bundle!=null)bundle.seal(status);
            }
            catch(java.io.IOException saveFailure) {
                try {
                    Path receipt=output.resolve("artifact-writer-exception.txt");
                    StringWriter raw=new StringWriter();saveFailure.printStackTrace(new PrintWriter(raw));
                    Files.writeString(receipt,raw.toString(),StandardOpenOption.CREATE_NEW);
                    ledger.append(String.valueOf(saveFailure.getMessage()).contains("HASH_MISMATCH")?
                        FailureCode.EVD_003:FailureCode.EVD_002,Verdict.FAIL,"SYSTEM_FAILURE",
                        DiagnosticConfidence.CONFIRMED,"Artifact finalization failed",List.of(),
                        List.of("artifact-writer-exception.txt"),null,null,
                        Map.of("exceptionClass",saveFailure.getClass().getName()));
                }catch(Exception detectorFailure) {saveFailure.addSuppressed(detectorFailure);}
                if(primary!=null)primary.addSuppressed(saveFailure);else throw saveFailure;
            }
        }
    }
    private static void recordOutputCreationFailure(Path requested,String method,int maxPaths,String algorithmId,IOException failure) {
        Path fallback=Paths.get(requested.toString()+".diagnostic-"+UUID.randomUUID());
        try {
            Files.createDirectory(fallback);
            StringWriter raw=new StringWriter();failure.printStackTrace(new PrintWriter(raw));
            Files.writeString(fallback.resolve("output-create-exception.txt"),raw.toString(),StandardOpenOption.CREATE_NEW);
            FailureLedger ledger=new FailureLedger(fallback,UUID.randomUUID().toString());
            ledger.append(FailureCode.EVD_001,Verdict.FAIL,"SYSTEM_FAILURE",DiagnosticConfidence.CONFIRMED,
                "Requested output directory could not be created",List.of(),List.of("output-create-exception.txt"),
                null,null,Map.of("requestedOutput",requested.toString(),"exceptionClass",failure.getClass().getName()));
            RunReport report=new RunReport(method,maxPaths);report.explorationAlgorithm(algorithmId);report.diagnosticLedger(ledger);report.failed(failure);
            Files.writeString(fallback.resolve("run-status.json"),report.json(),StandardOpenOption.CREATE_NEW);
            Files.writeString(fallback.resolve("run-status-canonical.json"),report.canonicalJson(),StandardOpenOption.CREATE_NEW);
            System.err.println("DGN-1 output-create diagnostic: "+fallback);
        }catch(Exception diagnosticFailure) {
            failure.addSuppressed(diagnosticFailure);
            System.err.println("EVD-001 OUTPUT_CREATE_FAILED; diagnostic fallback unavailable: "+diagnosticFailure);
        }
    }
    private static void execute(String[] args,Path project,Path source,Path output,int maxPaths,RunReport report,
            FailureLedger ledger,Stage[] boundary,ExplorationRunner runner,java.util.function.LongSupplier clock) throws Exception {
        boundary[0]=Stage.FRONTEND;
        long frontendStart=System.nanoTime();
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),output.resolve("snapshot"));
        jcat.reporting.PhaseMetrics.add("frontend",frontendStart);
        String id=frontend.index.methods.values().stream().filter(m -> m.signature().equals(args[2])).map(m -> m.bindingId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("UNKNOWN_METHOD_SIGNATURE"));
        jcat.domain.Semantics.SourceRef selected=frontend.index.methodSources.get(id);
        for(jcat.domain.Semantics.Diagnostic diagnostic:frontend.index.diagnostics) {
            boolean selectedDiagnostic=diagnostic.source==null || diagnostic.source.fileId.equals(selected.fileId) &&
                diagnostic.source.start>=selected.start && diagnostic.source.start<selected.start+selected.length;
            if(diagnostic.code.equals("JAVA_COMPILE_ERROR") || selectedDiagnostic)
                throw new IllegalArgumentException("FRONTEND_DIAGNOSTICS: "+diagnostic.message);
        }
        ledger.stage(Stage.FRONTEND,Verdict.PASS);
        boundary[0]=Stage.LOWERING;
        long loweringStart=System.nanoTime();
        Method method=new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
        jcat.reporting.PhaseMetrics.add("lowering",loweringStart);
        ledger.stage(Stage.LOWERING,Verdict.PASS);
        Map<String,Object> bounds=new TreeMap<>();bounds.put("schemaVersion",1);bounds.put("revision",method.bounds.revision);
        bounds.put("bindingId",method.id);bounds.put("inputContainerBound",ExecutionBounds.INPUT_CONTAINER);bounds.put("stringUtf16Bound",ExecutionBounds.STRING_UTF16);
        bounds.put("internalArrayLength",method.bounds.arrayLength);bounds.put("internalCellLimit",method.bounds.allocatedCells);
        bounds.put("internalAllocationLimit",method.bounds.allocations);bounds.put("postStateArrayBound",ExecutionBounds.POST_ARRAY);
        Map<String,Object> loops=new TreeMap<>();method.bounds.loopLimits.forEach((start,limit)->loops.put(start.toString(),limit));bounds.put("loopLimitsBySourceStart",loops);
        bounds.put("defaultLoopBound",3);bounds.put("sourceSnapshotId",method.body.source.snapshotId);
        Files.writeString(output.resolve("producer-execution-bounds.json"),RunReport.encode(bounds)+"\n",StandardOpenOption.CREATE_NEW);
        boundary[0]=Stage.CFG;
        ControlFlowGraph.Coverage coverage=args.length==6?ControlFlowGraph.Coverage.valueOf(args[5]):ControlFlowGraph.Coverage.BRANCH;
        long cfgStart=System.nanoTime();
        ControlFlowGraph graph=ControlFlowGraph.build(method,coverage);
        jcat.reporting.PhaseMetrics.add("cfg",cfgStart);
        ledger.stage(Stage.CFG,Verdict.PASS);
        long initialIOStart=System.nanoTime();
        Files.write(output.resolve("cfg-"+coverage+".txt"),graph.canonical(),StandardOpenOption.CREATE_NEW);
        Files.write(output.resolve("cfg-source-map.txt"),frontend.registry.provenance(graph.sources()),StandardOpenOption.CREATE_NEW);
        Files.writeString(output.resolve("coverage-config.txt"),"coverage="+coverage+"\nscope=recursive-primitive-control;while-do-for;labeled-break-continue\nloopBound=3\nmcdcPolicy="+(coverage==ControlFlowGraph.Coverage.MCDC?McDcReport.POLICY:"NOT_APPLICABLE")+"\nmcdcProof=OBSERVED_PAIRS_NOT_INFEASIBILITY\nnoMatchWithoutDefault=EXECUTION_ONLY\ntraceContract=CFG_CONTROL_SITES_V2\n",StandardOpenOption.CREATE_NEW);
        jcat.reporting.PhaseMetrics.add("initialArtifactIO",initialIOStart);
        Path snapshotSource=output.resolve("snapshot").resolve(project.relativize(source));
        boundary[0]=Stage.TRACE;
        long traceStart=System.nanoTime();
        BranchInstrumentation.Plan tracePlan=new BranchInstrumentation().prepare(frontend.registry,frontend.index.methodSources.get(id),
                output.resolve("snapshot"),snapshotSource,output.resolve("instrumented-source"),coverage);
        jcat.reporting.PhaseMetrics.add("instrumentation",traceStart);
        ledger.stage(Stage.TRACE,Verdict.PASS);
        Files.writeString(output.resolve("method.txt"),args[2]+"\nsnapshot="+frontend.index.snapshotId+"\n",StandardOpenOption.CREATE_NEW);
        List<String> ir=new ArrayList<>();dump(method.body,ir);Files.write(output.resolve("structured-ir.txt"),ir,StandardOpenOption.CREATE_NEW);
        final int[] run={0},query={0},boundedId={0};
        final long[] explorationStarted={0};
        Set<String> telemetryEdges=new TreeSet<>();List<ConcolicExplorer.TestInput> telemetryTests=new ArrayList<>();
        boundary[0]=Stage.SOLVER;
        report.solverOpening();
        try(Z3Solver nativeSolver=new Z3Solver(Paths.get(args[4]))) {
            report.solverReady();
            boundary[0]=Stage.EXPLORATION;
            SolverContract recording=new SolverContract() {
                public Result solve(List<Term> constraints,long timeoutMillis) {
                    int q=query[0]++;
                    Path path=output.resolve("query-"+q);
                    try {
                        Files.createDirectory(path);
                        Files.writeString(path.resolve("constraints-requested.txt"),constraints.toString()+"\n",
                            StandardOpenOption.CREATE_NEW);
                    } catch(IOException failure) {throw new java.io.UncheckedIOException(failure);}
                    Result result;
                    try {result=nativeSolver.solve(constraints,timeoutMillis);}
                    catch(RuntimeException|Error failure) {
                        try {
                            Files.writeString(path.resolve("constraints.smt2"),nativeSolver.constraintsEvidence(),StandardOpenOption.CREATE_NEW);
                            Files.writeString(path.resolve("model.txt"),nativeSolver.modelEvidence(),StandardOpenOption.CREATE_NEW);
                        }catch(IOException saveFailure) {failure.addSuppressed(saveFailure);}
                        throw failure;
                    }
                    report.query(q,result);
                    try {progress(output,"QUERY",Map.of("query",q,"status",result.status.name()),explorationStarted[0]);}
                    catch(IOException failure){throw new UncheckedIOException(failure);}
                    try {
                        Files.writeString(path.resolve("constraints.smt2"),nativeSolver.constraintsEvidence(),StandardOpenOption.CREATE_NEW);
                        Files.writeString(path.resolve("model.txt"),nativeSolver.modelEvidence(),StandardOpenOption.CREATE_NEW);
                        Files.writeString(path.resolve("status.txt"),result.status+"\n"+result.diagnostic,StandardOpenOption.CREATE_NEW);
                        if(result.status==Status.UNKNOWN || result.status==Status.ERROR) {
                            FailureCode code=result.status==Status.UNKNOWN?FailureCode.SOL_003:FailureCode.SOL_002;
                            ledger.append(code,result.status==Status.UNKNOWN?Verdict.PARTIAL:Verdict.FAIL,
                                result.status==Status.UNKNOWN?"DIAGNOSTIC_INSUFFICIENT_EVIDENCE":"PRODUCT_DEFECT",
                                DiagnosticConfidence.CONFIRMED,result.diagnostic,List.of(),
                                List.of("query-"+q+"/status.txt","query-"+q+"/constraints.smt2","query-"+q+"/model.txt"),
                                null,"query-"+q,Map.of());
                        } else if(ledger.stages().get(Stage.SOLVER)==Verdict.NOT_RUN)
                            ledger.stage(Stage.SOLVER,Verdict.PASS);
                    } catch(java.io.IOException failure) {throw new java.io.UncheckedIOException(failure);}
                    return result;
                }
                public void close() { }
            };
            explorationStarted[0]=System.nanoTime();
            long explorationDeadline=clock.getAsLong()+120_000_000_000L;
            ConcolicExplorer.Exploration exploration=runner.explore(method,graph,recording,maxPaths,explorationDeadline,input -> {
                // An admitted input finishes verification independently of exploration exhaustion.
                long replayDeadline=System.nanoTime()+60_000_000_000L;
                int inputId=run[0]++;Path path=output.resolve("input-"+inputId);
                progress(output,"INPUT_START",Map.of("input",inputId,"producerQuery",input.producerQuery),explorationStarted[0]);
                report.startInput(inputId,input.producerQuery,input.outcome.exception.isEmpty()?"VALUE":"TARGET_EXCEPTION:"+input.outcome.exception);
                boundary[0]=Stage.MATERIALIZATION;
                new JavaReplay().verify(method,input,snapshotSource,path,replayDeadline,report::stage);
                ledger.stage(Stage.MATERIALIZATION,Verdict.PASS);
                ledger.stage(Stage.DRIVER,Verdict.PASS);
                boundary[0]=Stage.TRACE;
                report.traceStarted();
                new JavaBranchReplay().verify(method,input,tracePlan,path.resolve("branch-replay"),replayDeadline);
                report.traceComplete();
                ledger.stage(Stage.TRACE,Verdict.PASS);
                writePath(method,input,path);
                report.inputComplete();
                int beforeGoals=telemetryEdges.size();for(String edgeId:input.outcome.cfgEdges)
                    for(ControlFlowGraph.Node n:graph.nodes.values())for(ControlFlowGraph.Edge e:n.edges)
                        if(e.id.equals(edgeId)&&e.coverageGoal())telemetryEdges.add(edgeId);
                telemetryTests.add(input);
                int pairs=coverage==ControlFlowGraph.Coverage.MCDC?McDcReport.analyze(graph,telemetryTests).witnesses.size():0;
                progress(output,"VERIFIED",Map.of("input",inputId,"producerQuery",input.producerQuery,"newGoals",telemetryEdges.size()-beforeGoals,
                    "witnessedEdges",telemetryEdges.size(),"witnessedPairs",pairs),explorationStarted[0]);
                if(ledger.stages().get(Stage.ORACLE)==Verdict.NOT_RUN) {
                    ledger.stage(Stage.ORACLE,Verdict.PARTIAL);
                    ledger.append(FailureCode.DIA_002,Verdict.PARTIAL,"DIAGNOSTIC_INSUFFICIENT_EVIDENCE",
                        DiagnosticConfidence.INSUFFICIENT,"Independent golden oracle review not attached",List.of(),
                        List.of("producer-oracle.json"),null,null,Map.of());
                }
                boundary[0]=Stage.EXPLORATION;
            },input -> {
                int i=boundedId[0]++;
                progress(output,"BOUNDED",Map.of("bounded",i,"producerQuery",input.producerQuery,"reason",input.outcome.boundReason),explorationStarted[0]);
                report.boundedInput(i,input.producerQuery,input.outcome.boundNode,input.outcome.boundReason);
                Path path=output.resolve("bounded-"+i);Files.createDirectory(path);
                writePath(method,input,path);
                Files.writeString(path.resolve("bound.txt"),"reason="+input.outcome.boundReason+"\n"+
                    (input.outcome.boundReason.equals("LOOP_BOUND")?"loopBound="+method.bounds.loopLimit(graph.nodes.get(input.outcome.boundNode).source.start)+"\n":
                        input.outcome.boundReason.equals("INTERNAL_HEAP_BOUND")?"internalArrayLength="+method.bounds.arrayLength+"\n":
                        input.outcome.boundReason.equals("CALL_DEPTH_BOUND")?"callDepthBound=3\n":
                        input.outcome.boundReason.equals("STRING_BOUND")?"stringBound=16\n":"containerBound=8\n")+
                    "node="+input.outcome.boundNode+"\n",StandardOpenOption.CREATE_NEW);
                Files.writeString(path.resolve("bound-details.json"),RunReport.encode(new TreeMap<>(input.outcome.boundDetails))+"\n",StandardOpenOption.CREATE_NEW);
                if(input.outcome.boundReason.equals("LOOP_BOUND") || input.outcome.boundReason.equals("CALL_DEPTH_BOUND"))
                    ledger.append(input.outcome.boundReason.equals("LOOP_BOUND")?FailureCode.EXP_002:FailureCode.EXP_003,
                        Verdict.PARTIAL,"ALGORITHM_LIMITATION_SUSPECTED",
                        DiagnosticConfidence.CONFIRMED,input.outcome.boundReason+" reached",List.of(),
                        List.of("bounded-"+i+"/bound.txt","bounded-"+i+"/model-trace.txt"),
                        "bounded-"+i,input.producerQuery<0?null:"query-"+input.producerQuery,
                        Map.of("cfgNodeId",input.outcome.boundNode));
                else ledger.append(FailureCode.DIA_002,Verdict.PARTIAL,"DIAGNOSTIC_INSUFFICIENT_EVIDENCE",
                    DiagnosticConfidence.INSUFFICIENT,input.outcome.boundReason+" has no dedicated P1 exploration code",List.of(),
                    List.of("bounded-"+i+"/bound.txt"),"bounded-"+i,null,Map.of());
            });
            if(exploration.partial && exploration.tests.size()+exploration.boundedPaths.size()>=maxPaths) {
                Files.writeString(output.resolve("exploration-receipt.txt"),"pathLimit="+maxPaths+"\nattempted="+
                    (exploration.tests.size()+exploration.boundedPaths.size())+"\n",StandardOpenOption.CREATE_NEW);
                ledger.append(FailureCode.EXP_001,Verdict.PARTIAL,"ALGORITHM_LIMITATION_SUSPECTED",
                    DiagnosticConfidence.CONFIRMED,"Path limit reached",List.of(),
                    List.of("exploration-receipt.txt"),null,null,Map.of());
            }
            if(exploration.partial && (Thread.currentThread().isInterrupted() || clock.getAsLong()>=explorationDeadline)
                    && ledger.events().stream().noneMatch(e->e.code==FailureCode.SYS_003 || e.code==FailureCode.SYS_004)) {
                boolean cancelled=Thread.currentThread().isInterrupted();
                report.explorationStopReason(cancelled?"CANCELLED":"TIME_LIMIT");
                Files.writeString(output.resolve("system-receipt.txt"),cancelled?"cancelled=true\n":"jobBudgetMillis=120000\ndeadlineExceeded=true\n",
                    StandardOpenOption.CREATE_NEW);
                ledger.append(cancelled?FailureCode.SYS_004:FailureCode.SYS_003,Verdict.PARTIAL,
                    "SYSTEM_FAILURE",DiagnosticConfidence.CONFIRMED,cancelled?"Cancellation observed":"Exploration time limit reached; completed results retained",
                    List.of(),List.of("system-receipt.txt"),null,null,Map.of());
            }
            boundary[0]=Stage.COVERAGE;
            ledger.stage(Stage.SYMBOLIC_HEAP,Verdict.PASS);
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
            List<String> missingMcdc=coverage==ControlFlowGraph.Coverage.MCDC?
                new ArrayList<>(McDcReport.analyze(graph,exploration.tests).missing):List.of();
            report.coverage(total,missing,missingMcdc,exploration.partial);
            Files.write(output.resolve("cfg-goals.txt"),goals,StandardOpenOption.CREATE_NEW);
            if(!missing.isEmpty() || !missingMcdc.isEmpty())
                ledger.append(FailureCode.COV_001,Verdict.PARTIAL,"DIAGNOSTIC_INSUFFICIENT_EVIDENCE",
                    DiagnosticConfidence.CONFIRMED,"Coverage goals not witnessed",List.of(),
                    missingMcdc.isEmpty()?List.of("cfg-goals.txt"):List.of("cfg-goals.txt","mcdc-witnesses.txt"),
                    null,null,Map.of("missingGoals",missing,"missingMcdc",missingMcdc));
            if(!exploration.boundedPaths.isEmpty() && !missing.isEmpty()) {
                ledger.append(FailureCode.COV_002,Verdict.PARTIAL,"ALGORITHM_LIMITATION_SUSPECTED",
                    DiagnosticConfidence.CONFIRMED,"Bounded paths receive no coverage credit",List.of(),
                    List.of("cfg-goals.txt","bounded-0/bound.txt"),null,null,Map.of());
            }
            for(int i=0;i<exploration.boundedPaths.size();i++) {
                ConcolicExplorer.TestInput bounded=exploration.boundedPaths.get(i);
                if(!bounded.outcome.boundReason.equals("LOOP_BOUND"))continue;
                List<String> related=reachableMissing(graph,bounded.outcome.boundNode,missing);
                if(related.isEmpty())continue;
                ledger.append(FailureCode.EXP_005,Verdict.PARTIAL,"ALGORITHM_LIMITATION_SUSPECTED",
                    DiagnosticConfidence.SUSPECTED,"Loop bound and reachable missing goal; independent witness not attached",
                    List.of(),List.of("cfg-goals.txt","bounded-"+i+"/bound.txt"),null,null,
                    Map.of("cfgNodeId",bounded.outcome.boundNode,"missingGoal",related.get(0)));
            }
            ledger.stage(Stage.COVERAGE,missing.isEmpty() && missingMcdc.isEmpty() && !exploration.partial?Verdict.PASS:Verdict.PARTIAL);
            ledger.stage(Stage.EXPLORATION,exploration.partial?Verdict.PARTIAL:Verdict.PASS);
            Files.writeString(output.resolve("result.txt"),"replays="+exploration.tests.size()+"\npartial="+exploration.partial+
                "\noriginalBranchTrace=PARTIAL_CONTROL_DECISIONS\nmcdc="+(coverage==ControlFlowGraph.Coverage.MCDC?"OBSERVED_WITNESS_REPORT":"NOT_APPLICABLE")+"\nfullM2=NOT_COMPLETE\n",StandardOpenOption.CREATE_NEW);
            System.out.println("REPLAYS="+exploration.tests.size()+" PARTIAL="+exploration.partial);
            report.complete(exploration.partial);
        }
    }
    private static void progress(Path output,String type,Map<String,Object> fields,long started) throws IOException {
        Map<String,Object> event=new TreeMap<>(fields);event.put("event",type);event.put("elapsedNanos",System.nanoTime()-started);
        Files.writeString(output.resolve("exploration-telemetry.jsonl"),RunReport.encode(event)+"\n",StandardOpenOption.APPEND);
    }
    private static List<String> reachableMissing(ControlFlowGraph graph,String start,List<String> missing) {
        if(!graph.nodes.containsKey(start))return List.of();
        Set<String> wanted=new HashSet<>(missing),seen=new HashSet<>(),found=new HashSet<>();
        ArrayDeque<String> queue=new ArrayDeque<>();queue.add(start);
        while(!queue.isEmpty()) {
            String nodeId=queue.remove();if(!seen.add(nodeId))continue;
            for(ControlFlowGraph.Edge edge:graph.nodes.get(nodeId).edges) {
                if(wanted.contains(edge.id))found.add(edge.id);
                if(!seen.contains(edge.target))queue.add(edge.target);
            }
        }
        List<String> result=new ArrayList<>(found);Collections.sort(result);return result;
    }
    private static void recordFailure(Path output,FailureLedger ledger,Stage boundary,Throwable failure) throws IOException {
        Path receipt=output.resolve("diagnostic-exception.txt");
        StringWriter raw=new StringWriter();failure.printStackTrace(new PrintWriter(raw));
        Files.writeString(receipt,raw.toString(),StandardOpenOption.CREATE_NEW);
        String message=String.valueOf(failure.getMessage());
        FailureCode code;
        String queryId=null;
        List<String> evidence=new ArrayList<>(List.of("diagnostic-exception.txt"));
        if(message.contains("SOLVER_REPLAY_PREFIX_MISMATCH")) {
            boolean sat=false;
            if(failure instanceof ConcolicExplorer.PrefixMismatch) {
                ConcolicExplorer.PrefixMismatch mismatch=(ConcolicExplorer.PrefixMismatch)failure;
                queryId="query-"+mismatch.queryId;
                Path queryPath=output.resolve(queryId);
                Path status=queryPath.resolve("status.txt");
                sat=Files.isRegularFile(status) && Files.readString(status).startsWith("SAT");
                if(sat) {
                    evidence.add(queryId+"/status.txt");
                    if(Files.isRegularFile(queryPath.resolve("constraints.smt2")))evidence.add(queryId+"/constraints.smt2");
                    if(Files.isRegularFile(queryPath.resolve("model.txt")))evidence.add(queryId+"/model.txt");
                }
                Map<String,Object> values=new TreeMap<>();
                Map<String,Object> typedModel=new TreeMap<>();
                for(Map.Entry<String,ModelValue> entry:mismatch.inputs.entrySet())
                    values.put(entry.getKey(),entry.getValue().sort+":"+entry.getValue().bits);
                for(Map.Entry<String,ModelValue> entry:mismatch.inputs.entrySet()) {
                    ModelValue value=entry.getValue();
                    if(value.sort==Sort.STRING_SEQ) {
                        List<Integer> units=new ArrayList<>();for(int i=0;i<value.text.length();i++)units.add((int)value.text.charAt(i));
                        typedModel.put(entry.getKey(),Map.of("sort",value.sort.name(),"units",units));
                    } else typedModel.put(entry.getKey(),Map.of("sort",value.sort.name(),"bits",Long.toString(value.bits)));
                }
                Files.writeString(output.resolve("prefix-replay.json"),RunReport.encode(Map.of(
                    "queryId",queryId,"expected",mismatch.expected,"actual",mismatch.actual,"concreteInput",values,"typedModel",typedModel,"replayKind","INTERPRETER"))+"\n",
                    StandardOpenOption.CREATE_NEW);
                evidence.add("prefix-replay.json");
                Files.writeString(output.resolve("prefix-input-graph.json"),ValueGraphJson.encode(mismatch.inputGraph)+"\n",StandardOpenOption.CREATE_NEW);
                evidence.add("prefix-input-graph.json");
            }
            code=sat && failure instanceof ConcolicExplorer.PrefixMismatch?FailureCode.SOL_005:FailureCode.DIA_002;
        } else if(failure instanceof JavaReplay.ProcessFailure) {
            JavaReplay.ProcessFailure process=(JavaReplay.ProcessFailure)failure;
            switch(process.kind) {
                case DEADLINE:case TIMEOUT:code=FailureCode.SYS_003;break;
                case CANCELLED:code=FailureCode.SYS_004;break;
                case START_FAILED:code=FailureCode.SYS_001;break;
                default:code=process.stage.equals("compile")?FailureCode.DRV_002:FailureCode.DRV_003;
            }
            for(String suffix:List.of("command.txt","receipt.txt","stdout.txt","stderr.txt")) {
                Path artifact=process.output.resolve(process.stage+"-"+suffix);
                if(Files.isRegularFile(artifact) && artifact.startsWith(output))evidence.add(output.relativize(artifact).toString());
            }
        } else if(message.startsWith("UNSUPPORTED_"))code=FailureCode.LOW_001;
        else if(message.contains("SOLVER_ERROR"))code=FailureCode.SOL_002;
        else if(message.contains("NON_BOOLEAN_CONSTRAINT") || message.contains("LITERAL_ARITY")
                || message.contains("VARIABLE_ARITY") || message.contains("OPERATOR_ARITY"))code=FailureCode.SYM_001;
        else if(message.contains("SORT") || message.contains("WIDTH_MISMATCH"))code=FailureCode.SYM_002;
        else if(message.contains("CONSTRAINT_BUILD"))code=FailureCode.SYM_003;
        else if(message.contains("SYMBOLIC_CONCRETE_DIVERGENCE"))code=FailureCode.SYM_004;
        else if(message.contains("STRING_MODEL_") || message.contains("MODEL_DECODE"))code=FailureCode.SOL_004;
        else if(message.contains("ARRAY_HEAP_MISSING"))code=FailureCode.MEM_001;
        else if(message.contains("REFERENCE_CONVERSION_TYPE") || message.contains("INPUT_GRAPH_TYPE"))code=FailureCode.MEM_002;
        else if(message.contains("ALIAS_INVARIANT"))code=FailureCode.MEM_003;
        else if(message.contains("STATE_LEAK_BETWEEN_PATHS"))code=FailureCode.MEM_004;
        else if(message.contains("CFG_STEP_GUARD") || message.contains("INVALID_CFG_EXECUTION"))code=FailureCode.CFG_004;
        else if(message.contains("INVALID_TYPED_MODEL_VALUE") || message.contains("REFERENCE_ELEMENT_RANGE"))code=FailureCode.MAT_001;
        else if(failure instanceof JavaReplay.DriverGenerationFailure)code=FailureCode.DRV_001;
        else if(message.contains("JAVA_COMPILE_FAILED"))code=FailureCode.DRV_002;
        else if(message.contains("JAVA_REPLAY_FAILED"))code=FailureCode.DRV_003;
        else if(message.contains("JAVA_BRANCH_TRACE_MISMATCH") || message.contains("JAVA_ARITHMETIC_TRACE_MISMATCH")
                || message.contains("JAVA_BOOLEAN_VALUE_TRACE_MISMATCH") || message.contains("JAVA_EVALUATION_ORDER_MISMATCH"))code=FailureCode.TRC_004;
        else if(message.contains("TRACE_MISSING") || boundary==Stage.TRACE && failure instanceof NoSuchFileException)code=FailureCode.TRC_002;
        else if(message.contains("JAVA_REPLAY_DEADLINE"))code=FailureCode.SYS_003;
        else if(failure instanceof InterruptedException || Thread.currentThread().isInterrupted())code=FailureCode.SYS_004;
        else if(message.contains("FRONTEND_DIAGNOSTICS"))code=FailureCode.FRT_001;
        else if(message.contains("UNRESOLVED_BINDING"))code=FailureCode.FRT_002;
        else if(boundary==Stage.LOWERING)code=message.startsWith("UNSUPPORTED_")?FailureCode.LOW_001:FailureCode.LOW_003;
        else if(boundary==Stage.CFG)code=FailureCode.CFG_001;
        else if(boundary==Stage.TRACE)code=FailureCode.TRC_001;
        else if(boundary==Stage.SOLVER)code=FailureCode.SOL_001;
        else if(boundary==Stage.SYSTEM)code=FailureCode.SYS_001;
        else if(message.contains("ARTIFACT_HASH_MISMATCH"))code=FailureCode.EVD_003;
        else if(message.contains("REQUIRED_ARTIFACT_MISSING"))code=FailureCode.EVD_005;
        else if(boundary==Stage.MATERIALIZATION)code=message.contains("INVALID_")?FailureCode.MAT_003:FailureCode.MAT_001;
        else if(failure instanceof IOException || failure instanceof java.io.UncheckedIOException)code=FailureCode.EVD_002;
        else code=FailureCode.SYS_002;
        if(code==FailureCode.TRC_004) {
            String expectedName=message.contains("ARITHMETIC")?"expected-arithmetic-trace.txt":
                message.contains("BOOLEAN")?"expected-boolean-value-trace.txt":
                message.contains("EVALUATION")?"expected-evaluation-trace.txt":"expected-control-trace.txt";
            String actualName=expectedName.equals("expected-control-trace.txt")?"branch-trace.txt":
                expectedName.substring("expected-".length());
            try(java.util.stream.Stream<Path> files=Files.walk(output)) {
                for(Path path:(Iterable<Path>)files.filter(p->p.getFileName().toString().equals(expectedName))::iterator) {
                    Path actual=path.getParent().resolve(actualName);
                    if(Files.isRegularFile(actual)) {
                        evidence.add(output.relativize(path).toString().replace('\\','/'));
                        evidence.add(output.relativize(actual).toString().replace('\\','/'));
                        break;
                    }
                }
            }
            if(evidence.size()<3)code=FailureCode.DIA_002;
        }
        if(code==FailureCode.SYS_003 || code==FailureCode.SYS_004) {
            Path system=output.resolve("system-receipt.txt");
            if(!Files.isRegularFile(system))Files.writeString(system,
                code==FailureCode.SYS_004?"cancelled=true\n":failure instanceof JavaReplay.ProcessFailure?
                    "replayBudgetMillis=60000\nprocessBudgetMillis=15000\nfailureKind="+((JavaReplay.ProcessFailure)failure).kind+"\n":
                    "jobBudgetMillis=120000\ndeadlineExceeded=true\n",
                StandardOpenOption.CREATE_NEW);
            evidence.add("system-receipt.txt");
        }
        if(code.stage==Stage.SOLVER || code.stage==Stage.SYMBOLIC_HEAP) {
            try(java.util.stream.Stream<Path> files=Files.walk(output)) {
                for(Path path:(Iterable<Path>)files.filter(p->p.getFileName().toString().equals("constraints-requested.txt"))::iterator)
                    evidence.add(output.relativize(path).toString().replace('\\','/'));
            }
        }
        for(jcat.reporting.FailureEvent event:ledger.events())
            if(event.code==code && event.verdict==Verdict.FAIL)return;
        String classification=code==FailureCode.DIA_002?"DIAGNOSTIC_INSUFFICIENT_EVIDENCE":
            code==FailureCode.LOW_001?"UNSUPPORTED":code.stage==Stage.SYSTEM || code==FailureCode.SOL_001?
            "SYSTEM_FAILURE":"PRODUCT_DEFECT";
        Verdict verdict=code==FailureCode.LOW_001?Verdict.UNSUPPORTED:
            code==FailureCode.DIA_002 || code==FailureCode.SYS_003 || code==FailureCode.SYS_004?Verdict.PARTIAL:Verdict.FAIL;
        ledger.append(code,verdict,classification,code==FailureCode.DIA_002?DiagnosticConfidence.INSUFFICIENT:
            DiagnosticConfidence.CONFIRMED,message,List.of(),evidence,null,queryId,
            Map.of("exceptionClass",failure.getClass().getName()));
    }
    private static void writePath(Method method,ConcolicExplorer.TestInput input,Path path) throws java.io.IOException {
        Files.writeString(path.resolve("input-parameters.json"),RunReport.encode(method.parameters.stream().map(p -> new TreeMap<>(Map.of("id",p.id,"name",p.name,"type",p.valueType.keyword))).collect(java.util.stream.Collectors.toList()))+"\n",StandardOpenOption.CREATE_NEW);
        List<String> values=new ArrayList<>();
        for(Parameter parameter:method.parameters)values.add(parameter.name+":"+parameter.valueType.keyword+"/"+parameter.sort+"="+input.inputs.get(parameter.id).bits);
        values.add("returnType="+(method.isVoid?"void":method.valueType.keyword));
        if(!input.outcome.partial)values.add("outcome="+(input.outcome.exception.isEmpty()?(method.isVoid?"void":Long.toString(input.outcome.value.bits)):input.outcome.exception));
        Files.write(path.resolve("values.txt"),values,StandardOpenOption.CREATE_NEW);
        List<String> typed=new ArrayList<>();
        boolean references=method.valueType.reference() || method.parameters.stream().anyMatch(p->p.valueType.reference());
        if(references) {
            ReferenceInputs referencesInput=new ReferenceInputs(method);
            // Completed replay owns pre/post graphs. Prefixes have no invocation.
            if(!input.outcome.partial)typed.add(ValueGraphJson.encode(referencesInput.postGraph(input.inputs,input.outcome)));
            else {
                Files.writeString(path.resolve("pre-input-graph.json"),ValueGraphJson.encode(referencesInput.preGraph(input.inputs))+"\n",StandardOpenOption.CREATE_NEW);
                typed.add(ValueGraphJson.encode(referencesInput.graph(input.inputs,null,input.outcome.heapNodes)));
            }
        }
        else {
            for(Parameter parameter:method.parameters)typed.add(PrimitiveCodec.encodeJson(parameter.javaType,input.inputs.get(parameter.id)));
            if(!input.outcome.partial && input.outcome.exception.isEmpty() && !method.isVoid)
                typed.add(PrimitiveCodec.encodeJson(method.returnType,new ModelValue(input.outcome.value.sort,input.outcome.value.bits)));
        }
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
        output.add("EXPR "+expr.source.nodeId+" "+expr.sort+" "+expr.op+" "+expr.variable+" "+expr.literal+" storage="+expr.valueType.keyword);
        for(Expr child:expr.args)dump(child,output);
    }
}
