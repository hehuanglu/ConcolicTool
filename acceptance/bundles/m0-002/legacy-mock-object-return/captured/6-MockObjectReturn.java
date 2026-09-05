package data.clonedProject;

import java.io.FileWriter;

public class MockObjectReturn {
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
            mark("return ExternalFactory.create(x).value;\n", false, false, 0);
            return ExternalFactory.create(x).value;
        }

    }

    public static final int intcalculateintxTotalStatement = 1;
    public static final int intcalculateintxTotalBranch = 0;

    static Result create(int x) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return null;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("return new Result(x);\n", false, false, 0);
            return new Result(x);
        }

    }

    public static final int ResultcreateintxTotalStatement = 1;
    public static final int ResultcreateintxTotalBranch = 0;

Result(int value){
  this.value=value;
}

    public static final int MockObjectReturnTotalStatement = 2;
}
