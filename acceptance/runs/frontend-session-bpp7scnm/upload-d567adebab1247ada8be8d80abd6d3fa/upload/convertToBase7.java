package convertToBase7;

public class convertToBase7 {
    public String convertToBase7(int num) {
        if (num == 0)
            return "0";

        int n = Math.abs(num);
        String res = "";

        while (n > 0) {
            res = (n % 7) + res; // Def: res mới phụ thuộc res cũ
            n /= 7; // Def: n mới phụ thuộc n cũ
        }

        return (num < 0) ? "-" + res : res;
    }
}
