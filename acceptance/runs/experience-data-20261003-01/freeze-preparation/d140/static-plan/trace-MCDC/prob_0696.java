class prob_0696 {
    public int countBinarySubstrings(String s) {
        int n = s.length();
        int ans = 0;
        int i = 0;
        int pre = 0;
        while (((((((i < n) && (__jcat_trace_ec5d8e411204a882.Recorder.booleanValue("String.LeetCode/java/prob_0696.java:35/boolean-value/0",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.booleanValue("String.LeetCode/java/prob_0696.java:35/boolean-value/0",false) && false))) && (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:34",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:34",false) && false))) {
            int j = i + 1;
            while ((((((((((j < n) && (__jcat_trace_ec5d8e411204a882.Recorder.booleanValue("String.LeetCode/java/prob_0696.java:48/boolean-value/0",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.booleanValue("String.LeetCode/java/prob_0696.java:48/boolean-value/0",false) && false))) && (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:48/mcdc-condition/0",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:48/mcdc-condition/0",false) && false)) && ((((((s.charAt(j) == s.charAt(i)) && (__jcat_trace_ec5d8e411204a882.Recorder.booleanValue("String.LeetCode/java/prob_0696.java:51/boolean-value/0",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.booleanValue("String.LeetCode/java/prob_0696.java:51/boolean-value/0",false) && false))) && (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:51/mcdc-condition/0",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:51/mcdc-condition/0",false) && false))) && (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:46",true) || true)) || (__jcat_trace_ec5d8e411204a882.Recorder.hit("String.LeetCode/java/prob_0696.java:46",false) && false))) {
                j++;
            }
            int cur = j - i;
            ans += Math.min(pre, cur);
            pre = cur;
            i = j;
        }
        return ans;
    }
}