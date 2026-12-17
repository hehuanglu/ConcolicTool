class prob_0032 {
    public int longestValidParentheses(String s) {
        int n = s.length();
        int[] f = new int[n + 1];
        int ans = 0;
        for (int i = 2; ((((((i <= n) && (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:43/boolean-value/0",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:43/boolean-value/0",false) && false))) && (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:37",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:37",false) && false)); ++i) {
            if (((((((s.charAt(i - 1) == ')') && (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:50/boolean-value/0",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:50/boolean-value/0",false) && false))) && (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:49",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:49",false) && false))) {
                if (((((((s.charAt(i - 2) == '(') && (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:60/boolean-value/0",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:60/boolean-value/0",false) && false))) && (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:59",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:59",false) && false))) {
                    f[i] = f[i - 2] + 2;
                } else {
                    int j = i - f[i - 1] - 1;
                    if ((((((((((j > 0) && (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:96/boolean-value/0",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:96/boolean-value/0",false) && false))) && (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:95/short-circuit/1",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:95/short-circuit/1",false) && false)) && ((((((s.charAt(j - 1) == '(') && (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:99/boolean-value/0",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.booleanValue("String.LeetCode/java/prob_0032.java:99/boolean-value/0",false) && false))) && (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:99/mcdc-condition/0",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:99/mcdc-condition/0",false) && false))) && (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:94",true) || true)) || (__jcat_trace_b0343592b0150945.Recorder.hit("String.LeetCode/java/prob_0032.java:94",false) && false))) {
                        f[i] = f[i - 1] + 2 + f[j - 1];
                    }
                }
                ans = Math.max(ans, f[i]);
            }
        }
        return ans;
    }
}