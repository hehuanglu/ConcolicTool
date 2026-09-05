package data.clonedProject;

import java.io.FileWriter;

public class StringSubstring {
    private static void writeDataToFile(String data, String path, boolean append) {
        try {
            FileWriter writer = new FileWriter(path, append);
            writer.write(data);
            writer.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean mark(String statement, boolean isTrueCondition, boolean isFalseCondition, int id) {
        StringBuilder markResult = new StringBuilder();
        markResult.append(statement).append("===");
        markResult.append(isTrueCondition).append("===");
        markResult.append(isFalseCondition).append("===");
        markResult.append(id).append("---end---");
        writeDataToFile(markResult.toString(),
                "core-engine/cfg/src/main/java/data/testDriverData/runTestDriverData.txt", true);
        if (!isTrueCondition && !isFalseCondition)
            return true;
        return !isFalseCondition;
    }

    private static int MAX_RECURSION_DEPTH = 1;

    public static boolean slice(String s) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return false;
        }
        MAX_RECURSION_DEPTH--;
        {
            if (((s.length() >= 3 && s.substring(1, 3).equals("bc"))
                    && mark("s.length() >= 3 && s.substring(1,3).equals(\"bc\")", true, false, 1))
                    || mark("s.length() >= 3 && s.substring(1,3).equals(\"bc\")", false, true, 1)) {
                {
                    mark("return true;\n", false, false, 0);
                    return true;
                }
            } else {
                {
                    mark("return false;\n", false, false, 0);
                    return false;
                }
            }
        }

    }

    public static final int booleansliceStringsTotalStatement = 3;
    public static final int booleansliceStringsTotalBranch = 2;
    public static final int StringSubstringTotalStatement = 3;
}
