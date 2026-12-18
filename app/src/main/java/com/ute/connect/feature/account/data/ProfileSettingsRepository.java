package com.ute.connect.feature.account.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.NonNull;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.User;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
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

    public static class SessionsPayload {
        public final List<UserSession> sessions;
        public final boolean fromFirestore;

        public SessionsPayload(@NonNull List<UserSession> sessions, boolean fromFirestore) {
            this.sessions = sessions;
            this.fromFirestore = fromFirestore;
        }
    }

    public interface OnSessionsLoadedListener {
        void onSuccess(@NonNull SessionsPayload payload);
        void onError(@NonNull String message);
    }

    public void loadCurrentUser(@NonNull OnUserLoadedListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            if (SessionManager.DEV_BYPASS_AUTH) {
                listener.onSuccess(SessionManager.getFallbackDemoUser());
            } else {
                listener.onError("Firebase chưa được cấu hình.");
            }
            return;
        }

        String uid = SessionManager.getCurrentUid();
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    User user = snapshot.exists() ? snapshot.toObject(User.class) : null;
                    if (user == null) {
                        if (SessionManager.DEV_BYPASS_AUTH) {
                            user = SessionManager.getFallbackDemoUser();
                            user.setUid(uid);
                        } else {
                            user = new User(uid, SessionManager.getCurrentDisplayName(),
                                    SessionManager.getCurrentEmail());
                        }
                    } else if (user.getUid() == null || user.getUid().isEmpty()) {
                        user.setUid(uid);
                    }
                    listener.onSuccess(user);
                })
                .addOnFailureListener(e -> {
                    if (SessionManager.DEV_BYPASS_AUTH) {
                        listener.onSuccess(SessionManager.getFallbackDemoUser());
                    } else {
                        listener.onError("Không thể tải thông tin tài khoản: " + e.getMessage());
                    }
                });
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
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }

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
        String uid = SessionManager.getCurrentUid();
        NotificationPrefs cached = readCachedPrefs(appContext, uid);

        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onSuccess(cached);
            return;
        }

        if (uid.isEmpty()) {
            listener.onSuccess(cached);
            return;
        }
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
                        writeCachedPrefs(appContext, uid, synced);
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
        String uid = SessionManager.getCurrentUid();
        writeCachedPrefs(appContext, uid, prefs);

        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onError("Đã lưu cục bộ nhưng chưa cấu hình Firebase.");
            return;
        }

        if (uid.isEmpty()) {
            listener.onError("Đã lưu cục bộ nhưng chưa đồng bộ do chưa đăng nhập.");
            return;
        }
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

    public void changePassword(@NonNull String currentPassword,
                               @NonNull String newPassword,
                               @NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        if (!service.isConfigured() || auth == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser == null || fbUser.isAnonymous()
                || fbUser.getEmail() == null || fbUser.getEmail().trim().isEmpty()) {
            listener.onError("Vui lòng đăng nhập bằng tài khoản email để đổi mật khẩu.");
            return;
        }

        AuthCredential credential = EmailAuthProvider.getCredential(fbUser.getEmail(), currentPassword);
        fbUser.reauthenticate(credential)
                .addOnSuccessListener(unused -> fbUser.updatePassword(newPassword)
                        .addOnSuccessListener(v -> listener.onSuccess())
                        .addOnFailureListener(e -> listener.onError(mapSecurityException(e))))
                .addOnFailureListener(e -> listener.onError(mapSecurityException(e)));
    }

    public void loadSessions(@NonNull OnSessionsLoadedListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            if (SessionManager.DEV_BYPASS_AUTH) {
                listener.onSuccess(new SessionsPayload(getFallbackSessions(), false));
            } else {
                listener.onError("Firebase chưa được cấu hình.");
            }
            return;
        }

        String uid = SessionManager.getCurrentUid();
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ.");
            return;
        }
        String currentDeviceId = SessionManager.getDeviceSessionId();
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SESSIONS)
                .orderBy("lastActiveAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<UserSession> result = new ArrayList<>();
                    if (snapshot != null && !snapshot.isEmpty()) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            UserSession s = doc.toObject(UserSession.class);
                            if (s != null) {
                                if (s.getSessionId() == null || s.getSessionId().isEmpty()) {
                                    s.setSessionId(doc.getId());
                                }
                                s.setCurrent(currentDeviceId.equals(s.getSessionId()));
                                result.add(s);
                            }
                        }
                    }
                    if (result.isEmpty()) {
                        listener.onSuccess(new SessionsPayload(getFallbackSessions(), false));
                    } else {
                        listener.onSuccess(new SessionsPayload(result, true));
                    }
                })
                .addOnFailureListener(e ->
                        listener.onError("Không thể tải danh sách phiên đăng nhập: " + e.getMessage()));
    }

    public void revokeSession(@NonNull String sessionId, @NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        String uid = SessionManager.getCurrentUid();
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ.");
            return;
        }
        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SESSIONS).document(sessionId)
                .delete()
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onError("Không thể đăng xuất thiết bị: " + e.getMessage()));
    }

    private List<UserSession> getFallbackSessions() {
        String deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        return Collections.singletonList(new UserSession(
                SessionManager.getDeviceSessionId(),
                deviceName,
                "Android " + Build.VERSION.RELEASE,
                Timestamp.now(),
                true
        ));
    }

    private String mapSecurityException(@NonNull Exception e) {
        if (e instanceof FirebaseNetworkException) {
            return "Không có kết nối mạng. Vui lòng kiểm tra lại Internet.";
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Thao tác quá nhiều lần. Vui lòng thử lại sau ít phút.";
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Mật khẩu hiện tại không chính xác.";
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "Mật khẩu mới quá yếu. Vui lòng chọn mật khẩu tối thiểu 6 ký tự.";
        }
        return e.getMessage() != null ? e.getMessage() : "Đã xảy ra lỗi. Vui lòng thử lại.";
    }

    private NotificationPrefs readCachedPrefs(Context appContext, String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            return new NotificationPrefs(true, true, true);
        }
        String prefix = uid.trim() + "_";
        SharedPreferences sp = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return new NotificationPrefs(
                sp.getBoolean(prefix + KEY_COMMENTS, true),
                sp.getBoolean(prefix + KEY_UPVOTES, true),
                sp.getBoolean(prefix + KEY_COMMUNITIES, true)
        );
    }

    private void writeCachedPrefs(Context appContext, String uid, NotificationPrefs prefs) {
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }
        String prefix = uid.trim() + "_";
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(prefix + KEY_COMMENTS, prefs.notifyComments)
                .putBoolean(prefix + KEY_UPVOTES, prefs.notifyUpvotes)
                .putBoolean(prefix + KEY_COMMUNITIES, prefs.notifyCommunities)
                .apply();
    }

    private static boolean getBool(Map<String, Object> map, String key, boolean fallback) {
        Object val = map.get(key);
        return val instanceof Boolean ? (Boolean) val : fallback;
    }
}
