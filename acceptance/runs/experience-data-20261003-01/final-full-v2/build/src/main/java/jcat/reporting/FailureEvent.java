package jcat.reporting;

import java.util.*;
import jcat.reporting.RunReport.Verdict;

/** Immutable event payload; the ledger supplies sequence ID and run ID. */
public final class FailureEvent {
    public final String eventId,runId,inputId,queryId,message;
    public final FailureCode code;
    public final Verdict verdict;
    public final String classification,severity;
    public final DiagnosticConfidence confidence;
    public final List<String> causeEventIds;
    public final Map<String,Object> evidence;
    FailureEvent(String eventId,String runId,String inputId,String queryId,FailureCode code,
            Verdict verdict,String classification,String severity,DiagnosticConfidence confidence,
            String message,List<String> causes,Map<String,Object> evidence) {
        this.eventId=Objects.requireNonNull(eventId);this.runId=Objects.requireNonNull(runId);
        this.inputId=inputId;this.queryId=queryId;this.code=Objects.requireNonNull(code);
        this.verdict=Objects.requireNonNull(verdict);this.classification=Objects.requireNonNull(classification);
        this.severity=Objects.requireNonNull(severity);this.confidence=Objects.requireNonNull(confidence);
        this.message=Objects.requireNonNull(message);this.causeEventIds=List.copyOf(causes);
        @SuppressWarnings("unchecked") Map<String,Object> frozen=(Map<String,Object>)freeze(evidence);
        this.evidence=frozen;
    }
    private static Object freeze(Object value) {
        if(value instanceof Map) {
            Map<String,Object> result=new LinkedHashMap<>();
            for(Map.Entry<?,?> entry:((Map<?,?>)value).entrySet())
                result.put(Objects.requireNonNull(entry.getKey()).toString(),freeze(entry.getValue()));
            return Collections.unmodifiableMap(result);
        }
        if(value instanceof List) {
            List<Object> result=new ArrayList<>();
            for(Object item:(List<?>)value)result.add(freeze(item));
            return Collections.unmodifiableList(result);
        }
        if(value==null || value instanceof String || value instanceof Number || value instanceof Boolean)return value;
        throw new IllegalArgumentException("INVALID_DIAGNOSTIC_EVIDENCE_TYPE: "+value.getClass());
    }
    public Map<String,Object> jsonValue() {
        Map<String,Object> value=new LinkedHashMap<>();value.put("schemaVersion",1);
        value.put("eventId",eventId);value.put("runId",runId);
        if(inputId!=null)value.put("inputId",inputId);if(queryId!=null)value.put("queryId",queryId);
        value.put("stage",code.stage.name());value.put("code",code.id);value.put("verdict",verdict.name());
        value.put("classification",classification);value.put("severity",severity);
        value.put("confidence",confidence.name());value.put("message",message);
        value.put("causeEventIds",causeEventIds);value.put("evidence",evidence);
        value.put("detectorVersion","failure-taxonomy-v1");return value;
    }
}
