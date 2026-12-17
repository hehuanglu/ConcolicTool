package jcat.reporting;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import jcat.reporting.FailureCode.Stage;
import jcat.reporting.RunReport.Verdict;

/** One writer, one fresh run directory, append-only JSONL. */
public final class FailureLedger {
    private final Path output,file;
    private final String runId;
    private final List<FailureEvent> events=new ArrayList<>();
    private final StageTransitionPolicy policy=new StageTransitionPolicy();
    public FailureLedger(Path output,String runId) throws IOException {
        this.output=output.toAbsolutePath().normalize();this.runId=Objects.requireNonNull(runId);
        file=this.output.resolve("failure-events.jsonl");
        Files.writeString(file,"",StandardOpenOption.CREATE_NEW);
    }
    public String runId() {return runId;}
    public synchronized void stage(Stage stage,Verdict verdict) {policy.transition(stage,verdict);}
    public synchronized FailureEvent append(FailureCode code,Verdict verdict,String classification,
            DiagnosticConfidence confidence,String message,List<String> causes,List<String> paths,
            String inputId,String queryId,Map<String,Object> details) throws IOException {
        if(verdict==Verdict.PASS)throw new IllegalArgumentException("PASS_IS_NOT_FAILURE_EVENT");
        if(verdict==Verdict.NOT_RUN && causes.isEmpty())throw new IllegalArgumentException("NOT_RUN_NEEDS_CAUSE");
        for(String cause:causes)if(events.stream().noneMatch(e->e.eventId.equals(cause)))
            throw new IllegalArgumentException("UNKNOWN_CAUSE_EVENT: "+cause);
        for(String path:paths) {
            Path relative=Paths.get(path);
            Path resolved=output.resolve(relative).normalize();
            if(relative.isAbsolute() || !resolved.startsWith(output) || !Files.isRegularFile(resolved) || Files.isSymbolicLink(resolved))
                throw new IllegalArgumentException("INVALID_EVIDENCE_PATH: "+path);
        }
        Map<String,Object> evidence=new LinkedHashMap<>(details);evidence.put("artifactPaths",List.copyOf(paths));
        String id=runId+"/event-"+String.format(Locale.ROOT,"%03d",events.size());
        FailureEvent event=new FailureEvent(id,runId,inputId,queryId,code,verdict,classification,
            verdict==Verdict.FAIL?"ERROR":"WARNING",confidence,message,causes,evidence);
        Files.writeString(file,RunReport.encode(event.jsonValue())+"\n",StandardOpenOption.APPEND);
        events.add(event);if(verdict!=Verdict.NOT_RUN)policy.transition(code.stage,verdict);
        return event;
    }
    public synchronized List<FailureEvent> events() {return List.copyOf(events);}
    public synchronized Map<Stage,Verdict> stages() {return policy.snapshot();}
    public synchronized List<Map<String,Object>> canonicalEvents() {
        Map<String,Integer> ordinals=new HashMap<>();
        for(int i=0;i<events.size();i++)ordinals.put(events.get(i).eventId,i);
        List<Map<String,Object>> result=new ArrayList<>();
        for(FailureEvent event:events) {
            Map<String,Object> item=new LinkedHashMap<>();
            item.put("stage",event.code.stage.name());item.put("code",event.code.id);
            item.put("verdict",event.verdict.name());item.put("classification",event.classification);
            item.put("confidence",event.confidence.name());item.put("severity",event.severity);
            if(event.inputId!=null)item.put("inputId",event.inputId);
            if(event.queryId!=null)item.put("queryId",event.queryId);
            List<Integer> causes=new ArrayList<>();
            for(String cause:event.causeEventIds)causes.add(ordinals.get(cause));
            item.put("causeOrdinals",causes);
            Map<String,Object> evidence=new LinkedHashMap<>(event.evidence);
            evidence.remove("requestedOutput");
            item.put("evidence",evidence);result.add(item);
        }
        return List.copyOf(result);
    }
    public synchronized Map<String,Object> summary() {
        Map<String,Object> value=new LinkedHashMap<>(),counts=new TreeMap<>();
        for(FailureEvent event:events)counts.put(event.code.id,((Number)counts.getOrDefault(event.code.id,0)).intValue()+1);
        List<Map<String,Object>> notRun=new ArrayList<>();
        if(!events.isEmpty()) {
            String blocking=events.get(0).eventId;
            for(FailureEvent event:events)if(event.verdict==Verdict.FAIL || event.verdict==Verdict.UNSUPPORTED)
                blocking=event.eventId;
            for(Stage stage:Stage.values())if(policy.snapshot().get(stage)==Verdict.NOT_RUN)
                notRun.add(Map.of("stage",stage.name(),"causeEventIds",List.of(blocking)));
        }
        Map<String,String> stages=new LinkedHashMap<>();
        for(Stage stage:Stage.values())stages.put(stage.name(),policy.snapshot().get(stage).name());
        String primary=events.isEmpty()?null:events.get(0).eventId;
        for(FailureEvent event:events)if(event.verdict==Verdict.FAIL) {primary=event.eventId;break;}
        value.put("diagnosticSchemaVersion",1);value.put("runId",runId);
        value.put("primaryFailure",primary);
        value.put("failureCounts",counts);value.put("notRunCauses",notRun);value.put("diagnosticStages",stages);
        value.put("diagnosticStatus",stages.values().stream().allMatch("PASS"::equals) && events.isEmpty()?"PASS":
            stages.values().contains("FAIL")?"FAIL":stages.values().contains("UNSUPPORTED")?"UNSUPPORTED":"PARTIAL");
        return value;
    }
}
