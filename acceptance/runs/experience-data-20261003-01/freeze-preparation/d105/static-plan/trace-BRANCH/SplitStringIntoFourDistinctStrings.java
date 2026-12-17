public class SplitStringIntoFourDistinctStrings {
    public static boolean isPossible(String s)
    {
        int n = s.length();

        // At least 4 characters are needed to form
        // four non-empty substrings.
        if (((((((n < 4) && (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:22/boolean-value/0",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:22/boolean-value/0",false) && false))) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:21",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:21",false) && false))) {
            return false;
        }

        // Any string of length 10 or more can always be
        // split into four non-empty distinct substrings.
        if (((((((n >= 10) && (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:29/boolean-value/0",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:29/boolean-value/0",false) && false))) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:28",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:28",false) && false))) {
            return true;
        }

        // Try all possible ways to split the string into 4
        // parts.
        for (int i = 1; ((((((i < n) && (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:41/boolean-value/0",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:41/boolean-value/0",false) && false))) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:35",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:35",false) && false)); i++) {
            for (int j = i + 1; ((((((j < n) && (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:55/boolean-value/0",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:55/boolean-value/0",false) && false))) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:47",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:47",false) && false)); j++) {
                for (int k = j + 1; ((((((k < n) && (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:69/boolean-value/0",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.booleanValue("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:69/boolean-value/0",false) && false))) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:61",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:61",false) && false)); k++) {

                    String a = s.substring(0, i);
                    String b = s.substring(i, j);
                    String c = s.substring(j, k);
                    String d = s.substring(k);

                    if (((((((!a.equals(b)) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/1",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/1",false) && false)) && (((!a.equals(c)) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/2",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/2",false) && false))
                            && (((!a.equals(d)) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/3",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/3",false) && false)) && (((!b.equals(c)) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/4",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/4",false) && false))
                            && (((!b.equals(d)) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/5",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:115/short-circuit/5",false) && false)) && !(((c.equals(d)) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:142/mcdc-condition/0",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:142/mcdc-condition/0",false) && false))) && (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:114",true) || true)) || (__jcat_trace_be44a98dbcb75a08.Recorder.hit("String.GeeksForGeeks/java/SplitStringIntoFourDistinctStrings.java:114",false) && false))) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
