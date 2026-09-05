public class ObjectAliasShadow {
    private int value = 3;
    public int update(int value) {
        ObjectAliasShadow alias = this;
        alias.value = value;
        return this.value;
    }
}
