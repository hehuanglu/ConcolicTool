package com.thealgorithms.strings;

/**
 * Wikipedia: https://en.wikipedia.org/wiki/Palindrome
 *
 * @see com.thealgorithms.stacks.PalindromeWithStack
 * @see com.thealgorithms.bitmanipulation.BinaryPalindromeCheck
 * @see com.thealgorithms.maths.LowestBasePalindrome
 * @see com.thealgorithms.datastructures.lists.PalindromeSinglyLinkedList
 * @see com.thealgorithms.maths.PalindromePrime
 * @see com.thealgorithms.maths.PalindromeNumber
 */
final class Palindrome {
    private Palindrome() {
    }

    /**
     * Check if a string is palindrome string or not using String Builder
     *
     * @param s a string to check
     * @return {@code true} if given string is palindrome, otherwise
     * {@code false}
     */
    public static boolean isPalindrome(String s) {
        return ((s == null || s.length() <= 1) || s.equals(new StringBuilder(s).reverse().toString()));
    }

    /**
     * Check if a string is palindrome string or not using recursion
     *
     * @param s a string to check
     * @return {@code true} if given string is palindrome, otherwise
     * {@code false}
     */
    public static boolean isPalindromeRecursion(String s) {
        if (s == null || s.length() <= 1) {
            return true;
        }

        if (s.charAt(0) != s.charAt(s.length() - 1)) {
            return false;
        }

        return isPalindromeRecursion(s.substring(1, s.length() - 1));
    }

    /**
     * Check if a string is palindrome string or not using two pointer technique
     *
     * @param s a string to check
     * @return {@code true} if given string is palindrome, otherwise
     * {@code false}
     */
    public static boolean isPalindromeTwoPointer(String s) {
        if ((((((((((s == null) && (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:112/boolean-value/0",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:112/boolean-value/0",false) && false))) && (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:111/short-circuit/1",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:111/short-circuit/1",false) && false)) || ((((((s.length() <= 1) && (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:115/boolean-value/0",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:115/boolean-value/0",false) && false))) && (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:115/mcdc-condition/0",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:115/mcdc-condition/0",false) && false))) && (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:110",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:110",false) && false))) {
            return true;
        }
        for (int i = 0, j = s.length() - 1; ((((((i < j) && (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:136/boolean-value/0",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:136/boolean-value/0",false) && false))) && (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:123",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:123",false) && false)); ++i, --j) {
            if (((((((s.charAt(i) != s.charAt(j)) && (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:145/boolean-value/0",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.booleanValue("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:145/boolean-value/0",false) && false))) && (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:144",true) || true)) || (__jcat_trace_fc1f76346758003f.Recorder.hit("String.TheAlgorithms/java/com/thealgorithms/strings/Palindrome.java:144",false) && false))) {
                return false;
            }
        }
        return true;
    }
}
