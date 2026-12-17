package jcat.driver;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.domain.SolverContract.*;
import jcat.codec.PrimitiveCodec;
import jcat.codec.ValueGraphCodec;
import jcat.codec.ValueGraphJson;
import jcat.domain.ReferenceInputs;
import jcat.domain.ValueGraph;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Emits typed literals and calls unchanged original source; no solver-text parsing. */
public final class JavaReplay {
    public static final class DriverGenerationFailure extends IOException {
        public DriverGenerationFailure(IOException cause) {super("JAVA_DRIVER_GENERATION_FAILED",cause);}
    }
    public enum Stage { MATERIALIZATION, COMPILE, REPLAY }
    public interface Observer { void stage(Stage stage,boolean complete); }
    public void verify(Method method,TestInput input,Path originalSourceRoot,Path output) throws Exception {
        verify(method,input,originalSourceRoot,output,System.nanoTime()+30_000_000_000L);
    }
    public void verify(Method method,TestInput input,Path originalSourceRoot,Path output,long deadlineNanos) throws Exception {
        verify(method,input,originalSourceRoot,output,deadlineNanos,(stage,complete) -> {});
    }
    public void verify(Method method,TestInput input,Path originalSourceRoot,Path output,long deadlineNanos,Observer observer) throws Exception {
        long materializationStart=System.nanoTime();
        observer.stage(Stage.MATERIALIZATION,false);
        Files.createDirectory(output);
        Path classes=output.resolve("classes");Files.createDirectory(classes);
        boolean references=method.valueType.reference() || method.parameters.stream().anyMatch(p->p.valueType.reference());
        if(input.outcome.partial)throw new IllegalArgumentException("PARTIAL_OUTCOME_NOT_REPLAYABLE");
        ReferenceInputs referenceInputs=new ReferenceInputs(method);
        ValueGraph pre=referenceInputs.preGraph(input.inputs);
        ValueGraph post=referenceInputs.postGraph(input.inputs,input.outcome);
        ValueGraphCodec.Source graph=ValueGraphCodec.source(pre);
        String declarations=graph!=null?graph.declarations:"";
        List<String> arguments=new ArrayList<>();
        for(int i=0;i<method.parameters.size();i++) {
            Parameter p=method.parameters.get(i);String name="jcatArg"+i;
            declarations+=p.valueType.keyword+" "+name+"="+graph.roots.get(p.id)+";";
            arguments.add(name);
        }
        String args=String.join(",",arguments);
        Set<String> uncheckedAliases=new TreeSet<>();
        if(references && input.outcome.exception.isEmpty() && input.outcome.value!=null
                && input.outcome.value.reference!=null && !input.outcome.value.reference.identitySupported)
            uncheckedAliases.add("$outcome");
        {
            Files.writeString(output.resolve("pre-input-graph.json"),(pre==null?"{\"schemaVersion\":1,\"roots\":{},\"nodes\":{}}":ValueGraphJson.encode(pre))+"\n",StandardOpenOption.CREATE_NEW);
            Files.writeString(output.resolve("expected-post-graph.json"),ValueGraphJson.encode(post)+"\n",StandardOpenOption.CREATE_NEW);
            Files.writeString(output.resolve("replay-contract.json"),ReplayContract.expectedInvocation(post,uncheckedAliases,input.outcome.exception,method.isVoid?"void":method.valueType.keyword)+"\n",StandardOpenOption.CREATE_NEW);
            Files.writeString(output.resolve("pre-input-contract.json"),(pre==null?ReplayObservation.observe(Map.of(),Map.of(),Set.of(),""):
                ReplayContract.expected(pre,Set.of(),""))+"\n",StandardOpenOption.CREATE_NEW);
            declarations+="java.util.Map<String,String> jcatPreTypes=new java.util.TreeMap<>();java.util.Map<String,Object> jcatPreRoots=new java.util.TreeMap<>();";
            for(int i=0;i<method.parameters.size();i++) {
                Parameter p=method.parameters.get(i);
                declarations+="jcatPreTypes.put("+ReplayObservation.quote(p.id)+","+ReplayObservation.quote(p.valueType.keyword)+");jcatPreRoots.put("+ReplayObservation.quote(p.id)+",jcatArg"+i+");";
            }
            declarations+="java.nio.file.Files.writeString(java.nio.file.Paths.get(\"actual-pre-state.json\"),jcat.driver.ReplayObservation.observe(jcatPreTypes,jcatPreRoots,java.util.Set.of(),\"\")+\"\\n\",java.nio.file.StandardOpenOption.CREATE_NEW);";
        }
        int packageLastDot=method.packageName.lastIndexOf('.');
        int ownerLastDot=method.owner.lastIndexOf('.');
        String packageSimple=method.packageName.substring(packageLastDot+1);
        String ownerSimple=method.owner.substring(ownerLastDot+1);
        // Within package addDigits, addDigits.addDigits is parsed as a nested class
        // reference rather than the package-qualified top-level class.
        String owner=!method.packageName.isEmpty() && method.owner.startsWith(method.packageName+".") && packageSimple.equals(ownerSimple) ?
            method.owner.substring(method.packageName.length()+1) : method.owner;
        String setup=method.isStatic?"":owner+" jcatInstance=new "+owner+"();";
        String receiver=method.isStatic?owner:"jcatInstance";
        String call=receiver+"."+method.name+"("+args+")";
        // Measure only the single target invocation (including first class initialization).
        // Keep telemetry outside stdout and canonical semantic artifacts.
        String timing="finally {long jcatElapsed=System.nanoTime()-jcatStart;"
            +"java.nio.file.Files.writeString(java.nio.file.Paths.get(\"target-time-nanos.txt\"),"
            +"Long.toString(jcatElapsed)+\"\\n\",java.nio.file.StandardOpenOption.CREATE_NEW);}";
        String assertion;
        {
            if(!input.outcome.exception.isEmpty() && !Set.of("java.lang.ArithmeticException","java.lang.NullPointerException",
                    "java.lang.ArrayIndexOutOfBoundsException","java.lang.NegativeArraySizeException",
                    "java.lang.StringIndexOutOfBoundsException","java.lang.IndexOutOfBoundsException",
                    "java.lang.IllegalArgumentException").contains(input.outcome.exception))
                throw new IllegalArgumentException("UNSUPPORTED_TARGET_EXCEPTION");
            if(method.isVoid && input.outcome.value!=null)throw new IllegalArgumentException("VOID_OUTCOME_HAS_VALUE");
            StringBuilder observation=new StringBuilder("java.util.Map<String,String> jcatTypes=new java.util.TreeMap<>();java.util.Map<String,Object> jcatRoots=new java.util.TreeMap<>();");
            for(int i=0;i<method.parameters.size();i++) {
                Parameter p=method.parameters.get(i);
                observation.append("jcatTypes.put(").append(ReplayObservation.quote(p.id)).append(',').append(ReplayObservation.quote(p.valueType.keyword))
                    .append(");jcatRoots.put(").append(ReplayObservation.quote(p.id)).append(",jcatArg").append(i).append(");");
            }
            if(!method.isVoid)observation.append("if(jcatFailure==null){jcatTypes.put(\"$outcome\",")
                .append(ReplayObservation.quote(method.valueType.keyword)).append(");jcatRoots.put(\"$outcome\",jcatActual);}");
            String ignored=uncheckedAliases.isEmpty()?"java.util.Set.of()":"java.util.Set.of(\"$outcome\")";
            observation.append("String jcatObservation=jcat.driver.ReplayObservation.observeInvocation(jcatTypes,jcatRoots,").append(ignored)
                .append(",jcatFailure==null?\"\":jcatFailure.getClass().getName(),").append(ReplayObservation.quote(method.isVoid?"void":method.valueType.keyword)).append(");java.nio.file.Files.writeString(java.nio.file.Paths.get(\"actual-post-state.json\"),jcatObservation+\"\\n\",java.nio.file.StandardOpenOption.CREATE_NEW);");
            assertion="Object jcatActual=null;RuntimeException jcatFailure=null;long jcatStart=System.nanoTime();try {"
                +(method.isVoid?call:"jcatActual="+call)+";}catch(RuntimeException failure){jcatFailure=failure;}"+timing+observation;
        }
        Path driver=output.resolve("JcatReplay.java");
        String packageHeader=method.packageName.isEmpty()?"":"package "+method.packageName+";";
        try {
            Files.writeString(driver,packageHeader+"public class JcatReplay {public static void main(String[] args) throws Exception {"+declarations+setup+assertion+"System.out.println(\""+"JAVA_TARGET_EXECUTED"+"\");}}\n",StandardOpenOption.CREATE_NEW);
        }catch(IOException failure) {throw new DriverGenerationFailure(failure);}
        jcat.reporting.PhaseMetrics.add("materializationAndDriverIO",materializationStart);
        observer.stage(Stage.MATERIALIZATION,true);
        observer.stage(Stage.COMPILE,false);
        String observationClasses=Paths.get(ReplayObservation.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        List<String> compile=new ArrayList<>(List.of("javac","--release","11","-proc:none","-d",classes.toString()));
        compile.addAll(List.of("-cp",observationClasses));
        try(java.util.stream.Stream<Path> files=Files.walk(originalSourceRoot)) {
            compile.addAll(files.filter(p -> p.toString().endsWith(".java")).sorted().map(Path::toString).collect(Collectors.toList()));
        }
        compile.add(driver.toString());
        command(compile,output,"compile",deadlineNanos);
        observer.stage(Stage.COMPILE,true);
        observer.stage(Stage.REPLAY,false);
        command(List.of("java","-cp",classes+java.io.File.pathSeparator+observationClasses,method.packageName.isEmpty()?"JcatReplay":method.packageName+".JcatReplay"),output,"replay",deadlineNanos);
        {
            boolean same=Files.readString(output.resolve("pre-input-contract.json")).equals(Files.readString(output.resolve("actual-pre-state.json")))
                && Files.readString(output.resolve("replay-contract.json")).equals(Files.readString(output.resolve("actual-post-state.json")));
            Files.writeString(output.resolve("post-state-verdict.txt"),same?"PASS_TYPED_POST_STATE_AND_SUPPORTED_ALIAS\n":"FAIL_TYPED_POST_STATE_OR_ALIAS\n",StandardOpenOption.CREATE_NEW);
            if(!same)throw new IOException("JAVA_REPLAY_FAILED: POST_STATE_OR_ALIAS_MISMATCH: "+output);
        }
        observer.stage(Stage.REPLAY,true);
    }
    public static String literal(ModelValue value) {
        if(value==null)throw new IllegalArgumentException("MISSING_MODEL_VALUE");
        if(value.sort==Sort.BOOL) {
            if(value.bits!=0 && value.bits!=1)throw new IllegalArgumentException("INVALID_BOOLEAN");
            return value.bits==1?"true":"false";
        }
        if(value.sort==Sort.INT32 && value.bits==(int)value.bits)return Integer.toString((int)value.bits);
        if(value.sort==Sort.INT64)return Long.toString(value.bits)+"L";
        throw new IllegalArgumentException("UNSUPPORTED_MODEL_VALUE");
    }
    public static String literal(Parameter parameter,ModelValue value) {
        if(!parameter.javaType.accepts(value))throw new IllegalArgumentException("INVALID_TYPED_MODEL_VALUE: "+parameter.name);
        return PrimitiveCodec.javaLiteral(parameter.javaType,value);
    }
    public enum ProcessFailureKind { DEADLINE, TIMEOUT, CANCELLED, EXIT_NONZERO, START_FAILED }
    public static final class ProcessFailure extends IOException {
        public final String stage;
        public final ProcessFailureKind kind;
        public final Path output;
        ProcessFailure(String stage,ProcessFailureKind kind,Path output,Throwable cause) {
            super("JAVA_"+stage.toUpperCase()+"_FAILED: "+kind+": "+output,cause);
            this.stage=stage;this.kind=kind;this.output=output;
        }
    }
    void command(List<String> command,Path output,String stage,long deadlineNanos) throws Exception {
        long start=System.nanoTime();
        Files.write(output.resolve(stage+"-command.txt"),command,StandardOpenOption.CREATE_NEW);
        long remaining=deadlineNanos-System.nanoTime();
        if(remaining<=0 || Thread.currentThread().isInterrupted()) {
            ProcessFailureKind kind=Thread.currentThread().isInterrupted()?ProcessFailureKind.CANCELLED:ProcessFailureKind.DEADLINE;
            processReceipt(output,stage,start,"NOT_STARTED",false,kind.name());
            throw new ProcessFailure(stage,kind,output,null);
        }
        Process process;
        try {process=new ProcessBuilder(command).directory(output.toFile())
                .redirectOutput(output.resolve(stage+"-stdout.txt").toFile()).redirectError(output.resolve(stage+"-stderr.txt").toFile()).start();}
        catch(IOException cause) {
            processReceipt(output,stage,start,"NOT_STARTED",false,"START_FAILED");
            throw new ProcessFailure(stage,ProcessFailureKind.START_FAILED,output,cause);
        }
        boolean finished=false,cancelled=false;
        try {finished=process.waitFor(Math.min(15_000_000_000L,remaining),TimeUnit.NANOSECONDS);}
        catch(InterruptedException interrupted) {cancelled=true;}
        finally {
            if(!finished){process.descendants().forEach(ProcessHandle::destroyForcibly);process.destroyForcibly();process.waitFor();}
            processReceipt(output,stage,start,Integer.toString(process.exitValue()),finished,
                cancelled?"CANCELLED":!finished?"TIMEOUT":process.exitValue()!=0?"EXIT_NONZERO":"NONE");
        }
        if(cancelled)Thread.currentThread().interrupt();
        if(!finished || process.exitValue()!=0)throw new ProcessFailure(stage,cancelled?ProcessFailureKind.CANCELLED:
            !finished?ProcessFailureKind.TIMEOUT:ProcessFailureKind.EXIT_NONZERO,output,null);
    }
    private static void processReceipt(Path output,String stage,long start,String exit,boolean finished,String kind) throws IOException {
        Files.writeString(output.resolve(stage+"-receipt.txt"),"exit="+exit+"\nfinished="+finished+"\nstage="+stage
            +"\nfailureKind="+kind+"\nelapsedNanos="+(System.nanoTime()-start)+"\n",StandardOpenOption.CREATE_NEW);
    }
}
