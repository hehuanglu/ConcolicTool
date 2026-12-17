public class LinearSearch {
     public static int search(int[] arr, int x)
    {
        // Iterate over the array in order to
        // find the key x
        for (int i = 0; ((((((i < arr.length) && (__jcat_trace_b9e9801a82ba3856.Recorder.booleanValue("Array.GeeksForGeeks/java/LinearSearch.java:24/boolean-value/0",true) || true)) || (__jcat_trace_b9e9801a82ba3856.Recorder.booleanValue("Array.GeeksForGeeks/java/LinearSearch.java:24/boolean-value/0",false) && false))) && (__jcat_trace_b9e9801a82ba3856.Recorder.hit("Array.GeeksForGeeks/java/LinearSearch.java:18",true) || true)) || (__jcat_trace_b9e9801a82ba3856.Recorder.hit("Array.GeeksForGeeks/java/LinearSearch.java:18",false) && false)); i++) {
            if (((((((arr[i] == x) && (__jcat_trace_b9e9801a82ba3856.Recorder.booleanValue("Array.GeeksForGeeks/java/LinearSearch.java:33/boolean-value/0",true) || true)) || (__jcat_trace_b9e9801a82ba3856.Recorder.booleanValue("Array.GeeksForGeeks/java/LinearSearch.java:33/boolean-value/0",false) && false))) && (__jcat_trace_b9e9801a82ba3856.Recorder.hit("Array.GeeksForGeeks/java/LinearSearch.java:33/mcdc-condition/0",true) || true)) || (__jcat_trace_b9e9801a82ba3856.Recorder.hit("Array.GeeksForGeeks/java/LinearSearch.java:33/mcdc-condition/0",false) && false)))
                return i;
        }
        return -1;
    }
}
