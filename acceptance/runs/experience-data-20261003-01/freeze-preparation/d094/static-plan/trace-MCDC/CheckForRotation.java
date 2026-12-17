public class CheckForRotation {
    static int[] computeLPSArray(String pat) {
        int n = pat.length();
        int[] lps = new int[n];

        // length of the previous longest prefix suffix
        int len = 0;

        // lps[0] is always 0
        lps[0] = 0;

        // loop calculates lps[i] for i = 1 to n-1
        int i = 1;
        while (((((((i < n) && (__jcat_trace_5ffcc032ec9d57e9.Recorder.booleanValue("String.GeeksForGeeks/java/CheckForRotation.java:50/boolean-value/0",true) || true)) || (__jcat_trace_5ffcc032ec9d57e9.Recorder.booleanValue("String.GeeksForGeeks/java/CheckForRotation.java:50/boolean-value/0",false) && false))) && (__jcat_trace_5ffcc032ec9d57e9.Recorder.hit("String.GeeksForGeeks/java/CheckForRotation.java:49",true) || true)) || (__jcat_trace_5ffcc032ec9d57e9.Recorder.hit("String.GeeksForGeeks/java/CheckForRotation.java:49",false) && false))) {

            // if the characters match, increment len
            // and extend the matching prefix
            if (((((((pat.charAt(i) == pat.charAt(len)) && (__jcat_trace_5ffcc032ec9d57e9.Recorder.booleanValue("String.GeeksForGeeks/java/CheckForRotation.java:55/boolean-value/0",true) || true)) || (__jcat_trace_5ffcc032ec9d57e9.Recorder.booleanValue("String.GeeksForGeeks/java/CheckForRotation.java:55/boolean-value/0",false) && false))) && (__jcat_trace_5ffcc032ec9d57e9.Recorder.hit("String.GeeksForGeeks/java/CheckForRotation.java:55/mcdc-condition/0",true) || true)) || (__jcat_trace_5ffcc032ec9d57e9.Recorder.hit("String.GeeksForGeeks/java/CheckForRotation.java:55/mcdc-condition/0",false) && false))) {
                len++;
                lps[i] = len;
                i++;
            }

            // if there is a mismatch
            else {

                // if len is not zero, update len to
                // last known prefix length
                if (((((((len != 0) && (__jcat_trace_5ffcc032ec9d57e9.Recorder.booleanValue("String.GeeksForGeeks/java/CheckForRotation.java:79/boolean-value/0",true) || true)) || (__jcat_trace_5ffcc032ec9d57e9.Recorder.booleanValue("String.GeeksForGeeks/java/CheckForRotation.java:79/boolean-value/0",false) && false))) && (__jcat_trace_5ffcc032ec9d57e9.Recorder.hit("String.GeeksForGeeks/java/CheckForRotation.java:79/mcdc-condition/0",true) || true)) || (__jcat_trace_5ffcc032ec9d57e9.Recorder.hit("String.GeeksForGeeks/java/CheckForRotation.java:79/mcdc-condition/0",false) && false))) {
                    len = lps[len - 1];
                }

                // no prefix matches, set lps[i] = 0
                // and move to the next character
                else {
                    lps[i] = 0;
                    i++;
                }
            }
        }
        return lps;
    }

    // function to check if s1 and s2 are rotations of each other
    static boolean areRotations(String s1, String s2) {
        String txt = s1 + s1;
        String pat = s2;

        // search the pattern string s2 in the concatenation string
        int n = txt.length();
        int m = pat.length();

        // create lps[] that will hold the longest prefix suffix
        // values for pattern
        int[] lps = computeLPSArray(pat);

        int i = 0;
        int j = 0;
        while (i < n) {
            if (pat.charAt(j) == txt.charAt(i)) {
                j++;
                i++;
            }

            if (j == m) {
                return true;
            }

            // mismatch after j matches
            else if (i < n && pat.charAt(j) != txt.charAt(i)) {

                // do not match lps[0..lps[j-1]] characters,
                // they will match anyway
                if (j != 0)
                    j = lps[j - 1];
                else
                    i = i + 1;
            }
        }
        return false;
    }
}
