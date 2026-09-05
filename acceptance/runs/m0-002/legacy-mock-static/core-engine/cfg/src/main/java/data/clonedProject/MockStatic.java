package data.clonedProject;

import java.io.FileWriter;

public class MockStatic {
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

    public static int calculate(int x) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("return ExternalApi.score(x) + 1;\n", false, false, 0);
            return ExternalApi.score(x) + 1;
        }

    }

    public static final int intcalculateintxTotalStatement = 1;
    public static final int intcalculateintxTotalBranch = 0;

    static int score(int x) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("return x * 2;\n", false, false, 0);
            return x * 2;
        }

    }

    public static final int intscoreintxTotalStatement = 1;
    public static final int intscoreintxTotalBranch = 0;
    public static final int MockStaticTotalStatement = 2;
}
