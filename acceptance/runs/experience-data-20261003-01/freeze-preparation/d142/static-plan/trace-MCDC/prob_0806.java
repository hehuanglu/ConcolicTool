class prob_0806 {
    public int[] numberOfLines(int[] widths, String s) {
        int lines = 1, last = 0;
        for (int i = 0; ((((((i < s.length()) && (__jcat_trace_bbad8aaed130bfb2.Recorder.booleanValue("String.LeetCode/java/prob_0806.java:33/boolean-value/0",true) || true)) || (__jcat_trace_bbad8aaed130bfb2.Recorder.booleanValue("String.LeetCode/java/prob_0806.java:33/boolean-value/0",false) && false))) && (__jcat_trace_bbad8aaed130bfb2.Recorder.hit("String.LeetCode/java/prob_0806.java:27",true) || true)) || (__jcat_trace_bbad8aaed130bfb2.Recorder.hit("String.LeetCode/java/prob_0806.java:27",false) && false)); ++i) {
            int w = widths[s.charAt(i) - 'a'];
            if (((((((last + w <= 100) && (__jcat_trace_bbad8aaed130bfb2.Recorder.booleanValue("String.LeetCode/java/prob_0806.java:54/boolean-value/0",true) || true)) || (__jcat_trace_bbad8aaed130bfb2.Recorder.booleanValue("String.LeetCode/java/prob_0806.java:54/boolean-value/0",false) && false))) && (__jcat_trace_bbad8aaed130bfb2.Recorder.hit("String.LeetCode/java/prob_0806.java:54/mcdc-condition/0",true) || true)) || (__jcat_trace_bbad8aaed130bfb2.Recorder.hit("String.LeetCode/java/prob_0806.java:54/mcdc-condition/0",false) && false))) {
                last += w;
            } else {
                ++lines;
                last = w;
            }
        }
        return new int[] {lines, last};
    }
}