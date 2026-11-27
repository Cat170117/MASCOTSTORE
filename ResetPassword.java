public class ResetPassword {
    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Cach dung: java -cp \".;mysql-connector-j-x.x.x.jar\" ResetPassword <tai_khoan> <mat_khau_moi>");
            System.exit(1);
        }
        String err = Validator.passwordError(args[1]);
        if (err != null) {
            System.out.println("Mat khau moi phai co toi thieu 6 ky tu.");
            System.exit(1);
        }
        try {
            if (UserDAO.resetPasswordByUsername(args[0], args[1])) {
                System.out.println("Da dat lai mat khau cho tai khoan: " + args[0]);
            } else {
                System.out.println("Khong tim thay tai khoan: " + args[0]);
                System.exit(2);
            }
        } catch (Exception e) {
            System.out.println("Loi: " + e.getMessage());
            System.exit(3);
        }
    }
}
