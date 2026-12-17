package jcat.reporting;

import java.util.*;
import jcat.domain.SolverContract;
import jcat.driver.JavaReplay;

/** Worker-local evidence accumulator. Output replay is never a coverage certificate. */
public final class RunReport {
    public enum Verdict { NOT_RUN, PASS, FAIL, PARTIAL, UNSUPPORTED }
    private final List<Map<String,Object>> queries=new ArrayList<>(), inputs=new ArrayList<>();
    private final List<Map<String,Object>> boundedPaths=new ArrayList<>();
    private final List<String> diagnostics=new ArrayList<>();
    private final String method;
    private final int maxPaths;
    private Map<String,Object> current;
    private String activeStage="";
    private boolean solverOpening,solverFailed;
    private Verdict process=Verdict.NOT_RUN;
    private String exploration="NOT_COMPLETED";
    private String explorationStopReason="NONE";
    private String explorationAlgorithm=jcat.domain.exploration.ExplorationAlgorithms.PREFIX_NEGATION;
    public void explorationAlgorithm(String id){jcat.domain.exploration.ExplorationAlgorithms.defaults().select(id);explorationAlgorithm=id;}
    public void explorationStopReason(String reason) {explorationStopReason=Objects.requireNonNull(reason);}
    private Map<String,Object> coverage=Map.of("status",Verdict.NOT_RUN);
    private FailureLedger diagnosticLedger;
    public RunReport(String method) {this(method,100);}
    public RunReport(String method,int maxPaths) {this.method=Objects.requireNonNull(method);this.maxPaths=maxPaths;}
    public void diagnosticLedger(FailureLedger ledger) {this.diagnosticLedger=Objects.requireNonNull(ledger);}
    public void solverOpening() {solverOpening=true;}
    public void solverReady() {solverOpening=false;}
    public void query(int id,SolverContract.Result result) {
        if(id!=queries.size())throw new IllegalArgumentException("QUERY_ORDER");
        Map<String,Object> query=new LinkedHashMap<>();query.put("id","query-"+id);
        query.put("status",result.status.name());query.put("diagnostic",result.diagnostic);queries.add(query);
    }
    public void startInput(int id,int queryId,String outcome) {
        if(current!=null || id!=inputs.size())throw new IllegalStateException("INPUT_ORDER");
        String producer=producer(queryId);
        current=new LinkedHashMap<>();current.put("id","input-"+id);current.put("producer",producer);
        current.put("outcome",outcome);current.put("process",Verdict.NOT_RUN);current.put("solver",queryId<0?Verdict.NOT_RUN:Verdict.PASS);
        current.put("materialization",Verdict.NOT_RUN);current.put("compile",Verdict.NOT_RUN);current.put("replay",Verdict.NOT_RUN);
        current.put("branchTrace",Verdict.NOT_RUN);
        inputs.add(current);
    }
    private String producer(int queryId) {
        if(queryId < -1 || queryId>=0 && (queryId>=queries.size() || !queries.get(queryId).get("status").equals("SAT")))
            throw new IllegalArgumentException("INPUT_WITHOUT_SAT_PRODUCER");
        return queryId<0?"seed":"query-"+queryId;
    }
    public void boundedInput(int id,int queryId,String node) {
        boundedInput(id,queryId,node,"LOOP_BOUND");
    }
    public void boundedInput(int id,int queryId,String node,String reason) {
        if(current!=null || id!=boundedPaths.size() || node.isEmpty())throw new IllegalStateException("INVALID_BOUNDED_PATH");
        if(!Set.of("LOOP_BOUND","CONTAINER_BOUND","INTERNAL_HEAP_BOUND","STRING_BOUND","CALL_DEPTH_BOUND").contains(reason))throw new IllegalArgumentException("INVALID_BOUND_REASON");
        Map<String,Object> path=new LinkedHashMap<>();path.put("id","bounded-"+id);path.put("producer",producer(queryId));
        path.put("reason",reason);path.put("boundNode",node);path.put("process",Verdict.PARTIAL);
        path.put("solver",queryId<0?Verdict.NOT_RUN:Verdict.PASS);
        for(String stage:List.of("materialization","compile","replay","branchTrace","driver","oracle"))path.put(stage,Verdict.NOT_RUN);
        boundedPaths.add(path);
    }
    public void traceStarted() {
        if(current==null || current.get("replay")!=Verdict.PASS)throw new IllegalStateException("TRACE_BEFORE_ORIGINAL_REPLAY");
        current.put("branchTrace",Verdict.PARTIAL);
    }
    public void traceComplete() {
        if(current==null || current.get("branchTrace")!=Verdict.PARTIAL)throw new IllegalStateException("TRACE_NOT_STARTED");
        current.put("branchTrace",Verdict.PASS);
    }
    public void stage(JavaReplay.Stage stage,boolean complete) {
        if(current==null)throw new IllegalStateException("STAGE_WITHOUT_INPUT");
        String name=stage.name().toLowerCase(Locale.ROOT);
        if(complete) {
            if(!activeStage.equals(name))throw new IllegalStateException("STAGE_ORDER");
            current.put(name,Verdict.PASS);activeStage="";
        } else {
            if(!activeStage.isEmpty() || current.get(name)!=Verdict.NOT_RUN)throw new IllegalStateException("STAGE_ORDER");
            activeStage=name;current.put(name,Verdict.PARTIAL);
        }
    }
    public void inputComplete() {
        if(current==null || current.get("replay")!=Verdict.PASS)throw new IllegalStateException("INPUT_NOT_REPLAYED");
        current.put("process",Verdict.PASS);current=null;activeStage="";
    }
    public void complete(boolean partial) {
        if(current!=null)throw new IllegalStateException("UNFINISHED_INPUT");
        process=Verdict.PASS;exploration=partial?"PARTIAL":explorationAlgorithm.equals(jcat.domain.exploration.ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED)?explorationStopReason:"EXHAUSTED_MODEL_ALTERNATIVES";
    }
    public void coverage(int total,List<String> missing,List<String> missingMcdc,boolean bounded) {
        if(total<0 || missing.size()>total || new HashSet<>(missing).size()!=missing.size())
            throw new IllegalArgumentException("INVALID_COVERAGE_GOALS");
        coverage=new LinkedHashMap<>();
        coverage.put("status",bounded || !missing.isEmpty() || !missingMcdc.isEmpty()?Verdict.PARTIAL:Verdict.PASS);
        coverage.put("scope","observed-CFG-edge-and-masking-pair-witnesses;not-semantic-certification");
        coverage.put("totalEdgeGoals",total);coverage.put("witnessedEdgeGoals",total-missing.size());
        coverage.put("unwitnessedEdgeIds",List.copyOf(missing));coverage.put("missingMcdcConditions",List.copyOf(missingMcdc));
        coverage.put("bounded",bounded);coverage.put("infeasibilityProof","NOT_PRODUCED");
    }
    public void failed(Throwable failure) {
        String message=String.valueOf(failure.getMessage());diagnostics.add(failure.getClass().getName()+": "+message);
        process=message.startsWith("UNSUPPORTED_")?Verdict.UNSUPPORTED:Verdict.FAIL;
        if(solverOpening)solverFailed=true;
        if(current!=null) {
            current.put("process",Verdict.FAIL);
            if(current.get("branchTrace")==Verdict.PARTIAL)current.put("branchTrace",Verdict.FAIL);
            if(!activeStage.isEmpty())current.put(activeStage,Verdict.FAIL);
        }
    }
    private Verdict solver() {
        if(solverFailed || queries.stream().anyMatch(q -> q.get("status").equals("ERROR")))return Verdict.FAIL;
        if(queries.stream().anyMatch(q -> q.get("status").equals("UNKNOWN")))return Verdict.PARTIAL;
        return queries.isEmpty()?Verdict.NOT_RUN:Verdict.PASS;
    }
    private Verdict driver(Map<String,Object> input) {
        Verdict compile=(Verdict)input.get("compile"),replay=(Verdict)input.get("replay");
        if(compile==Verdict.FAIL || replay==Verdict.FAIL)return Verdict.FAIL;
        if(replay==Verdict.PASS)return Verdict.PASS;
        return compile==Verdict.NOT_RUN?Verdict.NOT_RUN:Verdict.PARTIAL;
    }
    private Verdict oracle(Map<String,Object> input) {
        Verdict replay=(Verdict)input.get("replay");
        return replay==Verdict.FAIL || input.get("branchTrace")==Verdict.FAIL?Verdict.FAIL:replay==Verdict.PASS?Verdict.PARTIAL:Verdict.NOT_RUN;
    }
    private Verdict aggregate(String field) {
        if(inputs.isEmpty())return Verdict.NOT_RUN;
        List<Object> values=new ArrayList<>();
        for(Map<String,Object> input:inputs)values.add(field.equals("driver")?driver(input):field.equals("oracle")?oracle(input):input.get(field));
        if(values.contains(Verdict.FAIL))return Verdict.FAIL;
        if(values.stream().allMatch(v -> v==Verdict.NOT_RUN))return Verdict.NOT_RUN;
        return values.stream().allMatch(v -> v==Verdict.PASS)?Verdict.PASS:Verdict.PARTIAL;
    }
    private Map<String,Object> value() {
        Map<String,Object> root=new LinkedHashMap<>(),stages=new LinkedHashMap<>();
        root.put("explorationSchemaVersion",1);root.put("explorationAlgorithm",explorationAlgorithm);root.put("algorithmRevision",jcat.domain.exploration.ExplorationAlgorithms.describe(explorationAlgorithm).get("algorithmRevision"));
        root.put("schemaVersion",1);root.put("schema","jcat-m2-stage-report");root.put("method",method);
        root.put("pathLimit",maxPaths);root.put("jobBudgetMillis",120000);root.put("budgetPolicy","EXPLORATION_120S_REPLAY_60S_V1");root.put("explorationStopReason",explorationStopReason);root.put("queryBudgetMillis",5000);root.put("seed",0);
        root.put("fullM2","INCOMPLETE");root.put("originalBranchTrace",inputs.stream().anyMatch(i->i.get("branchTrace")==Verdict.PASS)?"PARTIAL_CONTROL_DECISIONS":"NOT_PRODUCED");root.put("exploration",exploration);
        stages.put("process",process);stages.put("solver",solver());stages.put("materialization",aggregate("materialization"));
        stages.put("driver",aggregate("driver"));stages.put("oracle",aggregate("oracle"));root.put("stages",stages);
        List<Map<String,Object>> paths=new ArrayList<>();
        for(Map<String,Object> input:inputs) {Map<String,Object> copy=new LinkedHashMap<>(input);copy.put("driver",driver(input));copy.put("oracle",oracle(input));paths.add(copy);}
        root.put("queries",queries);root.put("inputs",paths);
        root.put("boundedPathContract","CFG_PREFIX_V1");root.put("boundedPaths",boundedPaths);
        root.put("boundedPathEmission","ON_OBSERVATION_V1");
        root.put("coverage",coverage);root.put("diagnostics",diagnostics);
        if(diagnosticLedger!=null)root.putAll(diagnosticLedger.summary());
        return root;
    }
    public String json() {return encode(value())+"\n";}
    public String canonicalJson() {
        Map<String,Object> root=value();
        root.remove("runId");root.remove("primaryFailure");root.remove("notRunCauses");root.remove("diagnostics");
        root.put("canonicalSchemaVersion",1);
        root.put("failureEvents",diagnosticLedger==null?List.of():diagnosticLedger.canonicalEvents());
        return encodeCanonical(root)+"\n";
    }
    private static String encodeCanonical(Object value) {
        if(value instanceof Map) {
            List<String> parts=new ArrayList<>();
            ((Map<?,?>)value).entrySet().stream()
                .sorted((a,b)->a.getKey().toString().compareTo(b.getKey().toString()))
                .forEach(entry->parts.add(encode(entry.getKey().toString())+":"+encodeCanonical(entry.getValue())));
            return "{"+String.join(",",parts)+"}";
        }
        if(value instanceof List) {
            List<String> parts=new ArrayList<>();
            for(Object item:(List<?>)value)parts.add(encodeCanonical(item));
            return "["+String.join(",",parts)+"]";
        }
        return encode(value);
    }
    public static String encode(Object value) {
        if(value==null)return "null";
        if(value instanceof Map) {
            List<String> parts=new ArrayList<>();for(Map.Entry<?,?> e:((Map<?,?>)value).entrySet())parts.add(encode(e.getKey().toString())+":"+encode(e.getValue()));
            return "{"+String.join(",",parts)+"}";
        }
        if(value instanceof List) {List<String> parts=new ArrayList<>();for(Object item:(List<?>)value)parts.add(encode(item));return "["+String.join(",",parts)+"]";}
        if(value instanceof Number || value instanceof Boolean)return value.toString();
        StringBuilder text=new StringBuilder("\"");
        for(char c:value.toString().toCharArray()) {
            if(c=='"' || c=='\\')text.append('\\').append(c);
            else if(c<32)text.append(String.format(Locale.ROOT,"\\u%04x",(int)c));else text.append(c);
        }
        return text.append('"').toString();
    }
}
