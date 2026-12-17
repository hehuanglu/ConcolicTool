package jcat.reporting;

import jcat.codec.ValueGraphJson;
import jcat.domain.ConcolicExplorer;
import jcat.domain.SolverContract.ModelValue;
import jcat.domain.SolverContract.Sort;
import jcat.driver.JavaReplay;
import jcat.reporting.FailureCode.Stage;
import jcat.reporting.RunReport.Verdict;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.*;
import java.util.*;

/** Classifies pipeline failures and records the artifacts supporting each diagnostic. */
public final class RunDiagnostics {
    private RunDiagnostics() {}

    public static void recordFailure(Path output,FailureLedger ledger,Stage boundary,Throwable failure) throws IOException {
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
    public static void recordOutputCreationFailure(Path requested,String method,int maxPaths,String algorithmId,IOException failure) {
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
}
