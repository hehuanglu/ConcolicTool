package demo; public class FibonacciNumbers {
            public long getRecursive(long n) { validateInput(n); return n <= 2 ? 1 : getRecursive(n-1) + getRecursive(n-2); }
            private void validateInput(long n) { if (n < 0) throw new IllegalArgumentException(); }
        }