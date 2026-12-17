package jcat.frontend;
import jcat.domain.*;
import jcat.domain.Semantics.*;
import java.nio.file.*;
import java.util.*;

/** Static exact-build CFG/selector/trace-plan manifest; never executes target. */
public final class ExperienceFreeze {
    public static void main(String[] args)throws Exception {
        Path project=Paths.get(args[0]),source=Paths.get(args[1]),out=Paths.get(args[3]);Files.createDirectory(out);
        JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),out.resolve("snapshot"));
        MethodRef ref=f.index.methods.values().stream().filter(m->m.signature().equals(args[2])).findFirst().orElseThrow(()->new IllegalArgumentException("UNKNOWN_SELECTOR"));
        SourceRef selected=f.index.methodSources.get(ref.bindingId);
        for(Diagnostic d:f.index.diagnostics)if(d.code.equals("JAVA_COMPILE_ERROR") || d.source==null || d.source.fileId.equals(selected.fileId)&&d.source.start>=selected.start&&d.source.start<selected.start+selected.length)
            throw new IllegalArgumentException("REQUIRED_FRONTEND_DIAGNOSTIC: "+d.code+" "+d.message);
        PrimitiveIr.Method method=new PrimitiveLowerer(f.registry).lower(selected);
        Map<String,Object> modes=new LinkedHashMap<>();
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(method,mode);List<String> edges=new ArrayList<>(),conditions=new ArrayList<>();
            for(ControlFlowGraph.Node node:graph.nodes.values())for(ControlFlowGraph.Edge edge:node.edges)if(edge.coverageGoal())edges.add(edge.id);
            for(ControlFlowGraph.DecisionGroup group:graph.decisionGroups.values())for(String condition:group.conditions)conditions.add(group.id+"\t"+condition);
            Files.write(out.resolve("cfg-"+mode+".txt"),graph.canonical(),StandardOpenOption.CREATE_NEW);
            new BranchInstrumentation().prepare(f.registry,selected,out.resolve("snapshot"),out.resolve("snapshot").resolve(project.relativize(source)),out.resolve("trace-"+mode),mode);
            modes.put(mode.toString(),ExperienceInventory.obj("edgeGoalIds",edges,"conditionGoalIds",conditions));
        }
        Files.writeString(out.resolve("plan.json"),ExperienceInventory.json(ExperienceInventory.obj("schemaVersion",1,"selector",ref.signature(),"bindingId",ref.bindingId,"modes",modes)),StandardOpenOption.CREATE_NEW);
        System.out.println("STATIC_SELECTOR_CFG_TRACE_PLAN_READY");
    }
}
