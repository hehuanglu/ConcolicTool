package data.clonedProject;

import java.io.FileWriter;

public class LoopForWhile {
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

    public static int sum(int n) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("int total=0;\n", false, false, 1);
            int total = 0;
            mark("int i=0", false, false, 2);
            for (int i = 0; ((i < n) && mark("i < n", true, false, 2)) || mark("i < n", false, true, 2); mark("i++",
                    false, false, 2), i++) {
                mark("total+=i;\n", false, false, 2);
                total += i;
            }
            while (((total > 20) && mark("total > 20", true, false, 3)) || mark("total > 20", false, true, 3)) {
                mark("total--;\n", false, false, 3);
                total--;
            }
            mark("return total;\n", false, false, 4);
            return total;
        }

    }

    public static final int intsumintnTotalStatement = 8;
    public static final int intsumintnTotalBranch = 4;
    public static final int LoopForWhileTotalStatement = 8;
}
