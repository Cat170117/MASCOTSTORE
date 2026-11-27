import java.sql.*;

public final class Schema {
    private static boolean done = false;

    private Schema() { }

    public static synchronized void ensure() throws SQLException {
        if (done) return;
        String db = DatabaseHelper.dbName();
        if (!db.matches("[A-Za-z0-9_]+")) throw new SQLException("Tên database không hợp lệ: " + db);

        try (Connection c = DatabaseHelper.getServerConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + db + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException ignored) {
        }

        try (Connection c = DatabaseHelper.getConnection()) {
            createBaseTables(c);
            addColumnIfMissing(c, "Users", "security_question", "VARCHAR(200) NULL");
            addColumnIfMissing(c, "Users", "security_answer", "VARCHAR(255) NULL");
            addColumnIfMissing(c, "Mascots", "image_path", "VARCHAR(255) NULL");
            if (tableExists(c, "Orders") && columnExists(c, "Orders", "mascot_name")) {
                migrateOldOrders(c);
            } else {
                createOrderTables(c);
            }
        }
        done = true;
    }

    public static synchronized void forceRecheck() { done = false; }

    private static void createBaseTables(Connection c) throws SQLException {
        exec(c, "CREATE TABLE IF NOT EXISTS Users ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "username VARCHAR(50) NOT NULL UNIQUE, "
                + "password VARCHAR(200) NOT NULL, "
                + "full_name VARCHAR(100), "
                + "role ENUM('MANAGER','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER', "
                + "security_question VARCHAR(200) NULL, "
                + "security_answer VARCHAR(255) NULL)");
        exec(c, "CREATE TABLE IF NOT EXISTS Mascots ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(100) NOT NULL, "
                + "type VARCHAR(50) NOT NULL, "
                + "rent_price DOUBLE NOT NULL DEFAULT 0, "
                + "sell_price DOUBLE NOT NULL DEFAULT 0, "
                + "quantity INT NOT NULL DEFAULT 0, "
                + "image_path VARCHAR(255) NULL)");
    }

    private static void createOrderTables(Connection c) throws SQLException {
        exec(c, "CREATE TABLE IF NOT EXISTS Orders ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "user_id INT NOT NULL, "
                + "address VARCHAR(255) NULL, "
                + "phone VARCHAR(20) NULL, "
                + "order_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "total_price DOUBLE NOT NULL DEFAULT 0, "
                + "CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES Users(id) ON DELETE CASCADE)");
        exec(c, "CREATE TABLE IF NOT EXISTS OrderItems ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "order_id INT NOT NULL, "
                + "mascot_id INT NULL, "
                + "mascot_name VARCHAR(100) NOT NULL, "
                + "item_type ENUM('RENT','BUY') NOT NULL, "
                + "quantity INT NOT NULL, "
                + "rent_days INT NOT NULL DEFAULT 0, "
                + "unit_price DOUBLE NOT NULL, "
                + "line_total DOUBLE NOT NULL, "
                + "due_date DATE NULL, "
                + "status ENUM('ACTIVE','RETURNED','COMPLETED') NOT NULL, "
                + "CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES Orders(id) ON DELETE CASCADE, "
                + "CONSTRAINT fk_items_mascot FOREIGN KEY (mascot_id) REFERENCES Mascots(id) ON DELETE SET NULL)");
    }

    private static void migrateOldOrders(Connection c) throws SQLException {
        addColumnIfMissing(c, "Orders", "address", "VARCHAR(255) NULL");
        addColumnIfMissing(c, "Orders", "phone", "VARCHAR(20) NULL");

        exec(c, "RENAME TABLE Orders TO Orders_old");
        try {
            createOrderTables(c);
            exec(c, "INSERT INTO Orders (id, user_id, address, phone, order_date, total_price) "
                    + "SELECT id, user_id, address, phone, order_date, total_price FROM Orders_old");
            exec(c, "INSERT INTO OrderItems (order_id, mascot_id, mascot_name, item_type, quantity, rent_days, "
                    + "unit_price, line_total, due_date, status) "
                    + "SELECT id, mascot_id, mascot_name, order_type, quantity, rent_days, "
                    + "COALESCE(CASE WHEN order_type = 'RENT' THEN total_price / NULLIF(quantity * rent_days, 0) "
                    + "ELSE total_price / NULLIF(quantity, 0) END, 0), "
                    + "total_price, due_date, status FROM Orders_old");
        } catch (SQLException e) {
            try {
                exec(c, "DROP TABLE IF EXISTS OrderItems");
                exec(c, "DROP TABLE IF EXISTS Orders");
                exec(c, "RENAME TABLE Orders_old TO Orders");
            } catch (SQLException ignored) { }
            throw e;
        }
    }

    private static void exec(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static boolean tableExists(Connection c, String table) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() "
                        + "AND LOWER(TABLE_NAME) = LOWER(?)")) {
            p.setString(1, table);
            try (ResultSet rs = p.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private static boolean columnExists(Connection c, String table, String column) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                        + "AND LOWER(TABLE_NAME) = LOWER(?) AND LOWER(COLUMN_NAME) = LOWER(?)")) {
            p.setString(1, table);
            p.setString(2, column);
            try (ResultSet rs = p.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private static void addColumnIfMissing(Connection c, String table, String column, String definition) throws SQLException {
        if (!columnExists(c, table, column)) {
            exec(c, "ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }
}
