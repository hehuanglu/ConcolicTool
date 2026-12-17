class prob_0028 {
    public int strStr(String haystack, String needle) {
        if (((("".equals(needle)) && (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:17/mcdc-condition/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:17/mcdc-condition/0",false) && false))) {
            return 0;
        }

        int len1 = haystack.length();
        int len2 = needle.length();
        int p = 0;
        int q = 0;
        while (((((((p < len1) && (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:49/boolean-value/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:49/boolean-value/0",false) && false))) && (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:48",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:48",false) && false))) {
            if (((((((haystack.charAt(p) == needle.charAt(q)) && (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:54/boolean-value/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:54/boolean-value/0",false) && false))) && (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:54/mcdc-condition/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:54/mcdc-condition/0",false) && false))) {
                if (((((((len2 == 1) && (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:65/boolean-value/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:65/boolean-value/0",false) && false))) && (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:65/mcdc-condition/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:65/mcdc-condition/0",false) && false))) {
                    return p;
                }
                ++p;
                ++q;
            } else {
                p -= q - 1;
                q = 0;
            }

            if (((((((q == len2) && (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:89/boolean-value/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.booleanValue("String.LeetCode/java/prob_0028.java:89/boolean-value/0",false) && false))) && (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:89/mcdc-condition/0",true) || true)) || (__jcat_trace_5667cfa1e146641f.Recorder.hit("String.LeetCode/java/prob_0028.java:89/mcdc-condition/0",false) && false))) {
                return p - q;
            }
        }
        return -1;
    }
}