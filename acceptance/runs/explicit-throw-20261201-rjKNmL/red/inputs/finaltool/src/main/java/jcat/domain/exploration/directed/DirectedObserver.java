package jcat.domain.exploration.directed;
import java.util.Map;
/** Synchronous producer notification; I/O belongs to callers. Failures propagate. */
@FunctionalInterface public interface DirectedObserver {
    void record(Map<String,Object> event) throws Exception;
    DirectedObserver NONE=event->{};
}
