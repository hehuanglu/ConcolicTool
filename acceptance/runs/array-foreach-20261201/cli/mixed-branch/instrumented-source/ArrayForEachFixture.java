import java.util.List;

public class ArrayForEachFixture {
    public static int evaluateOnce(int[][] rows) {
        int index = 0, total = 0;
        for (int value : rows[index++]) total += value;
        return total * 10 + index;
    }

    public static int capturedArray(int[] first, int[] replacement) {
        int total = 0;
        for (int value : first) {
            first = replacement;
            total += value;
        }
        return total;
    }

    public static int conditionalArray(boolean replace, int[] first, int[] replacement) {
        int total = 0;
        for (int value : replace ? (first = replacement) : first) total += value;
        return total + first.length * 10;
    }

    public static int control(int[] values) {
        int total = 0;
        for (int value : values) {
            if (value < 0) continue;
            if (value == 0) break;
            total += value;
        }
        return total;
    }

    public static int aliasRows(int[][] rows) {
        int total = 0;
        for (int[] row : rows) {
            row[0]++;
            for (int value : row) total += value;
        }
        return total;
    }

    public static int lateRowReplacement(int[][] rows, int[] replacement) {
        int total = 0;
        for (int[] row : rows) {
            total += row[0];
            rows[1] = replacement;
            row = replacement;
        }
        return total;
    }

    public static long sum2(int[][] rows) {
        long total = 0;
        for (var row : rows)
            for (final long value : row) total += value;
        return total;
    }

    public static int labels(int[][] rows) {
        int total = 0;
        outer: for (int row[] : rows) {
            for (int value : row) {
                if (value < 0) continue outer;
                if (value == 0) break outer;
                total += value;
            }
            total *= 10;
        }
        return total;
    }

    public static int binarySearch(int[][] rows, int key) {
        int rowIndex = 0;
        for (int[] row : rows) {
            if (row != null) {
                int lo = 0, hi = row.length - 1;
                while (lo <= hi) {
                    int middle = lo + (hi - lo) / 2;
                    if (row[middle] == key) return rowIndex * 10 + middle;
                    if (row[middle] < key) lo = middle + 1;
                    else hi = middle - 1;
                }
            }
            rowIndex++;
        }
        return -1;
    }

    public static long[][] selectionSort(long[][] rows) {
        for (long[] row : rows) {
            if (row == null) continue;
            for (int i = 0; i < row.length - 1; i++) {
                int min = i;
                for (int j = i + 1; j < row.length; j++)
                    if (row[j] < row[min]) min = j;
                long saved = row[i];
                row[i] = row[min];
                row[min] = saved;
            }
        }
        return rows;
    }

    public static long kadane(long[][][] batches) {
        long maximum = Long.MIN_VALUE;
        for (long[][] batch : batches)
            for (long[] row : batch) {
                long ending = 0;
                for (long value : row) {
                    ending = ending > 0 ? ending + value : value;
                    if (ending > maximum) maximum = ending;
                }
            }
        return maximum;
    }

    public static int hamming(boolean[][][] left, boolean[][][] right) {
        int distance = 0, planeIndex = 0;
        for (boolean[][] plane : left) {
            int rowIndex = 0;
            for (boolean[] row : plane) {
                int index = 0;
                for (boolean value : row)
                    if (value != right[planeIndex][rowIndex][index++]) distance++;
                rowIndex++;
            }
            planeIndex++;
        }
        return distance;
    }

    public static boolean parity(boolean[][] values) {
        boolean odd = false;
        for (boolean[] row : values) {
            if (row == null) continue;
            for (boolean value : row) odd ^= value;
        }
        return odd;
    }

    public static long matrixVectorChecksum(int[][][] matrices, int[] vector) {
        long checksum = 0;
        for (int[][] matrix : matrices)
            for (int[] row : matrix) {
                long dot = 0;
                int column = 0;
                for (int value : row) dot += (long) value * vector[column++];
                checksum = checksum * 31 + dot;
            }
        return checksum;
    }

    public static boolean any4(boolean[][][][] values) {
        for (boolean[][][] cube : values)
            for (boolean[][] plane : cube)
                for (boolean[] row : plane)
                    for (boolean value : row)
                        if (value) return true;
        return false;
    }

    public static long sum4(long[][][][] values) {
        long sum = 0;
        for (long[][][] cube : values)
            for (long[][] plane : cube)
                for (long[] row : plane)
                    for (long value : row) sum += value;
        return sum;
    }

    public static int find4(int[][][][] values, int key) {
        int index = 0;
        for (int[][][] cube : values)
            for (int[][] plane : cube)
                for (int[] row : plane)
                    for (int value : row) {
                        if (value == key) return index;
                        index++;
                    }
        return -1;
    }

    public static int integral1(byte[] bytes, short[] shorts, char[] chars) {
        int sum = 0;
        for (int value : bytes) sum += value;
        for (long value : shorts) sum += value;
        for (char value : chars) sum += value;
        return sum;
    }

    public static int box1(int[] values) {
        int sum = 0;
        for (Integer value : values) sum += value;
        return sum;
    }

    public static int cliMixed(boolean exhaust) {
        int[][] rows = {{1, 2}, {3, 4}};
        int sum = 0;
        for (int[] row : rows)
            for (int value : row) {
                if (((((((!(((exhaust) && (__jcat_trace_2914abafda4ce97f.Recorder.booleanValue("src/main/java/ArrayForEachFixture.java:1105/boolean-value/0",true) || true)) || (__jcat_trace_2914abafda4ce97f.Recorder.booleanValue("src/main/java/ArrayForEachFixture.java:1105/boolean-value/0",false) && false))) && (__jcat_trace_2914abafda4ce97f.Recorder.hit("src/main/java/ArrayForEachFixture.java:1103/short-circuit/1",true) || true)) || (__jcat_trace_2914abafda4ce97f.Recorder.hit("src/main/java/ArrayForEachFixture.java:1103/short-circuit/1",false) && false)) && ((((((value == 3) && (__jcat_trace_2914abafda4ce97f.Recorder.booleanValue("src/main/java/ArrayForEachFixture.java:1106/boolean-value/0",true) || true)) || (__jcat_trace_2914abafda4ce97f.Recorder.booleanValue("src/main/java/ArrayForEachFixture.java:1106/boolean-value/0",false) && false))) && (__jcat_trace_2914abafda4ce97f.Recorder.hit("src/main/java/ArrayForEachFixture.java:1106/mcdc-condition/0",true) || true)) || (__jcat_trace_2914abafda4ce97f.Recorder.hit("src/main/java/ArrayForEachFixture.java:1106/mcdc-condition/0",false) && false))) && (__jcat_trace_2914abafda4ce97f.Recorder.hit("src/main/java/ArrayForEachFixture.java:1102",true) || true)) || (__jcat_trace_2914abafda4ce97f.Recorder.hit("src/main/java/ArrayForEachFixture.java:1102",false) && false))) return sum;
                sum += value;
            }
        return sum;
    }

    public static int unsupported(List<Integer> values) {
        int sum = 0;
        for (int value : values) sum += value;
        return sum;
    }
}
