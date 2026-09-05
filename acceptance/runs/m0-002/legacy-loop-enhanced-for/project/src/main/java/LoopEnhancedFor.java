public class LoopEnhancedFor {
    public static int sum(int[] values) {
        int total = 0;
        for (int value : values) total += value;
        return total;
    }
}
