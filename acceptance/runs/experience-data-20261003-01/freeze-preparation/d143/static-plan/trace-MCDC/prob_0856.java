class prob_0856 {
    public int scoreOfParentheses(String s) {
        int ans = 0, d = 0;
        for (int i = 0; ((((((i < s.length()) && (__jcat_trace_7ae69e4b7792651c.Recorder.booleanValue("String.LeetCode/java/prob_0856.java:26/boolean-value/0",true) || true)) || (__jcat_trace_7ae69e4b7792651c.Recorder.booleanValue("String.LeetCode/java/prob_0856.java:26/boolean-value/0",false) && false))) && (__jcat_trace_7ae69e4b7792651c.Recorder.hit("String.LeetCode/java/prob_0856.java:20",true) || true)) || (__jcat_trace_7ae69e4b7792651c.Recorder.hit("String.LeetCode/java/prob_0856.java:20",false) && false)); ++i) {
            if (((((((s.charAt(i) == '(') && (__jcat_trace_7ae69e4b7792651c.Recorder.booleanValue("String.LeetCode/java/prob_0856.java:35/boolean-value/0",true) || true)) || (__jcat_trace_7ae69e4b7792651c.Recorder.booleanValue("String.LeetCode/java/prob_0856.java:35/boolean-value/0",false) && false))) && (__jcat_trace_7ae69e4b7792651c.Recorder.hit("String.LeetCode/java/prob_0856.java:35/mcdc-condition/0",true) || true)) || (__jcat_trace_7ae69e4b7792651c.Recorder.hit("String.LeetCode/java/prob_0856.java:35/mcdc-condition/0",false) && false))) {
                ++d;
            } else {
                --d;
                if (((((((s.charAt(i - 1) == '(') && (__jcat_trace_7ae69e4b7792651c.Recorder.booleanValue("String.LeetCode/java/prob_0856.java:50/boolean-value/0",true) || true)) || (__jcat_trace_7ae69e4b7792651c.Recorder.booleanValue("String.LeetCode/java/prob_0856.java:50/boolean-value/0",false) && false))) && (__jcat_trace_7ae69e4b7792651c.Recorder.hit("String.LeetCode/java/prob_0856.java:50/mcdc-condition/0",true) || true)) || (__jcat_trace_7ae69e4b7792651c.Recorder.hit("String.LeetCode/java/prob_0856.java:50/mcdc-condition/0",false) && false))) {
                    ans += 1 << d;
                }
            }
        }
        return ans;
    }
}