import javax.swing.*;
import java.awt.Component;
import java.text.DecimalFormat;

public class Ui {
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0");

    public static String money(double v) { return MONEY.format(v) + " đ"; }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Chú ý", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, Exception ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(parent, "Lỗi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
    }
}
