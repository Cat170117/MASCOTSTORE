import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public final class AccountDialog {
    public static final String[] QUESTIONS = {
            "Tên con vật nuôi đầu tiên của bạn?",
            "Tên trường tiểu học của bạn?",
            "Món ăn yêu thích nhất của bạn?",
            "Biệt danh thời nhỏ của bạn?",
            "Thành phố bạn sinh ra?"
    };
    private static final int MAX_ATTEMPTS = 3;

    private AccountDialog() { }

    public static void showChangePassword(Component parent, User user) {
        JPasswordField fOld = new JPasswordField();
        JPasswordField fNew = new JPasswordField();
        JPasswordField fNew2 = new JPasswordField();
        JComboBox<String> cbQuestion = new JComboBox<>();
        cbQuestion.addItem("(Không thay đổi)");
        for (String q : QUESTIONS) cbQuestion.addItem(q);
        JTextField fAnswer = new JTextField();

        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Mật khẩu hiện tại:")); p.add(fOld);
        p.add(new JLabel("Mật khẩu mới:")); p.add(fNew);
        p.add(new JLabel("Nhập lại mật khẩu mới:")); p.add(fNew2);
        p.add(new JLabel("Câu hỏi bảo mật:")); p.add(cbQuestion);
        p.add(new JLabel("Câu trả lời:")); p.add(fAnswer);

        while (true) {
            if (JOptionPane.showConfirmDialog(parent, p, "Đổi mật khẩu", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

            String oldPw = new String(fOld.getPassword());
            String newPw = new String(fNew.getPassword());
            boolean changeQuestion = cbQuestion.getSelectedIndex() > 0;

            String err = null;
            if (oldPw.isEmpty()) err = "Vui lòng nhập mật khẩu hiện tại!";
            else if ((err = Validator.passwordError(newPw)) != null) {  }
            else if (!newPw.equals(new String(fNew2.getPassword()))) err = "Mật khẩu nhập lại không khớp!";
            else if (newPw.equals(oldPw)) err = "Mật khẩu mới phải khác mật khẩu hiện tại!";
            else if (changeQuestion) err = Validator.securityAnswerError(fAnswer.getText());
            if (err != null) { Ui.warn(parent, err); continue; }

            try {
                if (!UserDAO.changePassword(user.id, oldPw, newPw)) {
                    Ui.warn(parent, "Mật khẩu hiện tại không đúng!");
                    continue;
                }
                if (changeQuestion) {
                    UserDAO.setSecurityQuestion(user.id, (String) cbQuestion.getSelectedItem(), fAnswer.getText());
                }
                Ui.info(parent, "Đổi mật khẩu thành công!");
            } catch (SQLException ex) {
                Ui.error(parent, ex);
            }
            return;
        }
    }

    public static void showForgotPassword(Component parent) {
        String username = JOptionPane.showInputDialog(parent, "Nhập tên tài khoản của bạn:", "Quên mật khẩu",
                JOptionPane.QUESTION_MESSAGE);
        if (username == null || username.trim().isEmpty()) return;
        username = username.trim();

        String question;
        try {
            question = UserDAO.getSecurityQuestion(username);
        } catch (SQLException ex) {
            Ui.error(parent, ex);
            return;
        }
        if (question == null) {
            Ui.warn(parent, "Tài khoản không tồn tại hoặc chưa thiết lập câu hỏi bảo mật.\n"
                    + "Hãy liên hệ quản lý cửa hàng để được đặt lại mật khẩu.");
            return;
        }

        JTextField fAnswer = new JTextField();
        JPasswordField fNew = new JPasswordField();
        JPasswordField fNew2 = new JPasswordField();
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Câu hỏi:")); p.add(new JLabel(question));
        p.add(new JLabel("Câu trả lời:")); p.add(fAnswer);
        p.add(new JLabel("Mật khẩu mới:")); p.add(fNew);
        p.add(new JLabel("Nhập lại mật khẩu mới:")); p.add(fNew2);

        int attempts = 0;
        while (true) {
            if (JOptionPane.showConfirmDialog(parent, p, "Quên mật khẩu: " + username, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

            String newPw = new String(fNew.getPassword());
            String err = Validator.securityAnswerError(fAnswer.getText());
            if (err == null) err = Validator.passwordError(newPw);
            if (err == null && !newPw.equals(new String(fNew2.getPassword()))) err = "Mật khẩu nhập lại không khớp!";
            if (err != null) { Ui.warn(parent, err); continue; }

            try {
                if (UserDAO.resetPasswordWithAnswer(username, fAnswer.getText(), newPw)) {
                    Ui.info(parent, "Đặt lại mật khẩu thành công! Hãy đăng nhập bằng mật khẩu mới.");
                    return;
                }
            } catch (SQLException ex) {
                Ui.error(parent, ex);
                return;
            }
            attempts++;
            if (attempts >= MAX_ATTEMPTS) {
                Ui.warn(parent, "Bạn đã trả lời sai " + MAX_ATTEMPTS + " lần. Hãy thử lại sau hoặc liên hệ quản lý.");
                return;
            }
            Ui.warn(parent, "Câu trả lời không đúng! Còn " + (MAX_ATTEMPTS - attempts) + " lần thử.");
        }
    }
}
