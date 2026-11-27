import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.sql.SQLException;

public class ManagerFrame extends JFrame {
    private static final String[] TYPES = {"Mascot hơi", "Mascot bông", "Robot"};
    private static final int PREVIEW = 180;

    private final User user;

    private final MascotTableModel mascotModel = new MascotTableModel();
    private final JTable mascotTable = MascotTableModel.newTable(mascotModel);
    private final JTextField txtSearch = new JTextField(15);
    private final JComboBox<String> cbFilter = new JComboBox<>();
    private final JTextField txtName = new JTextField(14), txtRent = new JTextField(14),
            txtSell = new JTextField(14), txtQty = new JTextField(14);
    private final JComboBox<String> cbType = new JComboBox<>(TYPES);
    private final JLabel lblImage = new JLabel();
    private int selectedId = -1;
    private String originalImagePath;
    private String currentImagePath;
    private File pendingImage;

    private final DefaultTableModel orderModel = new DefaultTableModel(OrderDAO.COLUMNS, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable orderTable = new JTable(orderModel);

    private final JLabel[] statValues = new JLabel[8];

    private final DefaultTableModel accountModel = new DefaultTableModel(
            new String[]{"ID", "Tài khoản", "Họ tên", "Câu hỏi bảo mật"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable accountTable = new JTable(accountModel);

    public ManagerFrame(User user) {
        this.user = user;
        setTitle("Quản lý Mascot (Manager)");
        setSize(1050, 640);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        cbFilter.addItem("Tất cả");
        for (String t : TYPES) cbFilter.addItem(t);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.ORANGE);
        top.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        JLabel lblHello = new JLabel(Theme.STORE_NAME + "  |  Xin chào, " + user.fullName + " (Quản lý)");
        lblHello.setForeground(Color.WHITE);
        lblHello.setFont(lblHello.getFont().deriveFont(Font.BOLD, 16f));
        top.add(lblHello, BorderLayout.WEST);
        JButton btnLogout = new JButton("Đăng xuất");
        Theme.styleButton(btnLogout, false);
        btnLogout.addActionListener(e -> { dispose(); new MainApp().setVisible(true); });
        JButton btnPassword = new JButton("Đổi mật khẩu");
        Theme.styleButton(btnPassword, false);
        btnPassword.addActionListener(e -> AccountDialog.showChangePassword(this, user));
        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBar.setOpaque(false);
        rightBar.add(btnPassword);
        rightBar.add(btnLogout);
        top.add(rightBar, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Sản phẩm", buildProductTab());
        tabs.addTab("Đơn hàng", buildOrderTab());
        tabs.addTab("Thống kê", buildStatsTab());
        tabs.addTab("Tài khoản", buildAccountTab());
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) loadOrders();
            else if (tabs.getSelectedIndex() == 2) loadStats();
            else if (tabs.getSelectedIndex() == 3) loadAccounts();
        });
        add(tabs, BorderLayout.CENTER);

        Theme.styleTable(mascotTable);
        Theme.styleTable(orderTable);
        Theme.styleTable(accountTable);
        clearForm();
        loadMascots();
    }

    private JPanel buildProductTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(new JLabel("Tìm tên:"));
        search.add(txtSearch);
        search.add(new JLabel("Loại:"));
        search.add(cbFilter);
        JButton btnSearch = new JButton("Tìm");
        search.add(btnSearch);
        btnSearch.addActionListener(e -> loadMascots());
        txtSearch.addActionListener(e -> loadMascots());
        cbFilter.addActionListener(e -> loadMascots());

        p.add(search, BorderLayout.NORTH);
        p.add(new JScrollPane(mascotTable), BorderLayout.CENTER);
        p.add(buildForm(), BorderLayout.EAST);

        mascotTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) onRowSelected();
        });
        return p;
    }

    private JPanel buildForm() {
        JPanel f = new JPanel(new GridBagLayout());
        f.setBorder(BorderFactory.createTitledBorder("Thông tin Mascot"));
        int r = 0;
        addRow(f, r++, "Tên:", txtName);
        addRow(f, r++, "Phân loại:", cbType);
        addRow(f, r++, "Giá thuê/ngày:", txtRent);
        addRow(f, r++, "Giá bán:", txtSell);
        addRow(f, r++, "Số lượng:", txtQty);

        lblImage.setPreferredSize(new Dimension(PREVIEW, PREVIEW));
        lblImage.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        addWide(f, r++, lblImage);

        JButton btnChoose = new JButton("Chọn ảnh...");
        JButton btnRemove = new JButton("Bỏ ảnh");
        JPanel imgBtns = new JPanel(new GridLayout(1, 2, 6, 0));
        imgBtns.add(btnChoose);
        imgBtns.add(btnRemove);
        addWide(f, r++, imgBtns);

        JButton btnAdd = new JButton("Thêm");
        JButton btnUpdate = new JButton("Sửa");
        JButton btnDelete = new JButton("Xóa");
        JButton btnClear = new JButton("Làm mới form");
        JPanel btns = new JPanel(new GridLayout(2, 2, 6, 6));
        Theme.styleButton(btnAdd, true);
        Theme.styleButton(btnUpdate, true);
        Theme.styleButton(btnDelete, false);
        Theme.styleButton(btnClear, false);
        Theme.styleButton(btnChoose, false);
        Theme.styleButton(btnRemove, false);
        btns.add(btnAdd); btns.add(btnUpdate); btns.add(btnDelete); btns.add(btnClear);
        addWide(f, r++, btns);

        btnChoose.addActionListener(e -> chooseImage());
        btnRemove.addActionListener(e -> { pendingImage = null; currentImagePath = null; refreshPreview(); });
        btnAdd.addActionListener(e -> addMascot());
        btnUpdate.addActionListener(e -> updateMascot());
        btnDelete.addActionListener(e -> deleteMascot());
        btnClear.addActionListener(e -> clearForm());
        return f;
    }

    private static void addRow(JPanel p, int row, String label, JComponent c) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.gridy = row;
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        p.add(new JLabel(label), g);
        g.gridx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        p.add(c, g);
    }

    private static void addWide(JPanel p, int row, JComponent c) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 4, 4, 4);
        g.gridy = row;
        g.gridx = 0;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        p.add(c, g);
    }

    private void onRowSelected() {
        int r = mascotTable.getSelectedRow();
        if (r < 0) return;
        Mascot m = mascotModel.get(r);
        selectedId = m.id;
        txtName.setText(m.name);
        cbType.setSelectedItem(m.type);
        txtRent.setText(num(m.rentPrice));
        txtSell.setText(num(m.sellPrice));
        txtQty.setText(String.valueOf(m.quantity));
        originalImagePath = m.imagePath;
        currentImagePath = m.imagePath;
        pendingImage = null;
        refreshPreview();
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    private void refreshPreview() {
        String path = pendingImage != null ? pendingImage.getAbsolutePath() : currentImagePath;
        lblImage.setIcon(ImageUtil.iconFresh(path, PREVIEW, PREVIEW));
    }

    private void chooseImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Ảnh (jpg, png, gif, bmp)", "jpg", "jpeg", "png", "gif", "bmp"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        try {
            if (ImageIO.read(f) == null) { Ui.warn(this, "File này không phải ảnh hợp lệ!"); return; }
        } catch (Exception ex) {
            Ui.warn(this, "Không đọc được ảnh: " + ex.getMessage());
            return;
        }
        pendingImage = f;
        refreshPreview();
    }

    private Mascot readForm() {
        String name = txtName.getText().trim();
        if (name.isEmpty()) { Ui.warn(this, "Vui lòng nhập tên Mascot!"); txtName.requestFocus(); return null; }
        try {
            double rent = Double.parseDouble(txtRent.getText().trim());
            double sell = Double.parseDouble(txtSell.getText().trim());
            int qty = Integer.parseInt(txtQty.getText().trim());
            if (rent < 0 || sell < 0 || qty < 0) { Ui.warn(this, "Giá và số lượng không được âm!"); return null; }
            Mascot m = new Mascot();
            m.name = name;
            m.type = (String) cbType.getSelectedItem();
            m.rentPrice = rent;
            m.sellPrice = sell;
            m.quantity = qty;
            return m;
        } catch (NumberFormatException ex) {
            Ui.warn(this, "Giá thuê và giá bán phải là số, số lượng phải là số nguyên!");
            return null;
        }
    }

    private void addMascot() {
        Mascot m = readForm();
        if (m == null) return;
        String saved = null;
        try {
            if (pendingImage != null) saved = ImageUtil.save(pendingImage);
            m.imagePath = saved;
            MascotDAO.insert(m);
            clearForm();
            loadMascots();
            Ui.info(this, "Thêm thành công!");
        } catch (Exception ex) {
            if (saved != null) ImageUtil.delete(saved);
            Ui.error(this, ex);
        }
    }

    private void updateMascot() {
        if (selectedId < 0) { Ui.warn(this, "Chọn 1 Mascot trong bảng để sửa!"); return; }
        Mascot m = readForm();
        if (m == null) return;
        m.id = selectedId;
        String newPath = currentImagePath;
        String saved = null;
        try {
            if (pendingImage != null) { saved = ImageUtil.save(pendingImage); newPath = saved; }
            m.imagePath = newPath;
            MascotDAO.update(m);
            if (originalImagePath != null && !originalImagePath.equals(newPath)) ImageUtil.delete(originalImagePath);
            clearForm();
            loadMascots();
            Ui.info(this, "Cập nhật thành công!");
        } catch (Exception ex) {
            if (saved != null) ImageUtil.delete(saved);
            Ui.error(this, ex);
        }
    }

    private void deleteMascot() {
        if (selectedId < 0) { Ui.warn(this, "Chọn 1 Mascot trong bảng để xóa!"); return; }
        if (JOptionPane.showConfirmDialog(this,
                "Xóa Mascot này? (Lịch sử đơn hàng vẫn được giữ lại)", "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            MascotDAO.delete(selectedId);
            ImageUtil.delete(originalImagePath);
            clearForm();
            loadMascots();
            Ui.info(this, "Đã xóa!");
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private void clearForm() {
        selectedId = -1;
        originalImagePath = null;
        currentImagePath = null;
        pendingImage = null;
        txtName.setText("");
        txtRent.setText("");
        txtSell.setText("");
        txtQty.setText("");
        cbType.setSelectedIndex(0);
        mascotTable.clearSelection();
        refreshPreview();
    }

    private void loadMascots() {
        try {
            String type = cbFilter.getSelectedIndex() <= 0 ? null : (String) cbFilter.getSelectedItem();
            mascotModel.setData(MascotDAO.search(txtSearch.getText().trim(), type));
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private JPanel buildOrderTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        p.add(new JScrollPane(orderTable), BorderLayout.CENTER);

        JButton btnReturn = new JButton("Xác nhận đã trả (dòng đang chọn)");
        JButton btnReload = new JButton("Làm mới");
        JPanel b = new JPanel();
        b.add(btnReturn);
        b.add(btnReload);
        p.add(b, BorderLayout.SOUTH);

        btnReload.addActionListener(e -> loadOrders());
        btnReturn.addActionListener(e -> {
            int row = orderTable.getSelectedRow();
            if (row < 0) { Ui.warn(this, "Chọn 1 dòng thuê trong bảng để xác nhận trả!"); return; }
            try {
                String err = OrderDAO.markReturned((Integer) orderModel.getValueAt(row, OrderDAO.ITEM_ID_COLUMN));
                if (err != null) { Ui.warn(this, err); return; }
                Ui.info(this, "Đã xác nhận trả, số lượng kho đã được cộng lại.");
                loadOrders();
                loadMascots();
            } catch (SQLException ex) {
                Ui.error(this, ex);
            }
        });
        return p;
    }

    private void loadOrders() {
        try {
            orderModel.setRowCount(0);
            for (Object[] r : OrderDAO.listOrders(null)) orderModel.addRow(r);
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private JPanel buildAccountTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        accountTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        p.add(new JScrollPane(accountTable), BorderLayout.CENTER);

        JLabel hint = new JLabel("Dùng khi khách quên mật khẩu mà chưa đặt câu hỏi bảo mật: cấp mật khẩu tạm rồi báo khách đổi ngay.");
        p.add(hint, BorderLayout.NORTH);

        JButton btnReset = Theme.button("Đặt lại mật khẩu (cấp mật khẩu tạm)", true);
        JButton btnReload = Theme.button("Làm mới", false);
        JPanel b = new JPanel();
        b.add(btnReset);
        b.add(btnReload);
        p.add(b, BorderLayout.SOUTH);

        btnReload.addActionListener(e -> loadAccounts());
        btnReset.addActionListener(e -> resetSelectedPassword());
        return p;
    }

    private void loadAccounts() {
        try {
            accountModel.setRowCount(0);
            for (Object[] r : UserDAO.listCustomerAccounts()) accountModel.addRow(r);
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private void resetSelectedPassword() {
        int row = accountTable.getSelectedRow();
        if (row < 0) { Ui.warn(this, "Chọn 1 tài khoản khách hàng để đặt lại mật khẩu!"); return; }
        int id = (Integer) accountModel.getValueAt(row, 0);
        String username = (String) accountModel.getValueAt(row, 1);
        if (JOptionPane.showConfirmDialog(this, "Đặt lại mật khẩu của \"" + username + "\"?",
                "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String temp = PasswordUtil.randomPassword(10);
        try {
            if (UserDAO.resetPassword(id, temp)) {
                JOptionPane.showMessageDialog(this,
                        "Mật khẩu tạm của \"" + username + "\":\n\n    " + temp
                                + "\n\nHãy báo cho khách và yêu cầu đổi mật khẩu ngay sau khi đăng nhập.",
                        "Đã đặt lại mật khẩu", JOptionPane.INFORMATION_MESSAGE);
            } else {
                Ui.warn(this, "Không tìm thấy tài khoản này nữa. Hãy làm mới danh sách.");
            }
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private JPanel buildStatsTab() {
        JPanel p = new JPanel(new GridLayout(0, 2, 10, 14));
        p.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        String[] names = {"Tổng doanh thu", "Số đơn thuê", "Doanh thu thuê", "Số đơn mua",
                "Doanh thu mua", "Đơn thuê chưa trả", "Số loại Mascot", "Tổng tồn kho"};
        for (int i = 0; i < names.length; i++) {
            JLabel n = new JLabel(names[i] + ":");
            n.setFont(n.getFont().deriveFont(16f));
            statValues[i] = new JLabel("-");
            statValues[i].setFont(statValues[i].getFont().deriveFont(Font.BOLD, 18f));
            p.add(n);
            p.add(statValues[i]);
        }
        return p;
    }

    private void loadStats() {
        try {
            double[] s = OrderDAO.getStats();
            statValues[0].setText(Ui.money(s[1] + s[3]));
            statValues[1].setText(String.valueOf((long) s[0]));
            statValues[2].setText(Ui.money(s[1]));
            statValues[3].setText(String.valueOf((long) s[2]));
            statValues[4].setText(Ui.money(s[3]));
            statValues[5].setText(String.valueOf((long) s[4]));
            statValues[6].setText(String.valueOf((long) s[5]));
            statValues[7].setText(String.valueOf((long) s[6]));
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }
}
