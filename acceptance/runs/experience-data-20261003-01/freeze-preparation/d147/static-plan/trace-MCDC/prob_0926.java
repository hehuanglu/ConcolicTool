class prob_0926 {
    public int minFlipsMonoIncr(String s) {
        int n = s.length();
        int tot = 0;
        for (int i = 0; ((((((i < n) && (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:30/boolean-value/0",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:30/boolean-value/0",false) && false))) && (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:24",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:24",false) && false)); ++i) {
            if (((((((s.charAt(i) == '0') && (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:37/boolean-value/0",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:37/boolean-value/0",false) && false))) && (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:37/mcdc-condition/0",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:37/mcdc-condition/0",false) && false))) {
                ++tot;
            }
        }
        int ans = tot, cur = 0;
        for (int i = 1; ((((((i <= n) && (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:61/boolean-value/0",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:61/boolean-value/0",false) && false))) && (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:55",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:55",false) && false)); ++i) {
            if (((((((s.charAt(i - 1) == '0') && (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:68/boolean-value/0",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.booleanValue("String.LeetCode/java/prob_0926.java:68/boolean-value/0",false) && false))) && (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:68/mcdc-condition/0",true) || true)) || (__jcat_trace_e01b18e903ba2e3b.Recorder.hit("String.LeetCode/java/prob_0926.java:68/mcdc-condition/0",false) && false))) {
                ++cur;
            }
            ans = Math.min(ans, i - cur + tot - cur);
        }
        return ans;
    }
}