public class StringSubstring {
    public static boolean slice(String s) {
        return s.length() >= 3 && s.substring(1, 3).equals("bc");
    }
}
