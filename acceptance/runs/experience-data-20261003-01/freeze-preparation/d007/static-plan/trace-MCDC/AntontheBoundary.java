class AntontheBoundary {
    public int returnToBoundaryCount(int[] nums) {
        int currPosition = 0;
        int count = 0;
        for (int i = 0; ((((((i < nums.length) && (__jcat_trace_46088afe9801f996.Recorder.booleanValue("Array.LeetCode/java/AntontheBoundary.java:29/boolean-value/0",true) || true)) || (__jcat_trace_46088afe9801f996.Recorder.booleanValue("Array.LeetCode/java/AntontheBoundary.java:29/boolean-value/0",false) && false))) && (__jcat_trace_46088afe9801f996.Recorder.hit("Array.LeetCode/java/AntontheBoundary.java:23",true) || true)) || (__jcat_trace_46088afe9801f996.Recorder.hit("Array.LeetCode/java/AntontheBoundary.java:23",false) && false)); i++) {
            currPosition += nums[i];
            if (((((((currPosition == 0) && (__jcat_trace_46088afe9801f996.Recorder.booleanValue("Array.LeetCode/java/AntontheBoundary.java:44/boolean-value/0",true) || true)) || (__jcat_trace_46088afe9801f996.Recorder.booleanValue("Array.LeetCode/java/AntontheBoundary.java:44/boolean-value/0",false) && false))) && (__jcat_trace_46088afe9801f996.Recorder.hit("Array.LeetCode/java/AntontheBoundary.java:44/mcdc-condition/0",true) || true)) || (__jcat_trace_46088afe9801f996.Recorder.hit("Array.LeetCode/java/AntontheBoundary.java:44/mcdc-condition/0",false) && false))) {
                count++;
            }
        }
        return count;
    }
}
