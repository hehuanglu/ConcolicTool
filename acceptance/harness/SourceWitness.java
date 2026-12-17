package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import jcat.codec.PrimitiveCodec;
import java.nio.file.*;
import java.util.*;

/** Explicit source-oracle inputs supplement exploration; they are not solver-produced seeds. */
public final class SourceWitness {
    public static void main(String[] args) throws Exception {
        Path project=Paths.get(args[0]),src=project.resolve("src/main/java"),out=Paths.get(args[1]);Files.createDirectory(out);
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(src),List.of()),out.resolve("snapshot"));
        if(!parsed.index.usable())throw new AssertionError("ORIGINAL_SOURCE_DIAGNOSTICS");
        List<String> specifications=List.of("CfgControls#doFlow","CfgControls#forFlow","CfgControls#whileFlow","CfgControls#labeledLoop","CfgControls#shortCircuit",
            "ConditionConsumers#whileCondition","ConditionConsumers#doCondition","ConditionConsumers#forCondition",
            "ChainedLabels#forContinue","ChainedLabels#whileContinue","ChainedLabels#doContinue","ChainedLabels#forDeclContinue",
            "UninitializedLocals#forBlank","UninitializedLocals#loopBlank");
        for(String spec:specifications) {
            String[] names=spec.split("#");
            String id=parsed.index.methods.values().stream().filter(m->m.owner.equals(names[0]) && m.name.equals(names[1])).findFirst().get().bindingId;
            Method method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
            Path run=out.resolve(names[0]+"-"+names[1]);Files.createDirectory(run);
            ControlFlowGraph graph=ControlFlowGraph.build(method,ControlFlowGraph.Coverage.MCDC);
            Files.write(run.resolve("cfg-MCDC.txt"),graph.canonical());Files.write(run.resolve("cfg-source-map.txt"),parsed.registry.provenance(graph.sources()));
            Files.writeString(run.resolve("method.txt"),spec+"(I)I\n");
            List<ConcolicExplorer.TestInput> tests=new ArrayList<>();
            List<String> oracle=new ArrayList<>(List.of("inputOrigin=EXPLICIT_SOURCE_ORACLE;not-explorer-seed;not-solver-model", "review=ASSISTANT_UNDER_USER_DELEGATION"));
            for(int x:new int[]{0,1})oracle.add("x="+x+";expected="+expected(spec,x));
            Files.write(run.resolve("oracle-spec.txt"),oracle,StandardOpenOption.CREATE_NEW); // before model execution
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),
                out.resolve("snapshot"),out.resolve("snapshot/src/main/java"),run.resolve("instrumented-source"),ControlFlowGraph.Coverage.MCDC);
            for(int x:new int[]{0,1}) {
                Map<String,ModelValue> values=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
                PrimitiveExecution.Outcome result=PrimitiveExecution.run(method,graph,values);
                if(result.partial || !result.exception.isEmpty() || result.value.bits!=expected(spec,x))throw new AssertionError("SOURCE_ORACLE_MISMATCH:"+spec+":"+x);
                ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(values,result);tests.add(input);
                Path path=run.resolve("input-"+x);
                new JavaReplay().verify(method,input,out.resolve("snapshot/src/main/java"),path);
                new JavaBranchReplay().verify(method,input,plan,path.resolve("branch-replay"),System.nanoTime()+30_000_000_000L);
                List<String> trace=new ArrayList<>();result.decisions.forEach(d->trace.add(d.toString()));
                Files.write(path.resolve("model-decisions.txt"),trace);
                Files.write(path.resolve("cfg-edge-trace.txt"),result.cfgEdges);
                Files.write(path.resolve("typed-values.jsonl"),List.of(PrimitiveCodec.encodeJson(JavaPrimitive.INT,values.get(method.parameters.get(0).id)),
                    PrimitiveCodec.encodeJson(JavaPrimitive.INT,new ModelValue(Sort.INT32,result.value.bits))));
            }
            McDcReport evidence=McDcReport.analyze(graph,tests);
            Files.write(run.resolve("mcdc-witnesses.txt"),evidence.canonical());
            System.out.println("SOURCE_WITNESS="+spec+";inputs=2;pairs="+evidence.witnesses.size()+";missing="+evidence.missing.size());
        }
        System.out.println("ORIGINAL_AND_INSTRUMENTED_REPLAYS=28+28;EXPLICIT_SOURCE_ASSERTIONS=28");
    }
    private static int expected(String spec,int x) {
        switch(spec) {
            case "CfgControls#doFlow":case "CfgControls#whileFlow":case "ConditionConsumers#forCondition":return 3+x;
            case "CfgControls#forFlow":case "CfgControls#labeledLoop":case "ConditionConsumers#doCondition":return 2+x;
            case "CfgControls#shortCircuit":return x>0?12:10;
            case "ConditionConsumers#whileCondition":case "ChainedLabels#whileContinue":case "ChainedLabels#doContinue":return 5+x;
            case "ChainedLabels#forContinue":return 12+x;
            case "ChainedLabels#forDeclContinue":return 3+x;
            case "UninitializedLocals#forBlank":return 1+x;
            case "UninitializedLocals#loopBlank":return 2*x+1;
            default:throw new AssertionError("UNREVIEWED_SOURCE_ORACLE");
        }
    }
}
