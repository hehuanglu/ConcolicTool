
class CountElementsWithStrictlySmallerandGreaterElements {
  public int countElements(int[] nums) {
    int minValue = nums[0];
    int maxValue = nums[0];
    for (int i = 0; ((((((i < nums.length) && (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:33/boolean-value/0",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:33/boolean-value/0",false) && false))) && (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:27",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:27",false) && false)); i++) {
      minValue = Math.min(minValue, nums[i]);
      maxValue = Math.max(maxValue, nums[i]);
    }
    int count = 0;
    for (int i = 0; ((((((i < nums.length) && (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:72/boolean-value/0",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:72/boolean-value/0",false) && false))) && (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:66",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:66",false) && false)); i++) {
      int num = nums[i];
      if ((((((((((num > minValue) && (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:89/boolean-value/0",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:89/boolean-value/0",false) && false))) && (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:88/short-circuit/1",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:88/short-circuit/1",false) && false)) && ((((((num < maxValue) && (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:92/boolean-value/0",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.booleanValue("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:92/boolean-value/0",false) && false))) && (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:92/mcdc-condition/0",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:92/mcdc-condition/0",false) && false))) && (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:87",true) || true)) || (__jcat_trace_18d78dc1c4b250ed.Recorder.hit("Array.LeetCode/java/CountElementsWithStrictlySmallerandGreaterElements.java:87",false) && false))) {
        count++;
      }
    }
    return count;
  }
}
