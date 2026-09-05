package data.clonedProject;

import java.io.FileWriter;

public class ObjectAliasShadow {
    private int value = 3;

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

    public int update(int value) {
        if (MAX_RECURSION_DEPTH <= 0) {
            System.out.println("Recursion depth exceeded. Returning default value.");
            return 0;
        }
        MAX_RECURSION_DEPTH--;
        {
            mark("ObjectAliasShadow alias=this;\n", false, false, 1);
            ObjectAliasShadow alias = this;
            mark("alias.value=value;\n", false, false, 2);
            alias.value = value;
            mark("return this.value;\n", false, false, 3);
            return this.value;
        }

    }

    public static final int intupdateintvalueTotalStatement = 3;
    public static final int intupdateintvalueTotalBranch = 0;
    public static final int ObjectAliasShadowTotalStatement = 3;
}
