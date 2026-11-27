import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CartDialog extends JDialog {
    private final User user;
    private final List<CartItem> cart;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Mascot", "Loại", "SL", "Số ngày", "Đơn giá", "Thành tiền"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel lblTotal = new JLabel();
    private final JTextField txtPhone;
    private final JTextField txtAddress;

    public CartDialog(Frame owner, User user, List<CartItem> cart, String lastPhone, String lastAddress) {
        super(owner, "Giỏ hàng", true);
        this.user = user;
        this.cart = cart;
        this.txtPhone = new JTextField(lastPhone, 20);
        this.txtAddress = new JTextField(lastAddress, 20);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));
        root.setBackground(Color.WHITE);

        JLabel title = new JLabel("Giỏ hàng của bạn");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(Theme.ORANGE);
        root.add(title, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sp = new JScrollPane(table);
        sp.setPreferredSize(new Dimension(700, 230));
        sp.getViewport().setBackground(Color.WHITE);
        root.add(sp, BorderLayout.CENTER);

        JButton btnRemove = Theme.button("Xóa dòng đã chọn", false);
        JButton btnClear = Theme.button("Xóa tất cả", false);
        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, 16f));
        lblTotal.setForeground(Theme.RED);
        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(btnRemove);
        left.add(btnClear);
        tools.add(left, BorderLayout.WEST);
        tools.add(lblTotal, BorderLayout.EAST);

        JPanel contact = new JPanel(new GridLayout(0, 2, 8, 6));
        contact.setOpaque(false);
        contact.add(new JLabel("Số điện thoại liên hệ:"));
        contact.add(new JLabel("Địa chỉ giao & nhận lại mascot:"));
        contact.add(txtPhone);
        contact.add(txtAddress);

        JButton btnOrder = Theme.button("Đặt hàng", true);
        JButton btnClose = Theme.button("Đóng", false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(btnOrder);
        buttons.add(btnClose);

        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(tools, BorderLayout.NORTH);
        south.add(contact, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        btnRemove.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { Ui.warn(this, "Chọn 1 dòng trong giỏ để xóa!"); return; }
            cart.remove(row);
            refresh();
        });
        btnClear.addActionListener(e -> { cart.clear(); refresh(); });
        btnOrder.addActionListener(e -> placeOrder());
        btnClose.addActionListener(e -> dispose());

        setContentPane(root);
        refresh();
        pack();
        setLocationRelativeTo(owner);
    }

    public String getPhone() { return txtPhone.getText(); }

    public String getAddress() { return txtAddress.getText(); }

    private void refresh() {
        model.setRowCount(0);
        for (CartItem it : cart) {
            model.addRow(new Object[]{it.mascot.name, it.typeText(), it.quantity, it.rent ? (Object) it.days : "-",
                    Ui.money(it.unitPrice()), Ui.money(it.lineTotal())});
        }
        lblTotal.setText("Tổng cộng: " + Ui.money(CartItem.total(cart)));
    }

    private void placeOrder() {
        if (cart.isEmpty()) { Ui.warn(this, "Giỏ hàng đang trống!"); return; }
        String err = Validator.phoneError(txtPhone.getText());
        if (err == null) err = Validator.addressError(txtAddress.getText());
        if (err != null) { Ui.warn(this, err); return; }

        String phone = Validator.normalizePhone(txtPhone.getText());
        String address = txtAddress.getText().trim();
        double total = CartItem.total(cart);
        String returnInfo = returnDates();
        try {
            int orderId = OrderDAO.placeOrder(user.id, address, phone, cart);
            cart.clear();
            refresh();
            Ui.info(this, "Đặt hàng thành công! Mã đơn: #" + orderId
                    + "\nTổng tiền: " + Ui.money(total)
                    + "\nSĐT: " + phone
                    + "\nĐịa chỉ: " + address
                    + returnInfo);
            dispose();
        } catch (OutOfStockException ex) {
            Ui.warn(this, "\"" + nameOf(ex.getMascotId()) + "\" không còn đủ số lượng (cần " + ex.getRequestedQuantity()
                    + ").\nHãy giảm số lượng hoặc xóa dòng này khỏi giỏ rồi đặt lại. Không có đơn nào được tạo.");
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private String nameOf(int mascotId) {
        for (CartItem it : cart) if (it.mascot.id == mascotId) return it.mascot.name;
        return "Mascot #" + mascotId;
    }

    private String returnDates() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        StringBuilder sb = new StringBuilder();
        for (CartItem it : cart) {
            if (it.rent) sb.append("\n- ").append(it.mascot.name).append(": trả trước ")
                    .append(LocalDate.now().plusDays(it.days).format(f));
        }
        return sb.length() == 0 ? "" : "\nHạn trả các mascot thuê:" + sb;
    }
}
