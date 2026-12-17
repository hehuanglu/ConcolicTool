

/**
 * The MaximumProductSubarray class implements the algorithm to find the
 * maximum product of a contiguous subarray within a given array of integers.
 *
 * <p>Given an array of integers (which may contain positive numbers, negative
 * numbers, and zeros), this algorithm finds the contiguous subarray that has
 * the largest product. The algorithm handles negative numbers efficiently by
 * tracking both maximum and minimum products, since a negative number can turn
 * a minimum product into a maximum product.</p>
 *
 * <p>This implementation uses a dynamic programming approach that runs in O(n)
 * time complexity and O(1) space complexity, making it highly efficient for
 * large arrays.</p>
 */
public final class MaximumProductSubarray {

    private MaximumProductSubarray() {
        // Prevent instantiation
    }

    /**
     * Finds the maximum product of any contiguous subarray in the given array.
     *
     * @param nums an array of integers which may contain positive, negative,
     *             and zero values.
     * @return the maximum product of a contiguous subarray. Returns 0 if the
     *         array is null or empty.
     */
    public static int maxProduct(int[] nums) {
        if ((((((((((nums == null) && (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:22/boolean-value/0",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:22/boolean-value/0",false) && false))) && (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:21/short-circuit/1",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:21/short-circuit/1",false) && false)) || ((((((nums.length == 0) && (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:25/boolean-value/0",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:25/boolean-value/0",false) && false))) && (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:25/mcdc-condition/0",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:25/mcdc-condition/0",false) && false))) && (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:20",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:20",false) && false))) {
            return 0;
        }

        long maxProduct = nums[0];
        long currentMax = nums[0];
        long currentMin = nums[0];

        for (int i = 1; ((((((i < nums.length) && (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:60/boolean-value/0",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:60/boolean-value/0",false) && false))) && (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:54",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:54",false) && false)); i++) {
            // Swap currentMax and currentMin if current number is negative
            if (((((((nums[i] < 0) && (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:69/boolean-value/0",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.booleanValue("Array.TheAlgorithms/java/MaximumProductSubarray.java:69/boolean-value/0",false) && false))) && (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:68",true) || true)) || (__jcat_trace_56eba0b2836f3a7f.Recorder.hit("Array.TheAlgorithms/java/MaximumProductSubarray.java:68",false) && false))) {
                long temp = currentMax;
                currentMax = currentMin;
                currentMin = temp;
            }

            // Update currentMax and currentMin
            currentMax = Math.max(nums[i], currentMax * nums[i]);
            currentMin = Math.min(nums[i], currentMin * nums[i]);

            // Update global max product
            maxProduct = Math.max(maxProduct, currentMax);
        }

        return (int) maxProduct;
    }
}
