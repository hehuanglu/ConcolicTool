public class MockStatic {
    public static int calculate(int x) { return ExternalApi.score(x) + 1; }
}
class ExternalApi {
    static int score(int x) { return x * 2; }
}
