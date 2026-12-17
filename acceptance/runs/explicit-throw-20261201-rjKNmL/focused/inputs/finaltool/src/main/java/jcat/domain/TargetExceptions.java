package jcat.domain;

import java.util.Set;

/** Exception classes whose exact type is supported by concrete replay. */
public final class TargetExceptions {
    private static final Set<String> TYPES = Set.of(
        "java.lang.ArithmeticException",
        "java.lang.ArrayIndexOutOfBoundsException",
        "java.lang.Exception",
        "java.lang.IllegalArgumentException",
        "java.lang.IllegalStateException",
        "java.lang.IndexOutOfBoundsException",
        "java.lang.NegativeArraySizeException",
        "java.lang.NullPointerException",
        "java.lang.NumberFormatException",
        "java.lang.RuntimeException",
        "java.lang.StringIndexOutOfBoundsException",
        "java.lang.UnsupportedOperationException",
        "java.io.IOException",
        "java.util.NoSuchElementException"
    );

    private TargetExceptions() {}

    public static boolean supports(String type) {
        return TYPES.contains(type);
    }
}
