package jcat.driver;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.domain.SolverContract.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Emits typed literals and calls unchanged original source; no solver-text parsing. */
public final class JavaReplay {
    public enum Stage { MATERIALIZATION, COMPILE, REPLAY }
    public interface Observer { void stage(Stage stage,boolean complete); }
    public void verify(Method method,TestInput input,Path originalSourceRoot,Path output) throws Exception {
        verify(method,input,originalSourceRoot,output,System.nanoTime()+30_000_000_000L);
    }
    public void verify(Method method,TestInput input,Path originalSourceRoot,Path output,long deadlineNanos) throws Exception {
        verify(method,input,originalSourceRoot,output,deadlineNanos,(stage,complete) -> {});
    }
    public void verify(Method method,TestInput input,Path originalSourceRoot,Path output,long deadlineNanos,Observer observer) throws Exception {
        observer.stage(Stage.MATERIALIZATION,false);
        Files.createDirectory(output);
        Path classes=output.resolve("classes");Files.createDirectory(classes);
        String args=method.parameters.stream().map(p -> literal(p,input.inputs.get(p.id))).collect(Collectors.joining(","));
        String call=method.owner+"."+method.name+"("+args+")";
        String assertion;
        if(input.outcome.exception.isEmpty()) {
            String expected=literal(new ModelValue(input.outcome.value.sort,input.outcome.value.bits));
            assertion="if ("+call+" != ("+expected+")) throw new AssertionError(\"REPLAY_MISMATCH\");";
        } else {
            if(!input.outcome.exception.equals("java.lang.ArithmeticException"))throw new IllegalArgumentException("UNSUPPORTED_TARGET_EXCEPTION");
            assertion="boolean caught=false; try {"+call+";} catch (ArithmeticException expected) {caught=true;} if(!caught) throw new AssertionError(\"EXPECTED_ARITHMETIC_EXCEPTION\");";
        }
        Path driver=output.resolve("JcatReplay.java");
        Files.writeString(driver,"public class JcatReplay {public static void main(String[] args) {"+assertion+"System.out.println(\"JAVA_REPLAY_PASS\");}}\n",StandardOpenOption.CREATE_NEW);
        observer.stage(Stage.MATERIALIZATION,true);
        observer.stage(Stage.COMPILE,false);
        List<String> compile=new ArrayList<>(List.of("javac","--release","11","-proc:none","-d",classes.toString()));
        try(java.util.stream.Stream<Path> files=Files.walk(originalSourceRoot)) {
            compile.addAll(files.filter(p -> p.toString().endsWith(".java")).sorted().map(Path::toString).collect(Collectors.toList()));
        }
        compile.add(driver.toString());
        command(compile,output,"compile",deadlineNanos);
        observer.stage(Stage.COMPILE,true);
        observer.stage(Stage.REPLAY,false);
        command(List.of("java","-cp",classes.toString(),"JcatReplay"),output,"replay",deadlineNanos);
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
        String literal=literal(value);
        return parameter.javaType.narrow()?"("+parameter.javaType.keyword+")("+literal+")":literal;
    }
    private void command(List<String> command,Path output,String stage,long deadlineNanos) throws Exception {
        long start=System.nanoTime();
        Files.write(output.resolve(stage+"-command.txt"),command,StandardOpenOption.CREATE_NEW);
        long remaining=deadlineNanos-System.nanoTime();
        if(remaining<=0)throw new IOException("JAVA_REPLAY_DEADLINE");
        Process process=new ProcessBuilder(command).directory(output.toFile())
                .redirectOutput(output.resolve(stage+"-stdout.txt").toFile()).redirectError(output.resolve(stage+"-stderr.txt").toFile()).start();
        boolean finished=false;
        try {finished=process.waitFor(Math.min(15_000_000_000L,remaining),TimeUnit.NANOSECONDS);}
        finally {
            if(!finished){process.descendants().forEach(ProcessHandle::destroyForcibly);process.destroyForcibly();process.waitFor();}
            Files.writeString(output.resolve(stage+"-receipt.txt"),"exit="+process.exitValue()+"\nfinished="+finished+"\nelapsedNanos="+(System.nanoTime()-start)+"\n",StandardOpenOption.CREATE_NEW);
        }
        if(!finished || process.exitValue()!=0)throw new IOException("JAVA_"+stage.toUpperCase()+"_FAILED: "+output);
    }
}
