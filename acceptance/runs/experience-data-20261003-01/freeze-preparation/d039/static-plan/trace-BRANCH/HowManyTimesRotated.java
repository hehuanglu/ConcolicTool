

import java.util.Scanner;

/*
    Problem Statement:
    Given an array, find out how many times it has to been rotated
    from its initial sorted position.
    Input-Output:
    Eg. [11,12,15,18,2,5,6,8]
    It has been rotated: 4 times
    (One rotation means putting the first element to the end)
    Note: The array cannot contain duplicates

    Logic:
    The position of the minimum element will give the number of times the array has been rotated
    from its initial sorted position.
    Eg. For [2,5,6,8,11,12,15,18], 1 rotation gives [5,6,8,11,12,15,18,2], 2 rotations
   [6,8,11,12,15,18,2,5] and so on. Finding the minimum element will take O(N) time but, we can  use
   Binary Search to find the minimum element, we can reduce the complexity to O(log N). If we look
   at the rotated array, to identify the minimum element (say a[i]), we observe that
   a[i-1]>a[i]<a[i+1].

    Some other test cases:
    1. [1,2,3,4] Number of rotations: 0 or 4(Both valid)
    2. [15,17,2,3,5] Number of rotations: 3
 */
final class HowManyTimesRotated {
    private HowManyTimesRotated() {
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = sc.nextInt();
        }

        System.out.println("The array has been rotated " + rotated(a) + " times");
        sc.close();
    }

    public static int rotated(int[] a) {
        int low = 0;
        int high = a.length - 1;
        int mid = 0; // low + (high-low)/2 = (low + high)/2

        while (((((((low <= high) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:122/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:122/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:121",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:121",false) && false))) {
            mid = low + (high - low) / __jcat_trace_8df945cdbe37fd19.Recorder.divisor("Array.TheAlgorithms/java/HowManyTimesRotated.java:131/operator/1/divisor-nonzero/0",(2));

            if ((((((((((a[mid] < a[mid - 1]) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:139/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:139/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:138/short-circuit/1",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:138/short-circuit/1",false) && false)) && ((((((a[mid] < a[mid + 1]) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:148/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:148/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:148/mcdc-condition/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:148/mcdc-condition/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:137",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:137",false) && false))) {
                break;
            } else if ((((((((((a[mid] > a[mid - 1]) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:161/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:161/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:160/short-circuit/1",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:160/short-circuit/1",false) && false)) && ((((((a[mid] < a[mid + 1]) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:170/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:170/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:170/mcdc-condition/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:170/mcdc-condition/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:159",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:159",false) && false))) {
                high = mid + 1;
            } else if ((((((((((a[mid] > a[mid - 1]) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:188/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:188/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:187/short-circuit/1",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:187/short-circuit/1",false) && false)) && ((((((a[mid] > a[mid + 1]) && (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:197/boolean-value/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.booleanValue("Array.TheAlgorithms/java/HowManyTimesRotated.java:197/boolean-value/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:197/mcdc-condition/0",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:197/mcdc-condition/0",false) && false))) && (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:186",true) || true)) || (__jcat_trace_8df945cdbe37fd19.Recorder.hit("Array.TheAlgorithms/java/HowManyTimesRotated.java:186",false) && false))) {
                low = mid - 1;
            }
        }

        return mid;
    }
}
