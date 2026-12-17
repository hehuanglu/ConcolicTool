public final class Guard {
    public static int parse(int input) {
        if (input < 0) throw new IllegalArgumentException("negative");
        if (input == 0) throw null;
        return input;
    }
}
