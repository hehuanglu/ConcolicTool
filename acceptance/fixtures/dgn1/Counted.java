public final class Counted {
    public static int counted(int x) {
        int i = 0;
        while (i < x) i++;
        return i == 3 ? 1 : 0;
    }

    public static void main(String[] args) {
        if (counted(3) != 1) throw new AssertionError("Java witness missed goal");
        System.out.println("JAVA_WITNESS_COUNTED_X3=1");
    }
}
