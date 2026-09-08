package jcat.driver;

import jcat.domain.PrimitiveIr.Method;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.frontend.BranchInstrumentation.Plan;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/** Compare selected control events from a fresh instrumented JVM, not model output. */
public final class JavaBranchReplay {
    public void verify(Method method,TestInput input,Plan plan,Path output,long deadline) throws Exception {
        List<String> expected=input.outcome.decisions.stream().filter(d->plan.decisionIds.contains(d.nodeId))
            .map(d->d.nodeId+"="+d.taken).collect(Collectors.toList());
        try {
            new JavaReplay().verify(method,input,plan.sourceRoot,output,deadline,(stage,complete)-> {
                if(stage==JavaReplay.Stage.REPLAY && !complete) {
                    try {Files.writeString(output.resolve("branch-trace.txt"),"",StandardOpenOption.CREATE_NEW);}
                    catch(IOException failure){throw new java.io.UncheckedIOException(failure);}
                }
            });
            Files.write(output.resolve("expected-control-trace.txt"),expected,StandardOpenOption.CREATE_NEW);
            List<String> actual=Files.readAllLines(output.resolve("branch-trace.txt"));
            Set<String> expectedIds=expected.stream().map(line->line.substring(0,line.lastIndexOf('='))).collect(Collectors.toSet());
            List<String> relevant=actual.stream().filter(line->expectedIds.contains(line.substring(0,line.lastIndexOf('='))))
                .collect(Collectors.toList());
            if(!relevant.equals(expected))throw new IOException("JAVA_BRANCH_TRACE_MISMATCH");
            Files.writeString(output.resolve("trace-verdict.txt"),"PASS_SELECTED_CONTROL_EVENTS\n",StandardOpenOption.CREATE_NEW);
        } catch(Exception failure) {
            if(Files.isDirectory(output))Files.writeString(output.resolve("trace-verdict.txt"),"FAIL\n"+failure+"\n",StandardOpenOption.CREATE_NEW);
            throw failure;
        }
    }
}
