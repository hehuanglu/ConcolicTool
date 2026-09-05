package data.clonedProject;

import java.io.FileWriter;

public class PrimitiveOverflow {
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

    public static int overflow(int x) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("int y=x + 1;\n", false, false, 1);
            int y = x + 1;
            if (((y < x) && mark("y < x", true, false, 2)) || mark("y < x", false, true, 2)) {
                {
                    mark("return 1;\n", false, false, 2);
                    return 1;
                }
            } else {
                {
                    mark("return 0;\n", false, false, 2);
                    return 0;
                }
            }
        }

    }

    public static final int intoverflowintxTotalStatement = 4;
    public static final int intoverflowintxTotalBranch = 2;
    public static final int PrimitiveOverflowTotalStatement = 4;
}
