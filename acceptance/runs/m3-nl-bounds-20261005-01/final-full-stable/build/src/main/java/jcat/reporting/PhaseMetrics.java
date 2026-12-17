package jcat.reporting;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

/** Per-invocation timing telemetry; never models, outcomes, traces or cache data. */
public final class PhaseMetrics {
 private PhaseMetrics() {}
 private static final ThreadLocal<Map<String,Long>> times=new ThreadLocal<>();
 public static void begin(){times.set(new TreeMap<>());}
 public static void add(String phase,long started){Map<String,Long> t=times.get();if(t!=null)t.merge(phase,System.nanoTime()-started,Long::sum);}
 public static void write(Path output) throws IOException {
  Map<String,Long> t=times.get();if(t==null)return;
  try {Files.writeString(output.resolve("phase-times.json"),RunReport.encode(Map.of("schemaVersion",1,"nanoseconds",t,"measurement","ELAPSED_PHASE_TOTALS_MAY_NEST;COMPILE_REPLAY_RECEIPTS_SEPARATE"))+"\n",StandardOpenOption.CREATE_NEW);}
  finally{times.remove();}
 }
}
