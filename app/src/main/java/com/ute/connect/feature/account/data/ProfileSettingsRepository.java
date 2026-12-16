package com.ute.connect.feature.account.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.User;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;

import java.util.HashMap;
import java.util.Map;

/**
 * [TV1] Independent repository for Task T03 (Screen 16 Edit Profile & Screen 18 Settings).
 */
public class ProfileSettingsRepository {
    private static final String PREFS_NAME = "ute_connect_notif_prefs";
    private static final String KEY_COMMENTS = "notifyComments";
    private static final String KEY_UPVOTES = "notifyUpvotes";
    private static final String KEY_COMMUNITIES = "notifyCommunities";

    public static class NotificationPrefs {
        public final boolean notifyComments;
        public final boolean notifyUpvotes;
        public final boolean notifyCommunities;

        public NotificationPrefs(boolean notifyComments, boolean notifyUpvotes, boolean notifyCommunities) {
            this.notifyComments = notifyComments;
            this.notifyUpvotes = notifyUpvotes;
            this.notifyCommunities = notifyCommunities;
        }
    }

    public interface OnUserLoadedListener {
        void onSuccess(@NonNull User user);
        void onError(@NonNull String message);
    }

    public interface OnPrefsLoadedListener {
        void onSuccess(@NonNull NotificationPrefs prefs);
    }

    public interface OnActionListener {
        void onSuccess();
        void onError(@NonNull String message);
    }

    public void loadCurrentUser(@NonNull OnUserLoadedListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onSuccess(SessionManager.getFallbackDemoUser());
            return;
        }

        String uid = SessionManager.getCurrentUid();
        db.collection(Constants.COL_USERS).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    User user = snapshot.exists() ? snapshot.toObject(User.class) : null;
                    if (user == null) {
                        user = SessionManager.getFallbackDemoUser();
                        user.setUid(uid);
                    } else if (user.getUid() == null || user.getUid().isEmpty()) {
                        user.setUid(uid);
                    }
                    listener.onSuccess(user);
                })
                .addOnFailureListener(e -> listener.onSuccess(SessionManager.getFallbackDemoUser()));
    }

    public void updateProfile(@NonNull String displayName,
                              @NonNull String bio,
                              @NonNull String faculty,
                              @NonNull String avatarUrl,
                              @NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        FirebaseAuth auth = service.getAuth();
        if (!service.isConfigured() || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        String trimmedName = displayName.trim();
        String uid = SessionManager.getCurrentUid();

        if (auth != null) {
            FirebaseUser fbUser = auth.getCurrentUser();
            if (fbUser != null && !fbUser.isAnonymous()) {
                UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                        .setDisplayName(trimmedName)
                        .build();
                fbUser.updateProfile(profileUpdate);
            }
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("uid", uid);
        updates.put("displayName", trimmedName);
        updates.put("bio", bio.trim());
        updates.put("faculty", faculty.trim());
        updates.put("avatarUrl", avatarUrl.trim());

        db.collection(Constants.COL_USERS).document(uid)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onError("Không thể cập nhật hồ sơ: " + e.getMessage()));
    }

    public void loadNotificationPrefs(@NonNull Context context,
                                      @NonNull OnPrefsLoadedListener listener) {
        Context appContext = context.getApplicationContext();
        NotificationPrefs cached = readCachedPrefs(appContext);

        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onSuccess(cached);
            return;
        }

        String uid = SessionManager.getCurrentUid();
        db.collection(Constants.COL_USERS).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists() && snapshot.get("notificationPrefs") instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> raw = (Map<String, Object>) snapshot.get("notificationPrefs");
                        boolean comments = getBool(raw, KEY_COMMENTS, cached.notifyComments);
                        boolean upvotes = getBool(raw, KEY_UPVOTES, cached.notifyUpvotes);
                        boolean communities = getBool(raw, KEY_COMMUNITIES, cached.notifyCommunities);
                        NotificationPrefs synced = new NotificationPrefs(comments, upvotes, communities);
                        writeCachedPrefs(appContext, synced);
                        listener.onSuccess(synced);
                    } else {
                        listener.onSuccess(cached);
                    }
                })
                .addOnFailureListener(e -> listener.onSuccess(cached));
    }

    public void saveNotificationPrefs(@NonNull Context context,
                                      @NonNull NotificationPrefs prefs,
                                      @NonNull OnActionListener listener) {
        Context appContext = context.getApplicationContext();
        writeCachedPrefs(appContext, prefs);

        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onSuccess();
            return;
        }

        String uid = SessionManager.getCurrentUid();
        Map<String, Object> prefMap = new HashMap<>();
        prefMap.put(KEY_COMMENTS, prefs.notifyComments);
        prefMap.put(KEY_UPVOTES, prefs.notifyUpvotes);
        prefMap.put(KEY_COMMUNITIES, prefs.notifyCommunities);

        Map<String, Object> docUpdate = new HashMap<>();
        docUpdate.put("uid", uid);
        docUpdate.put("notificationPrefs", prefMap);

        db.collection(Constants.COL_USERS).document(uid)
                .set(docUpdate, SetOptions.merge())
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onError("Đã lưu cục bộ nhưng chưa đồng bộ được lên máy chủ: "
                                + e.getMessage()));
    }

    public void signOut() {
        SessionManager.signOut();
    }

    private NotificationPrefs readCachedPrefs(Context appContext) {
        SharedPreferences sp = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return new NotificationPrefs(
                sp.getBoolean(KEY_COMMENTS, true),
                sp.getBoolean(KEY_UPVOTES, true),
                sp.getBoolean(KEY_COMMUNITIES, true)
        );
    }

    private void writeCachedPrefs(Context appContext, NotificationPrefs prefs) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_COMMENTS, prefs.notifyComments)
                .putBoolean(KEY_UPVOTES, prefs.notifyUpvotes)
                .putBoolean(KEY_COMMUNITIES, prefs.notifyCommunities)
                .apply();
    }

    private static boolean getBool(Map<String, Object> map, String key, boolean fallback) {
        Object val = map.get(key);
        return val instanceof Boolean ? (Boolean) val : fallback;
    }
}
