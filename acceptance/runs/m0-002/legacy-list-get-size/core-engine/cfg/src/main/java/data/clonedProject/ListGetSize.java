package data.clonedProject;

import java.util.List;
import java.io.FileWriter;

public class ListGetSize {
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

    public static int first(List<Integer> values) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            if (((values.size() == 0) && mark("values.size() == 0", true, false, 1))
                    || mark("values.size() == 0", false, true, 1)) {
                {
                    mark("return -1;\n", false, false, 1);
                    return -1;
                }
            } else {
                {
                    mark("return values.get(0);\n", false, false, 1);
                    return values.get(0);
                }
            }
        }

    }

    public static final int intfirstListIntegervaluesTotalStatement = 3;
    public static final int intfirstListIntegervaluesTotalBranch = 2;
    public static final int ListGetSizeTotalStatement = 3;
}
