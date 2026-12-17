package demo;

public class Calculator {
    public static int classify(int value, boolean enabled) {
        if (!enabled) return 0;
        return value > 10 ? 1 : -1;
    }
}
