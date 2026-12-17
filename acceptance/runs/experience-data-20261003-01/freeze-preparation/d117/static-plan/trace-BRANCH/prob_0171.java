class prob_0171 {
    public int titleToNumber(String columnTitle) {
        int ans = 0;
        for (int i = 0; ((((((i < columnTitle.length()) && (__jcat_trace_1776e7b70c932ef0.Recorder.booleanValue("String.LeetCode/java/prob_0171.java:23/boolean-value/0",true) || true)) || (__jcat_trace_1776e7b70c932ef0.Recorder.booleanValue("String.LeetCode/java/prob_0171.java:23/boolean-value/0",false) && false))) && (__jcat_trace_1776e7b70c932ef0.Recorder.hit("String.LeetCode/java/prob_0171.java:17",true) || true)) || (__jcat_trace_1776e7b70c932ef0.Recorder.hit("String.LeetCode/java/prob_0171.java:17",false) && false)); ++i) {
            ans = ans * 26 + (columnTitle.charAt(i) - 'A' + 1);
        }
        return ans;
    }
}