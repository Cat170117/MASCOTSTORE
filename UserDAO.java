import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public static User login(String username, String password) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT id, password, full_name, role FROM Users WHERE username=?")) {
            p.setString(1, username);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password"))) {
                    return new User(rs.getInt("id"), username, rs.getString("full_name"), rs.getString("role"));
                }
            }
        }
        return null;
    }

    public static boolean register(String username, String password, String fullName) throws SQLException {
        return register(username, password, fullName, null, null);
    }

    public static boolean register(String username, String password, String fullName,
                                   String question, String answer) throws SQLException {
        Schema.ensure();
        boolean hasQuestion = question != null && !question.trim().isEmpty() && answer != null && !answer.trim().isEmpty();
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "INSERT INTO Users (username, password, full_name, role, security_question, security_answer) "
                             + "VALUES (?,?,?,'CUSTOMER',?,?)")) {
            p.setString(1, username);
            p.setString(2, PasswordUtil.hash(password));
            p.setString(3, fullName);
            p.setString(4, hasQuestion ? question : null);
            p.setString(5, hasQuestion ? PasswordUtil.hash(PasswordUtil.normalizeAnswer(answer)) : null);
            p.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException dup) {
            return false;
        }
    }

    public static boolean ensureDefaultManager() throws SQLException {
        Schema.ensure();
        try (Connection c = DatabaseHelper.getConnection()) {
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Users WHERE role='MANAGER'")) {
                rs.next();
                if (rs.getInt(1) > 0) return false;
            }
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO Users (username, password, full_name, role) VALUES ('admin', ?, 'Quản lý', 'MANAGER')")) {
                p.setString(1, PasswordUtil.hash("admin123"));
                p.executeUpdate();
            }
            return true;
        }
    }

    public static boolean changePassword(int userId, String oldPassword, String newPassword) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection()) {
            String stored;
            try (PreparedStatement p = c.prepareStatement("SELECT password FROM Users WHERE id=?")) {
                p.setInt(1, userId);
                try (ResultSet rs = p.executeQuery()) {
                    if (!rs.next()) return false;
                    stored = rs.getString(1);
                }
            }
            if (!PasswordUtil.verify(oldPassword, stored)) return false;
            return updatePassword(c, userId, newPassword);
        }
    }

    public static void setSecurityQuestion(int userId, String question, String answer) throws SQLException {
        Schema.ensure();
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "UPDATE Users SET security_question=?, security_answer=? WHERE id=?")) {
            p.setString(1, question);
            p.setString(2, PasswordUtil.hash(PasswordUtil.normalizeAnswer(answer)));
            p.setInt(3, userId);
            p.executeUpdate();
        }
    }

    public static String getSecurityQuestion(String username) throws SQLException {
        Schema.ensure();
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT security_question, security_answer FROM Users WHERE username=?")) {
            p.setString(1, username);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) return null;
                String q = rs.getString(1);
                String a = rs.getString(2);
                return (q == null || q.isEmpty() || a == null || a.isEmpty()) ? null : q;
            }
        }
    }

    public static boolean resetPasswordWithAnswer(String username, String answer, String newPassword) throws SQLException {
        Schema.ensure();
        try (Connection c = DatabaseHelper.getConnection()) {
            int id;
            String storedAnswer;
            try (PreparedStatement p = c.prepareStatement("SELECT id, security_answer FROM Users WHERE username=?")) {
                p.setString(1, username);
                try (ResultSet rs = p.executeQuery()) {
                    if (!rs.next()) return false;
                    id = rs.getInt(1);
                    storedAnswer = rs.getString(2);
                }
            }
            if (storedAnswer == null || storedAnswer.isEmpty()) return false;
            if (!PasswordUtil.verify(PasswordUtil.normalizeAnswer(answer), storedAnswer)) return false;
            return updatePassword(c, id, newPassword);
        }
    }

    public static boolean resetPassword(int userId, String newPassword) throws SQLException {
        try (Connection c = DatabaseHelper.getConnection()) {
            return updatePassword(c, userId, newPassword);
        }
    }

    public static boolean resetPasswordByUsername(String username, String newPassword) throws SQLException {
        Schema.ensure();
        try (Connection c = DatabaseHelper.getConnection();
             PreparedStatement p = c.prepareStatement("UPDATE Users SET password=? WHERE username=?")) {
            p.setString(1, PasswordUtil.hash(newPassword));
            p.setString(2, username);
            return p.executeUpdate() > 0;
        }
    }

    public static List<Object[]> listCustomerAccounts() throws SQLException {
        Schema.ensure();
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = DatabaseHelper.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, username, COALESCE(NULLIF(full_name,''), username), "
                             + "CASE WHEN security_answer IS NULL OR security_answer = '' THEN 'Chưa' ELSE 'Có' END "
                             + "FROM Users WHERE role='CUSTOMER' ORDER BY id")) {
            while (rs.next()) {
                rows.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)});
            }
        }
        return rows;
    }

    private static boolean updatePassword(Connection c, int userId, String newPassword) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("UPDATE Users SET password=? WHERE id=?")) {
            p.setString(1, PasswordUtil.hash(newPassword));
            p.setInt(2, userId);
            return p.executeUpdate() > 0;
        }
    }
}
