
class ConcatenationofArray {
  public int[] getConcatenation(int[] nums) {
    int[] ans = new int[nums.length * 2];
    for (int i = 0; ((((((i < nums.length) && (__jcat_trace_ed603abc6d2d1a0d.Recorder.booleanValue("Array.LeetCode/java/ConcatenationofArray.java:36/boolean-value/0",true) || true)) || (__jcat_trace_ed603abc6d2d1a0d.Recorder.booleanValue("Array.LeetCode/java/ConcatenationofArray.java:36/boolean-value/0",false) && false))) && (__jcat_trace_ed603abc6d2d1a0d.Recorder.hit("Array.LeetCode/java/ConcatenationofArray.java:30",true) || true)) || (__jcat_trace_ed603abc6d2d1a0d.Recorder.hit("Array.LeetCode/java/ConcatenationofArray.java:30",false) && false)); i++) {
      ans[i + nums.length] = ans[i] = nums[i];
    }
    return ans;
  }
}
