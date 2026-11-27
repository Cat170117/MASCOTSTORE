import java.sql.*;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class OrderDAO {
    public static final String[] COLUMNS = {"Mã đơn", "Khách", "Mascot", "Loại", "SL", "Số ngày", "Thành tiền",
            "Ngày đặt", "Hạn trả", "Trạng thái", "Địa chỉ", "SĐT", "Mã dòng"};
    public static final int ITEM_ID_COLUMN = 12;

    public static int placeOrder(int userId, String address, String phone, List<CartItem> items)
            throws SQLException, OutOfStockException {
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("Giỏ hàng trống");
        Schema.ensure();
        try (Connection c = DatabaseHelper.getConnection()) {
            c.setAutoCommit(false);
            try {
                List<CartItem> byMascot = new ArrayList<>(items);
                byMascot.sort(Comparator.comparingInt(it -> it.mascot.id));
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE Mascots SET quantity = quantity - ? WHERE id = ? AND quantity >= ?")) {
                    for (CartItem it : byMascot) {
                        p.setInt(1, it.quantity);
                        p.setInt(2, it.mascot.id);
                        p.setInt(3, it.quantity);
                        if (p.executeUpdate() == 0) {
                            c.rollback();
                            throw new OutOfStockException(it.mascot.id, it.quantity);
                        }
                    }
                }

                int n = items.size();
                String[] names = new String[n];
                double[] units = new double[n];
                double[] totals = new double[n];
                double orderTotal = 0;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT name, rent_price, sell_price FROM Mascots WHERE id = ?")) {
                    for (int i = 0; i < n; i++) {
                        CartItem it = items.get(i);
                        p.setInt(1, it.mascot.id);
                        try (ResultSet rs = p.executeQuery()) {
                            rs.next();
                            names[i] = rs.getString(1);
                            units[i] = it.rent ? rs.getDouble(2) : rs.getDouble(3);
                        }
                        totals[i] = units[i] * it.quantity * (it.rent ? it.days : 1);
                        orderTotal += totals[i];
                    }
                }

                int orderId;
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO Orders (user_id, address, phone, total_price) VALUES (?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    p.setInt(1, userId);
                    p.setString(2, address);
                    p.setString(3, phone);
                    p.setDouble(4, orderTotal);
                    p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        keys.next();
                        orderId = keys.getInt(1);
                    }
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO OrderItems (order_id, mascot_id, mascot_name, item_type, quantity, rent_days, "
                                + "unit_price, line_total, due_date, status) VALUES (?,?,?,?,?,?,?,?,?,?)")) {
                    for (int i = 0; i < n; i++) {
                        CartItem it = items.get(i);
                        p.setInt(1, orderId);
                        p.setInt(2, it.mascot.id);
                        p.setString(3, names[i]);
                        p.setString(4, it.rent ? "RENT" : "BUY");
                        p.setInt(5, it.quantity);
                        p.setInt(6, it.days);
                        p.setDouble(7, units[i]);
                        p.setDouble(8, totals[i]);
                        if (it.rent) p.setDate(9, Date.valueOf(LocalDate.now().plusDays(it.days)));
                        else p.setNull(9, Types.DATE);
                        p.setString(10, it.rent ? "ACTIVE" : "COMPLETED");
                        p.executeUpdate();
                    }
                }
                c.commit();
                return orderId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public static String markReturned(int itemId) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection()) {
            c.setAutoCommit(false);
            try {
                int mascotId;
                boolean noMascot;
                int qty;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT item_type, status, mascot_id, quantity FROM OrderItems WHERE id = ? FOR UPDATE")) {
                    p.setInt(1, itemId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return "Không tìm thấy dòng đơn hàng!"; }
                        if (!"RENT".equals(rs.getString("item_type"))) { c.rollback(); return "Chỉ dòng thuê mới cần xác nhận trả!"; }
                        if (!"ACTIVE".equals(rs.getString("status"))) { c.rollback(); return "Dòng này đã được trả rồi!"; }
                        mascotId = rs.getInt("mascot_id");
                        noMascot = rs.wasNull();
                        qty = rs.getInt("quantity");
                    }
                }
                try (PreparedStatement p = c.prepareStatement("UPDATE OrderItems SET status='RETURNED' WHERE id = ?")) {
                    p.setInt(1, itemId);
                    p.executeUpdate();
                }
                if (!noMascot) {
                    try (PreparedStatement p = c.prepareStatement("UPDATE Mascots SET quantity = quantity + ? WHERE id = ?")) {
                        p.setInt(1, qty);
                        p.setInt(2, mascotId);
                        p.executeUpdate();
                    }
                }
                c.commit();
                return null;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public static List<Object[]> listOrders(Integer userId) throws SQLException {
        Schema.ensure();
        String sql = "SELECT o.id, COALESCE(NULLIF(u.full_name,''), u.username) AS customer, i.mascot_name, i.item_type, "
                + "i.quantity, i.rent_days, i.line_total, o.order_date, i.due_date, i.status, o.address, o.phone, i.id AS item_id "
                + "FROM Orders o JOIN Users u ON u.id = o.user_id JOIN OrderItems i ON i.order_id = o.id"
                + (userId != null ? " WHERE o.user_id = ?" : "") + " ORDER BY o.id DESC, i.id";
        SimpleDateFormat dt = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        SimpleDateFormat d = new SimpleDateFormat("dd/MM/yyyy");
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            if (userId != null) p.setInt(1, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    boolean rent = "RENT".equals(rs.getString("item_type"));
                    Timestamp ts = rs.getTimestamp("order_date");
                    Date due = rs.getDate("due_date");
                    rows.add(new Object[]{
                            rs.getInt("id"), rs.getString("customer"), rs.getString("mascot_name"),
                            rent ? "Thuê" : "Mua", rs.getInt("quantity"),
                            rent ? (Object) rs.getInt("rent_days") : "-",
                            Ui.money(rs.getDouble("line_total")),
                            ts == null ? "" : dt.format(ts), due == null ? "" : d.format(due),
                            statusText(rs.getString("status")),
                            rs.getString("address") == null ? "" : rs.getString("address"),
                            rs.getString("phone") == null ? "" : rs.getString("phone"),
                            rs.getInt("item_id")});
                }
            }
        }
        return rows;
    }

    public static double[] getStats() throws SQLException {
        Schema.ensure();
        double[] s = new double[7];
        try (Connection c = DatabaseHelper.getConnection(); Statement st = c.createStatement()) {
            try (ResultSet rs = st.executeQuery(
                    "SELECT item_type, COUNT(DISTINCT order_id), COALESCE(SUM(line_total),0) FROM OrderItems GROUP BY item_type")) {
                while (rs.next()) {
                    int i = "RENT".equals(rs.getString(1)) ? 0 : 2;
                    s[i] = rs.getInt(2);
                    s[i + 1] = rs.getDouble(3);
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM OrderItems WHERE status='ACTIVE'")) {
                rs.next();
                s[4] = rs.getInt(1);
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*), COALESCE(SUM(quantity),0) FROM Mascots")) {
                rs.next();
                s[5] = rs.getInt(1);
                s[6] = rs.getInt(2);
            }
        }
        return s;
    }

    private static String statusText(String s) {
        if ("ACTIVE".equals(s)) return "Đang thuê";
        if ("RETURNED".equals(s)) return "Đã trả";
        return "Hoàn tất";
    }
}
