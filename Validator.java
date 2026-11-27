import java.util.regex.Pattern;

public final class Validator {
    private static final Pattern PHONE = Pattern.compile("(\\+84|0)\\d{9,10}");
    private static final Pattern USERNAME = Pattern.compile("\\S{3,50}");

    private Validator() { }

    public static String normalizePhone(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\s.\\-]", "");
    }

    public static String phoneError(String raw) {
        return PHONE.matcher(normalizePhone(raw)).matches() ? null : "Số điện thoại không hợp lệ (ví dụ: 0901234567)!";
    }

    public static String addressError(String raw) {
        String a = raw == null ? "" : raw.trim();
        if (a.length() > 255) return "Địa chỉ quá dài (tối đa 255 ký tự)!";
        if (a.length() < 5) return "Vui lòng nhập địa chỉ đầy đủ (số nhà, đường, phường/xã, quận/huyện, tỉnh/thành)!";
        return null;
    }

    public static String usernameError(String u) {
        return u != null && USERNAME.matcher(u).matches() ? null : "Tài khoản từ 3 đến 50 ký tự, không có khoảng trắng!";
    }

    public static String passwordError(String p) {
        return p != null && p.length() >= 6 ? null : "Mật khẩu tối thiểu 6 ký tự!";
    }

    public static String securityAnswerError(String a) {
        return a != null && a.trim().length() >= 2 ? null : "Vui lòng nhập câu trả lời bảo mật (tối thiểu 2 ký tự)!";
    }
}
