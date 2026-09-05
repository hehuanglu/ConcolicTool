package data.clonedProject;

import java.io.FileWriter;

public class LoopEnhancedFor {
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

    public static int sum(int[] values) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("int total=0;\n", false, false, 1);
            int total = 0;
            for (int value : values) {
                mark("values", true, false, 2);
                mark("total+=value;\n", false, false, 2);
                total += value;
            }
            mark("return total;\n", false, false, 3);
            return total;
        }

    }

    public static final int intsumintvaluesTotalStatement = 4;
    public static final int intsumintvaluesTotalBranch = 2;
    public static final int LoopEnhancedForTotalStatement = 4;
}
