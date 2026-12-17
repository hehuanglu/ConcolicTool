package demo; public class InstanceVoid {
            public int absolute(int x) { return x < 0 ? -x : x; }
            public void check(int x) { if (x < 0) return; int y = x + 1; }
        }