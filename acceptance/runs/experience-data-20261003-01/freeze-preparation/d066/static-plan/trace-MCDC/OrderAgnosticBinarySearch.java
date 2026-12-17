

// URL: https://www.geeksforgeeks.org/order-agnostic-binary-search/

/* Order Agnostic Binary Search is an algorithm where we do not know whether the given
   sorted array is ascending or descending order.
   We declare a boolean variable to find whether the array is ascending order.
   In the while loop, we use the two pointer method (start and end) to get the middle element.
   if the middle element is equal to our target element, then that is the answer.
   If not, then we check if the array is ascending or descending order.
   Depending upon the condition, respective statements will be executed and we will get our answer.
 */

public final class OrderAgnosticBinarySearch {
    private OrderAgnosticBinarySearch() {
    }

    static int binSearchAlgo(int[] arr, int start, int end, int target) {

        // Checking whether the given array is ascending order
        boolean ascOrd = (((arr[start] < arr[end]) && (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:32/boolean-value/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:32/boolean-value/0",false) && false));

        while (((((((start <= end) && (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:40/boolean-value/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:40/boolean-value/0",false) && false))) && (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:39",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:39",false) && false))) {
            int middle = start + (end - start) / __jcat_trace_d3edf13a241c3bb4.Recorder.divisor("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:50/operator/1/divisor-nonzero/0",(2));

            // Check if the desired element is present at the middle position
            if (((((((arr[middle] == target) && (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:57/boolean-value/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:57/boolean-value/0",false) && false))) && (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:57/mcdc-condition/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:57/mcdc-condition/0",false) && false))) {
                return middle; // returns the index of the middle element
            }
            if (((((((ascOrd) && (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:66/boolean-value/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:66/boolean-value/0",false) && false))) && (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:66/mcdc-condition/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:66/mcdc-condition/0",false) && false))) {
                // Ascending order
                if (((((((arr[middle] < target) && (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:69/boolean-value/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:69/boolean-value/0",false) && false))) && (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:69/mcdc-condition/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:69/mcdc-condition/0",false) && false))) {
                    start = middle + 1;
                } else {
                    end = middle - 1;
                }
            } else {
                // Descending order
                if (((((((arr[middle] > target) && (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:90/boolean-value/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.booleanValue("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:90/boolean-value/0",false) && false))) && (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:90/mcdc-condition/0",true) || true)) || (__jcat_trace_d3edf13a241c3bb4.Recorder.hit("Array.TheAlgorithms/java/OrderAgnosticBinarySearch.java:90/mcdc-condition/0",false) && false))) {
                    start = middle + 1;
                } else {
                    end = middle - 1;
                }
            }
        }
        // Element is not present
        return -1;
    }
}
