package com.ute.connect.core.utils;

import androidx.annotation.ColorRes;

import com.ute.connect.R;

public final class PasswordStrengthUtils {
    private PasswordStrengthUtils() {}

    public enum Strength {
        WEAK("Yếu", R.color.ute_danger),
        MEDIUM("Trung bình", R.color.ute_warning),
        STRONG("Mạnh", R.color.ute_success);

        private final String label;
        @ColorRes private final int colorRes;

        Strength(String label, @ColorRes int colorRes) {
            this.label = label;
            this.colorRes = colorRes;
        }

        public String getLabel() { return label; }
        @ColorRes public int getColorRes() { return colorRes; }
    }

    public static Strength evaluate(String password) {
        if (password == null || password.length() < 6) {
            return Strength.WEAK;
        }
        int score = 0;
        if (password.length() >= 8) score++;
        if (password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*[0-9].*")) score++;
        if (password.matches(".*[^a-zA-Z0-9].*")) score++;

        if (score >= 3) return Strength.STRONG;
        if (score >= 1) return Strength.MEDIUM;
        return Strength.WEAK;
    }
}
