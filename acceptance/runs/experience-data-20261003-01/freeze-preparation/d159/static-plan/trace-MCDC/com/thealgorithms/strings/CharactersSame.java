package com.thealgorithms.strings;

public final class CharactersSame {
    private CharactersSame() {
    }

    /**
     * Checks if all characters in the string are the same.
     *
     * @param s the string to check
     * @return {@code true} if all characters in the string are the same or if the string is empty, otherwise {@code false}
     */
    public static boolean isAllCharactersSame(String s) {
        if ((((s.isEmpty()) && (__jcat_trace_328767cb95df18f5.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:26/mcdc-condition/0",true) || true)) || (__jcat_trace_328767cb95df18f5.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:26/mcdc-condition/0",false) && false))) {
            return true; // Empty strings can be considered as having "all the same characters"
        }

        char firstChar = s.charAt(0);
        for (int i = 1; ((((((i < s.length()) && (__jcat_trace_328767cb95df18f5.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:46/boolean-value/0",true) || true)) || (__jcat_trace_328767cb95df18f5.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:46/boolean-value/0",false) && false))) && (__jcat_trace_328767cb95df18f5.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:40",true) || true)) || (__jcat_trace_328767cb95df18f5.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:40",false) && false)); i++) {
            if (((((((s.charAt(i) != firstChar) && (__jcat_trace_328767cb95df18f5.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:55/boolean-value/0",true) || true)) || (__jcat_trace_328767cb95df18f5.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:55/boolean-value/0",false) && false))) && (__jcat_trace_328767cb95df18f5.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:55/mcdc-condition/0",true) || true)) || (__jcat_trace_328767cb95df18f5.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/CharactersSame.java:55/mcdc-condition/0",false) && false))) {
                return false;
            }
        }
        return true;
    }
}
