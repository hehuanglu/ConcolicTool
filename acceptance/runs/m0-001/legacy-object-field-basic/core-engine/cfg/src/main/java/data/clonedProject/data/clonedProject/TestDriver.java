package data.clonedProject.data.clonedProject;
import java.io.FileWriter;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import static org.mockito.ArgumentMatchers.any;
import java.util.*;
public class TestDriver {
private static boolean mark(String statement, boolean isTrueCondition, boolean isFalseCondition) {
StringBuilder markResult = new StringBuilder();
markResult.append(statement).append("===");
markResult.append(isTrueCondition).append("===");
markResult.append(isFalseCondition).append("---end---");
writeDataToFile(markResult.toString(), "core-engine/cfg/src/main/java/data/testDriverData/runTestDriverData.txt", true);
if (!isTrueCondition && !isFalseCondition) return true;
return !isFalseCondition;
}
private static void writeDataToFile(String data, String path, boolean append) {
try {
FileWriter writer = new FileWriter(path, append);
writer.write(data);
writer.close();
} catch(Exception e) {
e.printStackTrace();
}
}
public static void main(String[] args) {
writeDataToFile("", "core-engine/cfg/src/main/java/data/testDriverData/runTestDriverData.txt", false);
long startRunTestTime = System.nanoTime();
Object output = null;
    try {
    output = ArrayIndex.read(new int[]{8, 8, 8, 8, 8, 8, 8, 8, 8, 8}, 8);
    } catch (Throwable e) {
        output = e;
    }
long endRunTestTime = System.nanoTime();
double runTestDuration = (endRunTestTime - startRunTestTime) / 1000000.0;
writeDataToFile(runTestDuration + "===" + output, "core-engine/cfg/src/main/java/data/testDriverData/runTestDriverData.txt", true);
try {
    java.nio.file.Path tracePath = java.nio.file.Paths.get("core-engine/cfg/src/main/java/data/testDriverData/runTestDriverData.txt");
    String traceContent = new String(java.nio.file.Files.readAllBytes(tracePath));
    java.nio.file.Files.write(tracePath, traceContent.getBytes());
} catch (Exception ex) { ex.printStackTrace(); }
}
}
