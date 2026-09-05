package data.clonedProject;

import java.io.FileWriter;

public class TernaryReturn {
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

    public static int choose(int x) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            if (((x > 0) && mark("x > 0", true, false, 0)) || mark("x > 0", false, true, 0)) {
                {
                    mark("return x;\n", false, false, 0);
                    return x;
                }
            } else {
                {
                    mark("return -x;\n", false, false, 0);
                    return -x;
                }
            }
        }

    }

    public static final int intchooseintxTotalStatement = 3;
    public static final int intchooseintxTotalBranch = 2;
    public static final int TernaryReturnTotalStatement = 3;
}
