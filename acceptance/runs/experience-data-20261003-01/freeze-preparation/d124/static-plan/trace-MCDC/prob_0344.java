class prob_0344 {
    public void reverseString(char[] s) {
        for (int i = 0, j = s.length - 1; ((((((i < j) && (__jcat_trace_f9e64e7226cd5029.Recorder.booleanValue("String.LeetCode/java/prob_0344.java:26/boolean-value/0",true) || true)) || (__jcat_trace_f9e64e7226cd5029.Recorder.booleanValue("String.LeetCode/java/prob_0344.java:26/boolean-value/0",false) && false))) && (__jcat_trace_f9e64e7226cd5029.Recorder.hit("String.LeetCode/java/prob_0344.java:13",true) || true)) || (__jcat_trace_f9e64e7226cd5029.Recorder.hit("String.LeetCode/java/prob_0344.java:13",false) && false)); ++i, --j) {
            char t = s[i];
            s[i] = s[j];
            s[j] = t;
        }
    }
}