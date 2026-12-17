/** M2 queue scheduling regression; original Java remains the replay oracle. */
public class BoundedQueue {
    public static int value(int x) {
        if (__jcat_trace_e76b7b87145f5e79.Recorder.hit("src/main/java/BoundedQueue.java:14/mcdc-condition/0",(x < 0))) {
            int i = 0;
            while (__jcat_trace_e76b7b87145f5e79.Recorder.hit("src/main/java/BoundedQueue.java:23",(i < 4))) i++;
            return -1;
        }
        if (__jcat_trace_e76b7b87145f5e79.Recorder.hit("src/main/java/BoundedQueue.java:34/mcdc-condition/0",(x > 0))) return 1;
        return 0;
    }
    public static int exception(int x) {
        if (x < 0) {
            int i = 0;
            while (i < 4) i++;
            return -1;
        }
        return 10 / (x == 0 ? 1 : 0);
    }
}
