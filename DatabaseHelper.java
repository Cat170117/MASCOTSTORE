import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseHelper {
    private static final String HOST = "localhost:3306";
    private static final String PARAMS = "useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "123456";

    private static boolean driverLoaded = false;

    public static String dbName() {
        return System.getProperty("mascot.db", "mascot_db");
    }

    private static void loadDriver() throws SQLException {
        if (driverLoaded) return;
        String[] names = {"com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver"};
        for (String n : names) {
            try {
                Class.forName(n);
                driverLoaded = true;
                return;
            } catch (ClassNotFoundException ignored) { }
        }
        throw new SQLException("Không nạp được driver MySQL (thiếu file mysql-connector-j-*.jar trong classpath).\n"
                + "Classpath đang dùng:\n" + System.getProperty("java.class.path").replace(";", ";\n"));
    }

    public static Connection getConnection() throws SQLException {
        loadDriver();
        return DriverManager.getConnection("jdbc:mysql://" + HOST + "/" + dbName() + "?" + PARAMS, USER, PASSWORD);
    }

    public static Connection getServerConnection() throws SQLException {
        loadDriver();
        return DriverManager.getConnection("jdbc:mysql://" + HOST + "/?" + PARAMS, USER, PASSWORD);
    }
}
