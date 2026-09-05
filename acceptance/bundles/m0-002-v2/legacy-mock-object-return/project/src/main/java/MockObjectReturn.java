public class MockObjectReturn {
    public static int calculate(int x) { return ExternalFactory.create(x).value; }
}
class ExternalFactory {
    static Result create(int x) { return new Result(x); }
}
class Result {
    final int value;
    Result(int value) { this.value = value; }
}
