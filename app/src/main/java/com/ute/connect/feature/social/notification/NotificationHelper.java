package com.ute.connect.feature.social.notification;

import java.util.Locale;
import java.util.Map;

/**
 * Pure helper evaluating recipient notification preferences.
 */
public final class NotificationHelper {
    public static final String PREF_COMMENTS = "notifyComments";
    public static final String PREF_UPVOTES = "notifyUpvotes";
    public static final String PREF_COMMUNITIES = "notifyCommunities";

    private NotificationHelper() {}

    public static boolean isNotificationEnabled(String notificationType, Map<String, Object> notificationPrefs) {
        if (notificationPrefs == null || notificationPrefs.isEmpty()) {
            return true;
        }
        String normalized = notificationType != null
                ? notificationType.trim().toUpperCase(Locale.ROOT)
                : "";
        String key;
        switch (normalized) {
            case "COMMENT":
            case "REPLY":
                key = PREF_COMMENTS;
                break;
            case "UPVOTE":
                key = PREF_UPVOTES;
                break;
            case "COMMUNITY":
                key = PREF_COMMUNITIES;
                break;
            default:
                return true;
        }
        Object val = notificationPrefs.get(key);
        return !(val instanceof Boolean) || (Boolean) val;
    }
}
