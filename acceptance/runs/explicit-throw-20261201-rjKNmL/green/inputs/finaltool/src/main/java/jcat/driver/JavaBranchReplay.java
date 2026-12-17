package jcat.driver;

import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveIr.Expr;
import jcat.domain.ControlFlowGraph;
import jcat.domain.ConcolicExplorer.TestInput;
import jcat.frontend.BranchInstrumentation.Plan;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/** Compare selected control events from a fresh instrumented JVM, not model output. */
public final class JavaBranchReplay {
    public void verify(Method method,TestInput input,Plan plan,Path output,long deadline) throws Exception {
        // Select sites from the whole method, never from the path being checked:
        // otherwise a missing model event also removes its independent JVM oracle.
        Set<String> selected=new TreeSet<>();
        for(ControlFlowGraph.Node node:ControlFlowGraph.build(method,plan.coverage).nodes.values()) {
            if(node.decisionSource!=null)selected.add(node.decisionSource.nodeId);
            for(ControlFlowGraph.Edge edge:node.edges)
                if(edge.conditionSource!=null)selected.add(edge.conditionSource.nodeId);
            expressionSites(node.expression,selected);
        }
        selected.retainAll(plan.decisionIds);
        List<String> expected=input.outcome.decisions.stream().filter(d->selected.contains(d.nodeId))
            .map(d->d.nodeId+"="+d.taken).collect(Collectors.toList());
        List<String> arithmetic=input.outcome.decisions.stream().filter(d->plan.arithmeticIds.contains(d.nodeId))
            .map(d->d.nodeId+"="+d.taken).collect(Collectors.toList());
        List<String> booleans=input.outcome.decisions.stream().filter(d->plan.booleanValueIds.contains(d.nodeId))
            .map(d->d.nodeId+"="+d.taken).collect(Collectors.toList());
        List<String> evaluation=input.outcome.decisions.stream().filter(d->selected.contains(d.nodeId)
                || plan.arithmeticIds.contains(d.nodeId) || plan.booleanValueIds.contains(d.nodeId))
            .map(d->(selected.contains(d.nodeId)?"CONTROL":plan.arithmeticIds.contains(d.nodeId)?"ARITHMETIC":"BOOLEAN_VALUE")
                +"\t"+d.nodeId+"="+d.taken).collect(Collectors.toList());
        try {
            new JavaReplay().verify(method,input,plan.sourceRoot,output,deadline,(stage,complete)-> {
                if(stage==JavaReplay.Stage.REPLAY && !complete) {
                    try {
                        Files.writeString(output.resolve("branch-trace.txt"),"",StandardOpenOption.CREATE_NEW);
                        Files.writeString(output.resolve("arithmetic-trace.txt"),"",StandardOpenOption.CREATE_NEW);
                        Files.writeString(output.resolve("boolean-value-trace.txt"),"",StandardOpenOption.CREATE_NEW);
                        Files.writeString(output.resolve("evaluation-trace.txt"),"",StandardOpenOption.CREATE_NEW);
                    }
                    catch(IOException failure){throw new java.io.UncheckedIOException(failure);}
                }
            });
            Files.write(output.resolve("expected-control-trace.txt"),expected,StandardOpenOption.CREATE_NEW);
            Files.write(output.resolve("selected-control-sites.txt"),selected,StandardOpenOption.CREATE_NEW);
            List<String> actual=Files.readAllLines(output.resolve("branch-trace.txt"));
            // Never discard an actual event merely because the model has no
            // matching static/dynamic site. Extra or missing events both fail.
            if(!actual.equals(expected))throw new IOException("JAVA_BRANCH_TRACE_MISMATCH");
            Files.write(output.resolve("expected-arithmetic-trace.txt"),arithmetic,StandardOpenOption.CREATE_NEW);
            Files.write(output.resolve("selected-arithmetic-sites.txt"),new TreeSet<>(plan.arithmeticIds),StandardOpenOption.CREATE_NEW);
            List<String> actualArithmetic=Files.readAllLines(output.resolve("arithmetic-trace.txt"));
            if(!actualArithmetic.equals(arithmetic))throw new IOException("JAVA_ARITHMETIC_TRACE_MISMATCH");
            Files.write(output.resolve("arithmetic-evaluations.txt"),ordinals(actualArithmetic),StandardOpenOption.CREATE_NEW);
            Files.write(output.resolve("control-evaluations.txt"),ordinals(actual),StandardOpenOption.CREATE_NEW);
            Files.write(output.resolve("expected-boolean-value-trace.txt"),booleans,StandardOpenOption.CREATE_NEW);
            Files.write(output.resolve("selected-boolean-value-sites.txt"),new TreeSet<>(plan.booleanValueIds),StandardOpenOption.CREATE_NEW);
            List<String> actualBooleans=Files.readAllLines(output.resolve("boolean-value-trace.txt"));
            if(!actualBooleans.equals(booleans))throw new IOException("JAVA_BOOLEAN_VALUE_TRACE_MISMATCH");
            Files.write(output.resolve("expected-evaluation-trace.txt"),evaluation,StandardOpenOption.CREATE_NEW);
            List<String> actualEvaluation=Files.readAllLines(output.resolve("evaluation-trace.txt"));
            if(!actualEvaluation.equals(evaluation))throw new IOException("JAVA_EVALUATION_ORDER_MISMATCH");
            Files.write(output.resolve("evaluation-ordinals.txt"),ordinals(actualEvaluation),StandardOpenOption.CREATE_NEW);
            Files.writeString(output.resolve("trace-verdict.txt"),"PASS_SELECTED_CONTROL_EVENTS\n",StandardOpenOption.CREATE_NEW);
        } catch(Exception failure) {
            if(Files.isDirectory(output))Files.writeString(output.resolve("trace-verdict.txt"),"FAIL\n"+failure+"\n",StandardOpenOption.CREATE_NEW);
            throw failure;
        }
    }
    private static List<String> ordinals(List<String> events) {
        List<String> result=new ArrayList<>();
        for(int i=0;i<events.size();i++)result.add(i+"\t"+events.get(i));
        return result;
    }
    private static void expressionSites(Expr expression,Set<String> sites) {
        if(expression==null)return;
        if(expression.op.equals("?:"))sites.add(expression.source.nodeId);
        if(expression.op.equals("&&") || expression.op.equals("||"))
            for(int i=1;i<expression.args.size();i++)sites.add(expression.source.derived("short-circuit",i).nodeId);
        for(Expr child:expression.args)expressionSites(child,sites);
    }
}
