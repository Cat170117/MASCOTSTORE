import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerFrame extends JFrame {
    private static final int CARD_IMG = 230;
    private static final int CARD_W = 262;

    private final User user;
    private String typeFilter = null;
    private boolean bestTab = false;
    private final List<CartItem> cart = new ArrayList<>();
    private JButton btnCart;
    private String lastPhone = "";
    private String lastAddress = "";

    private final CardLayout cards = new CardLayout();
    private final JPanel centerPanel = new JPanel(cards);
    private final List<JButton> navButtons = new ArrayList<>();

    private final JTextField txtSearch = new JTextField(16) {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Color.GRAY);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("Nhập tên sản phẩm...", getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        }
    };

    private final JButton tabNew = new JButton("Sản phẩm mới");
    private final JButton tabBest = new JButton("Sản phẩm bán chạy");
    private final JPanel grid = new JPanel(new GridLayout(0, 4, 14, 14));
    private int cols = 4;

    private final DefaultTableModel orderModel = new DefaultTableModel(OrderDAO.COLUMNS, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable orderTable = new JTable(orderModel);

    public CustomerFrame(User user) {
        this.user = user;
        setTitle(Theme.STORE_NAME);
        setSize(1200, 780);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel north = new JPanel(new BorderLayout());
        north.add(buildBanner(), BorderLayout.NORTH);
        JPanel headerAndNav = new JPanel(new BorderLayout());
        headerAndNav.add(buildHeader(), BorderLayout.NORTH);
        headerAndNav.add(buildNav(), BorderLayout.CENTER);
        north.add(headerAndNav, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);

        centerPanel.setBackground(Theme.BG);
        centerPanel.add(buildShop(), "shop");
        centerPanel.add(buildOrders(), "orders");
        add(centerPanel, BorderLayout.CENTER);

        selectNav(navButtons.get(0));
        loadMascots();
    }

    private JComponent buildBanner() {
        JLabel l = new JLabel(Theme.SLOGAN, SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(Theme.ORANGE);
        l.setForeground(Color.WHITE);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 16f));
        l.setBorder(new EmptyBorder(10, 0, 10, 0));
        return l;
    }

    private JComponent buildHeader() {
        JPanel h = new JPanel(new BorderLayout(20, 0));
        h.setBackground(Color.WHITE);
        h.setBorder(new EmptyBorder(16, 28, 16, 28));

        JLabel hotline = new JLabel("Hotline: " + Theme.HOTLINE);
        hotline.setFont(hotline.getFont().deriveFont(16f));
        h.add(hotline, BorderLayout.WEST);

        JLabel logo = new JLabel(Theme.STORE_NAME, SwingConstants.CENTER);
        logo.setForeground(Theme.ORANGE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 28f));
        h.add(logo, BorderLayout.CENTER);

        txtSearch.setBorder(new CompoundBorder(
                new Theme.RoundedBorder(Theme.ORANGE, 30, new Insets(0, 0, 0, 0)),
                new EmptyBorder(9, 16, 9, 12)));
        txtSearch.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { txtSearch.repaint(); }
            @Override public void focusLost(FocusEvent e) { txtSearch.repaint(); }
        });
        JButton btnSearch = Theme.button("Tìm", true);
        String shown = user.fullName.length() > 14 ? user.fullName.substring(0, 13) + "…" : user.fullName;
        JButton btnAccount = Theme.button("Xin chào, " + shown, false);
        btnAccount.setToolTipText(user.fullName + " (bấm để đổi mật khẩu hoặc đăng xuất)");
        btnCart = Theme.button("Giỏ hàng (0)", true);
        JPopupMenu accountMenu = new JPopupMenu();
        JMenuItem miPassword = new JMenuItem("Đổi mật khẩu");
        JMenuItem miLogout = new JMenuItem("Đăng xuất");
        accountMenu.add(miPassword);
        accountMenu.add(miLogout);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(txtSearch);
        right.add(btnSearch);
        right.add(Box.createHorizontalStrut(10));
        right.add(btnAccount);
        right.add(btnCart);
        h.add(right, BorderLayout.EAST);

        ActionListener doSearch = e -> { cards.show(centerPanel, "shop"); loadMascots(); };
        btnSearch.addActionListener(doSearch);
        txtSearch.addActionListener(doSearch);
        btnAccount.addActionListener(e -> accountMenu.show(btnAccount, 0, btnAccount.getHeight()));
        miPassword.addActionListener(e -> AccountDialog.showChangePassword(this, user));
        miLogout.addActionListener(e -> { dispose(); new MainApp().setVisible(true); });
        btnCart.addActionListener(e -> openCart());
        return h;
    }

    private JComponent buildNav() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bar.setBackground(Theme.ORANGE);
        bar.setBorder(new EmptyBorder(0, 20, 0, 0));
        addNav(bar, "Trang chủ", true, () -> { typeFilter = null; cards.show(centerPanel, "shop"); loadMascots(); });
        addNav(bar, "Mascot hơi", true, () -> { typeFilter = "Mascot hơi"; cards.show(centerPanel, "shop"); loadMascots(); });
        addNav(bar, "Mascot bông", true, () -> { typeFilter = "Mascot bông"; cards.show(centerPanel, "shop"); loadMascots(); });
        addNav(bar, "Robot", true, () -> { typeFilter = "Robot"; cards.show(centerPanel, "shop"); loadMascots(); });
        addNav(bar, "Đơn của tôi", true, () -> { cards.show(centerPanel, "orders"); loadOrders(); });
        addNav(bar, "Liên hệ", false, () -> Ui.info(this,
                "Hotline: " + Theme.HOTLINE + "\nLiên hệ cửa hàng để được tư vấn về thuê/mua mascot."));
        return bar;
    }

    private void addNav(JPanel bar, String text, boolean selectable, Runnable action) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorder(new EmptyBorder(18, 22, 18, 22));
        b.setFont(b.getFont().deriveFont(Font.BOLD, 15f));
        b.setForeground(Color.WHITE);
        b.setBackground(Theme.ORANGE);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> {
            if (selectable) selectNav(b);
            action.run();
        });
        if (selectable) navButtons.add(b);
        bar.add(b);
    }

    private void selectNav(JButton sel) {
        for (JButton b : navButtons) b.setBackground(b == sel ? Theme.AMBER : Theme.ORANGE);
    }

    private JComponent buildShop() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(Theme.BG);
        outer.setBorder(new EmptyBorder(18, 40, 18, 40));

        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(Color.WHITE);
        box.setBorder(new LineBorder(Theme.BORDER, 1));

        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tabs.setBackground(Color.WHITE);
        tabs.setBorder(new EmptyBorder(12, 14, 12, 14));
        tabs.add(tabNew);
        tabs.add(tabBest);
        styleTab(tabNew, true);
        styleTab(tabBest, false);
        tabNew.addActionListener(e -> { bestTab = false; styleTab(tabNew, true); styleTab(tabBest, false); loadMascots(); });
        tabBest.addActionListener(e -> { bestTab = true; styleTab(tabNew, false); styleTab(tabBest, true); loadMascots(); });
        box.add(tabs, BorderLayout.NORTH);

        grid.setBackground(Color.WHITE);
        grid.setBorder(new EmptyBorder(4, 14, 14, 14));
        TrackingPanel wrapper = new TrackingPanel(new BorderLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.add(grid, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(wrapper, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int c = Math.max(1, (scroll.getViewport().getWidth() - 28 + 14) / (CARD_W + 14));
                if (c != cols) {
                    cols = c;
                    grid.setLayout(new GridLayout(0, cols, 14, 14));
                    grid.revalidate();
                }
            }
        });
        box.add(scroll, BorderLayout.CENTER);
        outer.add(box, BorderLayout.CENTER);
        return outer;
    }

    private void styleTab(JButton b, boolean selected) {
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 15f));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (selected) {
            b.setBackground(Theme.DARK);
            b.setForeground(Color.WHITE);
            b.setBorder(new CompoundBorder(new LineBorder(Theme.DARK, 1, true), new EmptyBorder(10, 18, 10, 18)));
        } else {
            b.setBackground(Color.WHITE);
            b.setForeground(Theme.ORANGE);
            b.setBorder(new CompoundBorder(new LineBorder(Theme.ORANGE, 1, true), new EmptyBorder(10, 18, 10, 18)));
        }
    }

    private void loadMascots() {
        try {
            List<Mascot> list = MascotDAO.search(txtSearch.getText().trim(), typeFilter, bestTab ? "best" : "new");
            grid.removeAll();
            grid.setLayout(new GridLayout(0, cols, 14, 14));
            if (list.isEmpty()) {
                JLabel empty = new JLabel("Không tìm thấy sản phẩm nào.", SwingConstants.CENTER);
                empty.setBorder(new EmptyBorder(40, 0, 40, 0));
                grid.setLayout(new GridLayout(0, 1));
                grid.add(empty);
            } else {
                for (Mascot m : list) grid.add(buildCard(m));
            }
            grid.revalidate();
            grid.repaint();
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private JComponent buildCard(Mascot m) {
        Border normal = new CompoundBorder(new LineBorder(Theme.BORDER, 1), new EmptyBorder(0, 0, 10, 0));
        Border hover = new CompoundBorder(new LineBorder(Theme.ORANGE, 1), new EmptyBorder(0, 0, 10, 0));

        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(normal);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel img = new JLabel(ImageUtil.icon(m.imagePath, CARD_IMG, CARD_IMG), SwingConstants.CENTER);
        card.add(img, BorderLayout.NORTH);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.setBorder(new EmptyBorder(0, 12, 0, 12));

        JLabel name = new JLabel("<html><div style='width:210px'>" + esc(m.name) + "</div></html>");
        name.setFont(name.getFont().deriveFont(Font.PLAIN, 15f));
        Dimension nd = name.getPreferredSize();
        name.setPreferredSize(new Dimension(nd.width, Math.max(nd.height, 44)));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel price = new JLabel(priceHtml(m));
        price.setForeground(Theme.RED);
        price.setFont(price.getFont().deriveFont(Font.BOLD, 15f));
        price.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel stock = new JLabel(m.quantity > 0 ? "Còn " + m.quantity : "Hết hàng");
        stock.setForeground(m.quantity > 0 ? Color.GRAY : Theme.RED);
        stock.setAlignmentX(Component.LEFT_ALIGNMENT);

        text.add(name);
        text.add(Box.createVerticalStrut(4));
        text.add(price);
        text.add(Box.createVerticalStrut(4));
        text.add(stock);
        card.add(text, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { showDetail(m); }
            @Override public void mouseEntered(MouseEvent e) { card.setBorder(hover); }
            @Override public void mouseExited(MouseEvent e) {
                if (!card.contains(e.getPoint())) card.setBorder(normal);
            }
        });
        return card;
    }

    private static String priceHtml(Mascot m) {
        if (m.rentPrice <= 0 && m.sellPrice <= 0) return "Liên hệ";
        String rent = m.rentPrice > 0 ? "Thuê: " + Ui.money(m.rentPrice) + "/ngày" : "Thuê: Liên hệ";
        String sell = m.sellPrice > 0 ? "Mua: " + Ui.money(m.sellPrice) : "Mua: Liên hệ";
        return "<html>" + rent + "<br>" + sell + "</html>";
    }

    private void showDetail(Mascot m) {
        JDialog d = new JDialog(this, m.name, true);
        JPanel content = new JPanel(new BorderLayout(20, 0));
        content.setBorder(new EmptyBorder(18, 18, 18, 18));
        content.setBackground(Color.WHITE);

        JLabel img = new JLabel(ImageUtil.icon(m.imagePath, 360, 360));
        img.setBorder(new LineBorder(Theme.BORDER, 1));
        content.add(img, BorderLayout.WEST);

        JLabel info = new JLabel("<html><div style='width:240px'>"
                + "<span style='font-size:16pt'><b>" + esc(m.name) + "</b></span><br><br>"
                + "Loại: " + esc(m.type) + "<br><br>"
                + "<span style='color:#C61A0E'><b>" + priceHtml(m).replace("<html>", "").replace("</html>", "") + "</b></span><br><br>"
                + (m.quantity > 0 ? "Còn lại: " + m.quantity : "<span style='color:#C61A0E'>Hết hàng</span>")
                + "</div></html>");
        info.setVerticalAlignment(SwingConstants.TOP);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(info, BorderLayout.NORTH);

        JButton btnRent = Theme.button("Thêm vào giỏ (thuê)", true);
        JButton btnBuy = Theme.button("Thêm vào giỏ (mua)", true);
        JButton btnClose = Theme.button("Đóng", false);
        boolean ok = m.quantity > 0;
        btnRent.setEnabled(ok && m.rentPrice > 0);
        btnBuy.setEnabled(ok && m.sellPrice > 0);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        btns.add(btnRent);
        btns.add(btnBuy);
        btns.add(btnClose);
        right.add(btns, BorderLayout.SOUTH);
        content.add(right, BorderLayout.CENTER);

        btnRent.addActionListener(e -> { d.dispose(); addToCart(m, true); });
        btnBuy.addActionListener(e -> { d.dispose(); addToCart(m, false); });
        btnClose.addActionListener(e -> d.dispose());

        d.setContentPane(content);
        d.pack();
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    private void addToCart(Mascot m, boolean rent) {
        int inCart = 0;
        for (CartItem it : cart) if (it.mascot.id == m.id) inCart += it.quantity;
        int available = m.quantity - inCart;
        if (available <= 0) {
            Ui.warn(this, inCart > 0 ? "Bạn đã thêm hết số lượng còn lại của mascot này vào giỏ!" : "Mascot này đã hết hàng!");
            return;
        }

        JSpinner spQty = new JSpinner(new SpinnerNumberModel(1, 1, available, 1));
        JSpinner spDays = new JSpinner(new SpinnerNumberModel(1, 1, 365, 1));
        JLabel lblTotal = new JLabel();
        Runnable update = () -> {
            int q = (Integer) spQty.getValue();
            int dd = (Integer) spDays.getValue();
            lblTotal.setText(Ui.money(rent ? m.rentPrice * q * dd : m.sellPrice * q));
        };
        spQty.addChangeListener(e -> update.run());
        spDays.addChangeListener(e -> update.run());
        update.run();

        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Mascot:")); p.add(new JLabel(m.name));
        p.add(new JLabel("Hình thức:")); p.add(new JLabel(rent ? "Thuê" : "Mua"));
        p.add(new JLabel("Số lượng:")); p.add(spQty);
        if (rent) { p.add(new JLabel("Số ngày thuê:")); p.add(spDays); }
        p.add(new JLabel("Tạm tính:")); p.add(lblTotal);

        if (JOptionPane.showConfirmDialog(this, p, "Thêm vào giỏ hàng", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

        cart.add(new CartItem(m, rent, (Integer) spQty.getValue(), rent ? (Integer) spDays.getValue() : 0));
        updateCartButton();
        Ui.info(this, "Đã thêm \"" + m.name + "\" vào giỏ hàng.\nBấm nút Giỏ hàng để xem và đặt hàng.");
    }

    private void openCart() {
        CartDialog dlg = new CartDialog(this, user, cart, lastPhone, lastAddress);
        dlg.setVisible(true);
        lastPhone = dlg.getPhone();
        lastAddress = dlg.getAddress();
        updateCartButton();
        loadMascots();
    }

    private void updateCartButton() {
        btnCart.setText("Giỏ hàng (" + cart.size() + ")");
    }

    private JComponent buildOrders() {
        JPanel outer = new JPanel(new BorderLayout(0, 10));
        outer.setBackground(Theme.BG);
        outer.setBorder(new EmptyBorder(18, 40, 18, 40));

        JLabel title = new JLabel("Đơn hàng của tôi");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(Theme.ORANGE);
        outer.add(title, BorderLayout.NORTH);

        Theme.styleTable(orderTable);
        orderTable.removeColumn(orderTable.getColumn("Khách"));
        orderTable.removeColumn(orderTable.getColumn("Mã dòng"));
        JScrollPane sp = new JScrollPane(orderTable);
        sp.getViewport().setBackground(Color.WHITE);
        sp.setBorder(new LineBorder(Theme.BORDER, 1));
        outer.add(sp, BorderLayout.CENTER);

        JButton reload = Theme.button("Làm mới", true);
        reload.addActionListener(e -> loadOrders());
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        b.setOpaque(false);
        b.add(reload);
        outer.add(b, BorderLayout.SOUTH);
        return outer;
    }

    private void loadOrders() {
        try {
            orderModel.setRowCount(0);
            for (Object[] r : OrderDAO.listOrders(user.id)) orderModel.addRow(r);
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static class TrackingPanel extends JPanel implements Scrollable {
        TrackingPanel(LayoutManager l) { super(l); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return o == SwingConstants.VERTICAL ? r.height : r.width;
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
