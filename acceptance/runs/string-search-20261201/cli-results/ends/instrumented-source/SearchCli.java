public class SearchCli {
    public static boolean contains(String text) { return text.contains("a"); }
    public static boolean starts(String text) { return text.startsWith("a"); }
    public static boolean startsAt(String text, int offset) { return text.startsWith("a", offset); }
    public static boolean ends(String text) { return text.endsWith("a"); }
    public static boolean index(String text) { return text.indexOf("a") == 1; }
    public static boolean indexAt(String text, int offset) { return text.indexOf("a", offset) == 1; }
}
