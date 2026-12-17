/** M2 queue scheduling regression; original Java remains the replay oracle. */
public class BoundedQueue {
    public static int value(int x) {
        if (x < 0) {
            int i = 0;
            while (i < 4) i++;
            return -1;
        }
        if (x > 0) return 1;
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
