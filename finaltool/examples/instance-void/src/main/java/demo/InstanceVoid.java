package demo;

public class InstanceVoid {
    public int absolute(int value) {
        return value < 0 ? -value : value;
    }

    public void check(int value) {
        if (value < 0) return;
        int next = value + 1;
    }
}
