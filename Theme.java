import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.Enumeration;

public class Theme {
    public static final String STORE_NAME = "MASCOT STORE";
    public static final String SLOGAN = "Cho thuê & bán mascot - biến mọi ý tưởng thành hiện thực!";
    public static final String HOTLINE = "090 000 0000";

    public static final Color ORANGE = new Color(0xFF, 0x50, 0x08);
    public static final Color AMBER = new Color(0xFF, 0xA5, 0x00);
    public static final Color RED = new Color(0xC6, 0x1A, 0x0E);
    public static final Color DARK = new Color(0x1A, 0x1A, 0x1A);
    public static final Color BG = new Color(0xF4, 0xF4, 0xF4);
    public static final Color BORDER = new Color(0xDD, 0xDD, 0xDD);

    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        Font base = new Font("SansSerif", Font.PLAIN, 14);
        for (Enumeration<Object> keys = UIManager.getDefaults().keys(); keys.hasMoreElements(); ) {
            Object k = keys.nextElement();
            if (UIManager.get(k) instanceof Font) UIManager.put(k, new FontUIResource(base));
        }
        UIManager.put("Table.selectionBackground", new Color(0xFF, 0xE0, 0xCC));
        UIManager.put("Table.selectionForeground", Color.BLACK);
    }

    public static JButton button(String text, boolean filled) {
        JButton b = new JButton(text);
        styleButton(b, filled);
        return b;
    }

    public static void styleButton(JButton b, boolean filled) {
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        if (filled) {
            b.setBackground(ORANGE);
            b.setForeground(Color.WHITE);
            b.setBorder(new EmptyBorder(8, 18, 8, 18));
        } else {
            b.setBackground(Color.WHITE);
            b.setForeground(ORANGE);
            b.setBorder(new CompoundBorder(new LineBorder(ORANGE, 1, true), new EmptyBorder(7, 16, 7, 16)));
        }
    }

    public static void styleTable(JTable t) {
        t.setRowHeight(Math.max(t.getRowHeight(), 28));
        t.setGridColor(BORDER);
        JTableHeader h = t.getTableHeader();
        h.setBackground(ORANGE);
        h.setForeground(Color.WHITE);
        h.setFont(h.getFont().deriveFont(Font.BOLD));
        h.setReorderingAllowed(false);
    }

    public static class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int arc;
        private final Insets insets;

        public RoundedBorder(Color color, int arc, Insets insets) {
            this.color = color;
            this.arc = arc;
            this.insets = insets;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(x, y, w - 2, h - 2, arc, arc);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) { return insets; }
    }
}
