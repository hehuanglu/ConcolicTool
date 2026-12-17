package jcat.reporting;

import java.util.EnumMap;
import java.util.Map;
import jcat.reporting.FailureCode.Stage;
import jcat.reporting.RunReport.Verdict;

/** A stage cannot silently recover from a terminal non-PASS verdict. */
public final class StageTransitionPolicy {
    private final Map<Stage,Verdict> stages=new EnumMap<>(Stage.class);
    public StageTransitionPolicy() {for(Stage stage:Stage.values())stages.put(stage,Verdict.NOT_RUN);}
    public synchronized void transition(Stage stage,Verdict next) {
        Verdict previous=stages.get(stage);
        if(previous==next)return;
        if(previous!=Verdict.NOT_RUN && !(previous==Verdict.PASS && next!=Verdict.NOT_RUN)
                && !(previous==Verdict.PARTIAL && next==Verdict.FAIL))
            throw new IllegalStateException("INVALID_DIAGNOSTIC_STAGE_TRANSITION: "+stage+" "+previous+" -> "+next);
        stages.put(stage,next);
    }
    public synchronized Map<Stage,Verdict> snapshot() {return new EnumMap<>(stages);}
}
