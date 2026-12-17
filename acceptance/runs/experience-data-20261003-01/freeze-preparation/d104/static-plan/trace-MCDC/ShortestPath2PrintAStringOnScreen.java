public class ShortestPath2PrintAStringOnScreen {
    public static int FindPath(String s) {

        // Initial position on the grid
        int curX = 0, curY = 0;

        // To store total steps required
        int res = 0;

        // Traverse each character in the string
        for (int i = 0; ((((((i < s.length()) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:33/boolean-value/0",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:33/boolean-value/0",false) && false))) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:27",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:27",false) && false)); i++) {

            char ch = s.charAt(i);

            // Convert character to grid position
            int nextX = (ch - 'a') / __jcat_trace_6e29eb0b0fbbf3cc.Recorder.divisor("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:53/operator/1/divisor-nonzero/0",(5));
            int nextY = (ch - 'a') % __jcat_trace_6e29eb0b0fbbf3cc.Recorder.divisor("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:63/operator/1/divisor-nonzero/0",(5));

            // Move UP
            while (((((((curX > nextX) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:70/boolean-value/0",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:70/boolean-value/0",false) && false))) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:69",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:69",false) && false))) {
                res++;
                curX--;
            }

            // Move LEFT
            while (((((((curY > nextY) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:81/boolean-value/0",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:81/boolean-value/0",false) && false))) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:80",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:80",false) && false))) {
                res++;
                curY--;
            }

            // Move DOWN
            while (((((((curX < nextX) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:92/boolean-value/0",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:92/boolean-value/0",false) && false))) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:91",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:91",false) && false))) {
                res++;
                curX++;
            }

            // Move RIGHT
            while (((((((curY < nextY) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:103/boolean-value/0",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.booleanValue("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:103/boolean-value/0",false) && false))) && (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:102",true) || true)) || (__jcat_trace_6e29eb0b0fbbf3cc.Recorder.hit("String.GeeksForGeeks/java/ShortestPath2PrintAStringOnScreen.java:102",false) && false))) {
                res++;
                curY++;
            }

            // Press the character
            res++;
        }

        return res;
    }
}
