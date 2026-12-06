package com.ute.connect.core.utils;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class TimeUtils {
    private TimeUtils() {}

    public static String formatRelativeTime(@Nullable Timestamp timestamp) {
        if (timestamp == null) {
            return "Vừa xong";
        }
        long diffMs = System.currentTimeMillis() - timestamp.toDate().getTime();
        if (diffMs < 0) {
            return "Vừa xong";
        }
        long minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs);
        if (minutes < 1) {
            return "Vừa xong";
        }
        if (minutes < 60) {
            return minutes + " phút trước";
        }
        long hours = TimeUnit.MILLISECONDS.toHours(diffMs);
        if (hours < 24) {
            return hours + " giờ trước";
        }
        long days = TimeUnit.MILLISECONDS.toDays(diffMs);
        if (days < 7) {
            return days + " ngày trước";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp.toDate().getTime()));
    }
}
