public class BinarySearch {
    static int binarySearch(int[] arr, int x) {
        int low = 0, high = arr.length - 1;
        while (((((((low <= high) && (__jcat_trace_3632cbaf72fa36e4.Recorder.booleanValue("Array.GeeksForGeeks/java/BinarySearch.java:30/boolean-value/0",true) || true)) || (__jcat_trace_3632cbaf72fa36e4.Recorder.booleanValue("Array.GeeksForGeeks/java/BinarySearch.java:30/boolean-value/0",false) && false))) && (__jcat_trace_3632cbaf72fa36e4.Recorder.hit("Array.GeeksForGeeks/java/BinarySearch.java:29",true) || true)) || (__jcat_trace_3632cbaf72fa36e4.Recorder.hit("Array.GeeksForGeeks/java/BinarySearch.java:29",false) && false))) {
            int mid = low + (high - low) / __jcat_trace_3632cbaf72fa36e4.Recorder.divisor("Array.GeeksForGeeks/java/BinarySearch.java:40/operator/1/divisor-nonzero/0",(2));

            // Check if x is present at mid
            if (((((((arr[mid] == x) && (__jcat_trace_3632cbaf72fa36e4.Recorder.booleanValue("Array.GeeksForGeeks/java/BinarySearch.java:47/boolean-value/0",true) || true)) || (__jcat_trace_3632cbaf72fa36e4.Recorder.booleanValue("Array.GeeksForGeeks/java/BinarySearch.java:47/boolean-value/0",false) && false))) && (__jcat_trace_3632cbaf72fa36e4.Recorder.hit("Array.GeeksForGeeks/java/BinarySearch.java:47/mcdc-condition/0",true) || true)) || (__jcat_trace_3632cbaf72fa36e4.Recorder.hit("Array.GeeksForGeeks/java/BinarySearch.java:47/mcdc-condition/0",false) && false)))
                return mid;

            // If x greater, ignore left half
            if (((((((arr[mid] < x) && (__jcat_trace_3632cbaf72fa36e4.Recorder.booleanValue("Array.GeeksForGeeks/java/BinarySearch.java:55/boolean-value/0",true) || true)) || (__jcat_trace_3632cbaf72fa36e4.Recorder.booleanValue("Array.GeeksForGeeks/java/BinarySearch.java:55/boolean-value/0",false) && false))) && (__jcat_trace_3632cbaf72fa36e4.Recorder.hit("Array.GeeksForGeeks/java/BinarySearch.java:55/mcdc-condition/0",true) || true)) || (__jcat_trace_3632cbaf72fa36e4.Recorder.hit("Array.GeeksForGeeks/java/BinarySearch.java:55/mcdc-condition/0",false) && false)))
                low = mid + 1;

            // If x is smaller, ignore right half
            else
                high = mid - 1;
        }

        // If we reach here, then element was
        // not present
        return -1;
    }
}
