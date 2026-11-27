import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MascotDAO {

    public static List<Mascot> search(String keyword, String type) throws SQLException {
        return search(keyword, type, "id");
    }

    public static List<Mascot> search(String keyword, String type, String order) throws SQLException {
        String orderBy = "best".equals(order) ? "COALESCE(s.sold, 0) DESC, m.id DESC"
                : "new".equals(order) ? "m.id DESC" : "m.id";
        String sql = "SELECT m.* FROM Mascots m LEFT JOIN "
                + "(SELECT mascot_id, SUM(quantity) AS sold FROM OrderItems WHERE item_type = 'BUY' GROUP BY mascot_id) s ON s.mascot_id = m.id "
                + "WHERE m.name LIKE ?" + (type != null ? " AND m.type = ?" : "") + " ORDER BY " + orderBy;
        List<Mascot> list = new ArrayList<>();
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, "%" + keyword + "%");
            if (type != null) p.setString(2, type);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public static void insert(Mascot m) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "INSERT INTO Mascots (name, type, rent_price, sell_price, quantity, image_path) VALUES (?,?,?,?,?,?)")) {
            bind(p, m);
            p.executeUpdate();
        }
    }

    public static void update(Mascot m) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE Mascots SET name=?, type=?, rent_price=?, sell_price=?, quantity=?, image_path=? WHERE id=?")) {
            bind(p, m);
            p.setInt(7, m.id);
            p.executeUpdate();
        }
    }

    public static void delete(int id) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement("DELETE FROM Mascots WHERE id=?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    private static void bind(PreparedStatement p, Mascot m) throws SQLException {
        p.setString(1, m.name);
        p.setString(2, m.type);
        p.setDouble(3, m.rentPrice);
        p.setDouble(4, m.sellPrice);
        p.setInt(5, m.quantity);
        p.setString(6, m.imagePath);
    }

    private static Mascot map(ResultSet rs) throws SQLException {
        Mascot m = new Mascot();
        m.id = rs.getInt("id");
        m.name = rs.getString("name");
        m.type = rs.getString("type");
        m.rentPrice = rs.getDouble("rent_price");
        m.sellPrice = rs.getDouble("sell_price");
        m.quantity = rs.getInt("quantity");
        m.imagePath = rs.getString("image_path");
        return m;
    }
}
