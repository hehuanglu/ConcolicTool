class prob_0392 {
    public boolean isSubsequence(String s, String t) {
        int m = s.length(), n = t.length();
        int i = 0, j = 0;
        while ((((((((((i < m) && (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:38/boolean-value/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:38/boolean-value/0",false) && false))) && (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:38/mcdc-condition/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:38/mcdc-condition/0",false) && false)) && ((((((j < n) && (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:41/boolean-value/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:41/boolean-value/0",false) && false))) && (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:41/mcdc-condition/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:41/mcdc-condition/0",false) && false))) && (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:36",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:36",false) && false))) {
            if (((((((s.charAt(i) == t.charAt(j)) && (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:46/boolean-value/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:46/boolean-value/0",false) && false))) && (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:46/mcdc-condition/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.hit("String.LeetCode/java/prob_0392.java:46/mcdc-condition/0",false) && false))) {
                ++i;
            }
            ++j;
        }
        return (((i == m) && (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:63/boolean-value/0",true) || true)) || (__jcat_trace_a745fbedda4138ac.Recorder.booleanValue("String.LeetCode/java/prob_0392.java:63/boolean-value/0",false) && false));
    }
}