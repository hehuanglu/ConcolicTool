package FibonacciNumber;

public class FibonacciNumber {
    public int FibonacciNumber(int n) {
        if (n <= 1)
            return n;
        int a = 0;
        int b = 1;
        int sum = 0;
        for (int i = 2; i <= n; i++) {
            sum = a + b;
            a = b; // Update state
            b = sum; // Update state
        }
        return b;
    }
}
