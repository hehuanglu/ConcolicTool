import java.util.List;
public class ListGetSize {
    public static int first(List<Integer> values) {
        return values.size() == 0 ? -1 : values.get(0);
    }
}
