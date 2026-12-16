package com.ute.connect.feature.account.auth;

import java.util.regex.Pattern;

/**
 * Pure Java authentication input validator (unit-testable without Android framework dependencies).
 */
public final class AuthValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final String DOMAIN_STUDENT = "@student.hcmute.edu.vn";
    private static final String DOMAIN_STAFF = "@hcmute.edu.vn";

    private AuthValidator() {}

    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isHcmuteEmail(String email) {
        if (!isValidEmail(email)) {
            return false;
        }
        String lower = email.trim().toLowerCase();
        return lower.endsWith(DOMAIN_STUDENT) || lower.endsWith(DOMAIN_STAFF);
    }

    public static boolean isValidDisplayName(String displayName) {
        return displayName != null && displayName.trim().length() >= 2;
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    public static boolean doPasswordsMatch(String password, String confirmPassword) {
        return password != null && confirmPassword != null && password.equals(confirmPassword);
    }

    public static String validateLoginEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "Vui lòng nhập email.";
        }
        if (!isValidEmail(email)) {
            return "Email không đúng định dạng.";
        }
        return null;
    }

    public static String validateLoginPassword(String password) {
        if (password == null || password.isEmpty()) {
            return "Vui lòng nhập mật khẩu.";
        }
        if (!isValidPassword(password)) {
            return "Mật khẩu phải có ít nhất 6 ký tự.";
        }
        return null;
    }

    public static String validateDisplayName(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) {
            return "Vui lòng nhập họ và tên.";
        }
        if (!isValidDisplayName(displayName)) {
            return "Họ và tên phải có ít nhất 2 ký tự.";
        }
        return null;
    }

    public static String validateRegisterEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "Vui lòng nhập email sinh viên.";
        }
        if (!isValidEmail(email)) {
            return "Email không đúng định dạng.";
        }
        if (!isHcmuteEmail(email)) {
            return "Vui lòng dùng email @student.hcmute.edu.vn hoặc @hcmute.edu.vn.";
        }
        return null;
    }

    public static String validateConfirmPassword(String password, String confirmPassword) {
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return "Vui lòng xác nhận mật khẩu.";
        }
        if (!doPasswordsMatch(password, confirmPassword)) {
            return "Mật khẩu xác nhận không khớp.";
        }
        return null;
    }
}
