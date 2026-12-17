package jcat.reporting;

import jcat.codec.PrimitiveCodec;
import jcat.codec.ValueGraphJson;
import jcat.domain.ConcolicExplorer;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.ReferenceInputs;
import jcat.domain.SolverContract.ModelValue;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Writes structured IR and concrete or bounded path artifacts. */
public final class RunArtifacts {
    private RunArtifacts() {}

    public static void writeStructuredIr(Method method,Path output) throws IOException {
        List<String> ir=new ArrayList<>();
        dump(method.body,ir);
        Files.write(output.resolve("structured-ir.txt"),ir,StandardOpenOption.CREATE_NEW);
    }

    public static void writePath(Method method,ConcolicExplorer.TestInput input,Path path) throws java.io.IOException {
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
