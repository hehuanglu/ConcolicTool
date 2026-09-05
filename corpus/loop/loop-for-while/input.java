public class LoopForWhile {
    public static int sum(int n) {
        int total = 0;
        for (int i = 0; i < n; i++) total += i;
        while (total > 20) total--;
        return total;
    }
}
