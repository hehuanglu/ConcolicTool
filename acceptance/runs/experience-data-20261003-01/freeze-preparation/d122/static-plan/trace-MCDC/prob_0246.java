class prob_0246 {
    public boolean isStrobogrammatic(String num) {
        int[] d = new int[] {0, 1, -1, -1, -1, -1, 9, -1, 8, 6};
        for (int i = 0, j = num.length() - 1; ((((((i <= j) && (__jcat_trace_d7bfcea8e71791b3.Recorder.booleanValue("String.LeetCode/java/prob_0246.java:51/boolean-value/0",true) || true)) || (__jcat_trace_d7bfcea8e71791b3.Recorder.booleanValue("String.LeetCode/java/prob_0246.java:51/boolean-value/0",false) && false))) && (__jcat_trace_d7bfcea8e71791b3.Recorder.hit("String.LeetCode/java/prob_0246.java:38",true) || true)) || (__jcat_trace_d7bfcea8e71791b3.Recorder.hit("String.LeetCode/java/prob_0246.java:38",false) && false)); ++i, --j) {
            int a = num.charAt(i) - '0', b = num.charAt(j) - '0';
            if (((((((d[a] != b) && (__jcat_trace_d7bfcea8e71791b3.Recorder.booleanValue("String.LeetCode/java/prob_0246.java:78/boolean-value/0",true) || true)) || (__jcat_trace_d7bfcea8e71791b3.Recorder.booleanValue("String.LeetCode/java/prob_0246.java:78/boolean-value/0",false) && false))) && (__jcat_trace_d7bfcea8e71791b3.Recorder.hit("String.LeetCode/java/prob_0246.java:78/mcdc-condition/0",true) || true)) || (__jcat_trace_d7bfcea8e71791b3.Recorder.hit("String.LeetCode/java/prob_0246.java:78/mcdc-condition/0",false) && false))) {
                return false;
            }
        }
        return true;
    }
}