import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

public class MainApp extends JFrame {
    private final JTextField txtUser = new JTextField(15);
    private final JPasswordField txtPass = new JPasswordField(15);

    public MainApp() {
        setTitle("Đăng nhập Hệ thống Mascot");
        setSize(400, 370);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0; g.gridy = 0; p.add(new JLabel("Tài khoản:"), g);
        g.gridx = 1; p.add(txtUser, g);
        g.gridx = 0; g.gridy = 1; p.add(new JLabel("Mật khẩu:"), g);
        g.gridx = 1; p.add(txtPass, g);

        JButton btnLogin = new JButton("Đăng nhập");
        JButton btnRegister = new JButton("Đăng ký");
        Theme.styleButton(btnLogin, true);
        Theme.styleButton(btnRegister, false);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.add(btnLogin);
        buttons.add(btnRegister);
        g.gridx = 0; g.gridy = 2; g.gridwidth = 2; p.add(buttons, g);

        JButton btnForgot = new JButton("Quên mật khẩu?");
        btnForgot.setBorderPainted(false);
        btnForgot.setContentAreaFilled(false);
        btnForgot.setFocusPainted(false);
        btnForgot.setForeground(Theme.ORANGE);
        btnForgot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        g.gridy = 3; p.add(btnForgot, g);

        JLabel title = new JLabel(Theme.STORE_NAME, SwingConstants.CENTER);
        title.setOpaque(true);
        title.setBackground(Theme.ORANGE);
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
        add(title, BorderLayout.NORTH);
        add(p, BorderLayout.CENTER);
        getRootPane().setDefaultButton(btnLogin);

        btnLogin.addActionListener(e -> login());
        btnRegister.addActionListener(e -> register());
        btnForgot.addActionListener(e -> AccountDialog.showForgotPassword(this));
    }

    private void login() {
        String u = txtUser.getText().trim();
        String pw = new String(txtPass.getPassword());
        if (u.isEmpty() || pw.isEmpty()) {
            Ui.warn(this, "Vui lòng nhập tài khoản và mật khẩu!");
            return;
        }
        try {
            User user = UserDAO.login(u, pw);
            if (user == null) {
                Ui.warn(this, "Sai tài khoản hoặc mật khẩu!");
                return;
            }
            dispose();
            JFrame next = user.isManager() ? new ManagerFrame(user) : new CustomerFrame(user);
            next.setVisible(true);
        } catch (SQLException ex) {
            Ui.error(this, ex);
        }
    }

    private void register() {
        JTextField fUser = new JTextField();
        JTextField fName = new JTextField();
        JPasswordField fPass = new JPasswordField();
        JPasswordField fPass2 = new JPasswordField();
        JComboBox<String> cbQuestion = new JComboBox<>(AccountDialog.QUESTIONS);
        JTextField fAnswer = new JTextField();
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel("Tài khoản:")); p.add(fUser);
        p.add(new JLabel("Họ tên:")); p.add(fName);
        p.add(new JLabel("Mật khẩu:")); p.add(fPass);
        p.add(new JLabel("Nhập lại mật khẩu:")); p.add(fPass2);
        p.add(new JLabel("Câu hỏi bảo mật:")); p.add(cbQuestion);
        p.add(new JLabel("Câu trả lời:")); p.add(fAnswer);

        while (true) {
            if (JOptionPane.showConfirmDialog(this, p, "Đăng ký tài khoản khách hàng",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

            String u = fUser.getText().trim();
            String name = fName.getText().trim();
            String pw = new String(fPass.getPassword());
            String err = Validator.usernameError(u);
            if (err == null && name.isEmpty()) err = "Vui lòng nhập họ tên!";
            if (err == null) err = Validator.passwordError(pw);
            if (err == null && !pw.equals(new String(fPass2.getPassword()))) err = "Mật khẩu nhập lại không khớp!";
            if (err == null) err = Validator.securityAnswerError(fAnswer.getText());
            if (err != null) { Ui.warn(this, err); continue; }

            try {
                if (UserDAO.register(u, pw, name, (String) cbQuestion.getSelectedItem(), fAnswer.getText())) {
                    Ui.info(this, "Đăng ký thành công! Hãy đăng nhập.\n"
                            + "Hãy nhớ câu trả lời bảo mật để lấy lại mật khẩu khi quên.");
                    txtUser.setText(u);
                    txtPass.setText("");
                    txtPass.requestFocus();
                    return;
                }
                Ui.warn(this, "Tên tài khoản đã tồn tại!");
            } catch (SQLException ex) {
                Ui.error(this, ex);
                return;
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            try {
                Schema.ensure();
                if (UserDAO.ensureDefaultManager()) {
                    Ui.info(null, "Đã tạo tài khoản quản lý mặc định:\nTài khoản: admin\nMật khẩu: admin123");
                }
            } catch (SQLException ex) {
                Ui.error(null, ex);
            }
            new MainApp().setVisible(true);
        });
    }
}
