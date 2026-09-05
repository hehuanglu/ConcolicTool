package data.clonedProject;

import java.io.FileWriter;

public class LogicalAssignment {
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

    public static boolean check(int x, int y) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return false;
        }
        MAX_RECURSION_DEPTH--;
        {
            {
                mark("boolean accepted;\n", false, false, 1);
                boolean accepted;
                if (((x != 0 && (10 / x) > y) && mark("x != 0 && (10 / x) > y", true, false, 1))
                        || mark("x != 0 && (10 / x) > y", false, true, 1)) {
                    {
                        mark("accepted=true;\n", false, false, 0);
                        accepted = true;
                    }
                } else {
                    {
                        mark("accepted=false;\n", false, false, 0);
                        accepted = false;
                    }
                }
            }
            mark("return accepted;\n", false, false, 2);
            return accepted;
        }

    }

    public static final int booleancheckintxintyTotalStatement = 5;
    public static final int booleancheckintxintyTotalBranch = 2;
    public static final int LogicalAssignmentTotalStatement = 5;
}
