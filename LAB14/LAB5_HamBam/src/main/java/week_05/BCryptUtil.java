package week_05;

import org.mindrot.jbcrypt.BCrypt;

public final class BCryptUtil {

    private BCryptUtil() {
    }

    public static String hash(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 8 ký tự.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    public static boolean verify(String password, String hashed) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Hãy nhập Password cần kiểm tra.");
        }
        if (hashed == null || hashed.isBlank()) {
            throw new IllegalArgumentException("Chưa có chuỗi BCrypt hash để so khớp.");
        }
        try {
            return BCrypt.checkpw(password, hashed.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Chuỗi BCrypt hash không đúng định dạng.");
        }
    }
}