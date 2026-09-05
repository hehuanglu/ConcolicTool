package data.clonedProject;

import java.io.FileWriter;

public class RepeatedPrimitiveBasic {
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

    public static int classify(int x, boolean enabled) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            if (((!enabled) && mark("!enabled", true, false, 1)) || mark("!enabled", false, true, 1)) {
                mark("return 0;\n", false, false, 1);
                return 0;
            }
            if (((x > 10) && mark("x > 10", true, false, 2)) || mark("x > 10", false, true, 2)) {
                {
                    mark("return 1;\n", false, false, 2);
                    return 1;
                }
            } else {
                {
                    mark("return -1;\n", false, false, 2);
                    return -1;
                }
            }
        }

    }

    public static final int intclassifyintxbooleanenabledTotalStatement = 5;
    public static final int intclassifyintxbooleanenabledTotalBranch = 4;
    public static final int RepeatedPrimitiveBasicTotalStatement = 5;
}
