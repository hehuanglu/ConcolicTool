public class SelectionSort {
       static int[] selectionSort(int[] arr){
        int n = arr.length;
        for (int i = 0; ((((((i < n - 1) && (__jcat_trace_f91e2cde913f4687.Recorder.booleanValue("Array.GeeksForGeeks/java/SelectionSort.java:29/boolean-value/0",true) || true)) || (__jcat_trace_f91e2cde913f4687.Recorder.booleanValue("Array.GeeksForGeeks/java/SelectionSort.java:29/boolean-value/0",false) && false))) && (__jcat_trace_f91e2cde913f4687.Recorder.hit("Array.GeeksForGeeks/java/SelectionSort.java:23",true) || true)) || (__jcat_trace_f91e2cde913f4687.Recorder.hit("Array.GeeksForGeeks/java/SelectionSort.java:23",false) && false)); i++) {
          
            // Assume the current position holds
            // the minimum element
            int min_idx = i;

            // Iterate through the unsorted portion
            // to find the actual minimum
            for (int j = i + 1; ((((((j < n) && (__jcat_trace_f91e2cde913f4687.Recorder.booleanValue("Array.GeeksForGeeks/java/SelectionSort.java:50/boolean-value/0",true) || true)) || (__jcat_trace_f91e2cde913f4687.Recorder.booleanValue("Array.GeeksForGeeks/java/SelectionSort.java:50/boolean-value/0",false) && false))) && (__jcat_trace_f91e2cde913f4687.Recorder.hit("Array.GeeksForGeeks/java/SelectionSort.java:42",true) || true)) || (__jcat_trace_f91e2cde913f4687.Recorder.hit("Array.GeeksForGeeks/java/SelectionSort.java:42",false) && false)); j++) {
                if (((((((arr[j] < arr[min_idx]) && (__jcat_trace_f91e2cde913f4687.Recorder.booleanValue("Array.GeeksForGeeks/java/SelectionSort.java:57/boolean-value/0",true) || true)) || (__jcat_trace_f91e2cde913f4687.Recorder.booleanValue("Array.GeeksForGeeks/java/SelectionSort.java:57/boolean-value/0",false) && false))) && (__jcat_trace_f91e2cde913f4687.Recorder.hit("Array.GeeksForGeeks/java/SelectionSort.java:57/mcdc-condition/0",true) || true)) || (__jcat_trace_f91e2cde913f4687.Recorder.hit("Array.GeeksForGeeks/java/SelectionSort.java:57/mcdc-condition/0",false) && false))) {
                  
                    // Update min_idx if a smaller element
                    // is found
                    min_idx = j;
                }
            }

            // Move minimum element to its
            // correct position
            int temp = arr[i];
            arr[i] = arr[min_idx];
            arr[min_idx] = temp;           
        }
        return arr;
    }
}
