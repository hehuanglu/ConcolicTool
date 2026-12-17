public class KthNonRepeatingCharacter {
    public static char kthNonRepeatingChar(String str, int k) {
        // Initialize count and result variables to 0 and
        // null character, respectively
        int count = 0;
        char result = '\0';

        // Loop through each character in the string
        for (int i = 0; ((((((i < str.length()) && (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:33/boolean-value/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:33/boolean-value/0",false) && false))) && (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:27",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:27",false) && false)); i++) {
            // Assume that the current character does not
            // repeat
            boolean repeating = false;

            // Loop through the rest of the string to check
            // if the current character repeats
            for (int j = i + 1; ((((((j < str.length()) && (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:54/boolean-value/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:54/boolean-value/0",false) && false))) && (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:46",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:46",false) && false)); j++) {
                if (((((((str.charAt(i) == str.charAt(j)) && (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:63/boolean-value/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:63/boolean-value/0",false) && false))) && (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:63/mcdc-condition/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:63/mcdc-condition/0",false) && false))) {
                    // If the current character repeats, set
                    // the repeating flag to true and exit
                    // the loop
                    __jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:74/boolean-value/0",(repeating = true));
                    break;
                }
            }

            // If the current character does not repeat,
            // increment the count of non-repeating
            // characters
            if (!((((((repeating) && (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:80/boolean-value/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:80/boolean-value/0",false) && false))) && (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:80/mcdc-condition/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:80/mcdc-condition/0",false) && false))) {
                count++;
                // If the count of non-repeating characters
                // equals k, set the result variable to the
                // current character and exit the loop
                if (((((((count == k) && (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:86/boolean-value/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.booleanValue("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:86/boolean-value/0",false) && false))) && (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:86/mcdc-condition/0",true) || true)) || (__jcat_trace_68541a68ab5faad0.Recorder.hit("String.GeeksForGeeks/java/KthNonRepeatingCharacter.java:86/mcdc-condition/0",false) && false))) {
                    result = str.charAt(i);
                    break;
                }
            }
        }

        // Return the result variable
        return result;
    }
}
