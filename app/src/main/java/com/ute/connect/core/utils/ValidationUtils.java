package com.ute.connect.core.utils;

import android.util.Patterns;

public final class ValidationUtils {
    private ValidationUtils() {}

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    public static boolean isHcmuteEmail(String email) {
        if (!isValidEmail(email)) return false;
        String lower = email.trim().toLowerCase();
        return lower.endsWith("@student.hcmute.edu.vn") || lower.endsWith("@hcmute.edu.vn");
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "";
        String[] parts = email.split("@", 2);
        String local = parts[0];
        if (local.length() <= 2) {
            return local + "***@" + parts[1];
        }
        return local.substring(0, 2) + "***@" + parts[1];
    }
}
