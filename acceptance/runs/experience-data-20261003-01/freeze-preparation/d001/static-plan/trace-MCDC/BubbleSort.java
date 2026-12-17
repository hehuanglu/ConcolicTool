public class BubbleSort {
    // An optimized version of Bubble Sort
    static int[] bubbleSort(int[] arr){
        int i, j, temp;
        boolean swapped;
        int n = arr.length;
        for (i = 0; ((((((i < n - 1) && (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:39/boolean-value/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:39/boolean-value/0",false) && false))) && (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:35",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:35",false) && false)); i++) {
            __jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:48/boolean-value/0",(swapped = false));
            for (j = 0; ((((((j < n - i - 1) && (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:55/boolean-value/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:55/boolean-value/0",false) && false))) && (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:51",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:51",false) && false)); j++) {
                if (((((((arr[j] > arr[j + 1]) && (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:65/boolean-value/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:65/boolean-value/0",false) && false))) && (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:65/mcdc-condition/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:65/mcdc-condition/0",false) && false))) {
                    
                    // Swap arr[j] and arr[j+1]
                    temp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = temp;
                    __jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:100/boolean-value/0",(swapped = true));
                }
            }

            // If no two elements were
            // swapped by inner loop, then break
            if ((((((((((swapped) && (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:105/boolean-value/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:105/boolean-value/0",false) && false)) == false) && (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:104/boolean-value/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.booleanValue("Array.GeeksForGeeks/java/BubbleSort.java:104/boolean-value/0",false) && false))) && (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:104/mcdc-condition/0",true) || true)) || (__jcat_trace_1208f60e154a475e.Recorder.hit("Array.GeeksForGeeks/java/BubbleSort.java:104/mcdc-condition/0",false) && false)))
                break;
        }
        return arr;
    }

    // Function to print an array
    static void printArray(int arr[], int size){
        int i;
        for (i = 0; i < size; i++)
            System.out.print(arr[i] + " ");
        System.out.println();
    }
}