package com.ute.connect.feature.account.data;

import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthActionCodeException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.NotificationItem;
import com.ute.connect.core.model.User;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [TV1] Repository handling Authentication, User document creation, and Onboarding setup.
 */
public class AccountRepository {

    public enum AuthErrorContext {
        LOGIN,
        REGISTER,
        RESET_PASSWORD,
        VERIFY_EMAIL
    }

    public static class LoginResult {
        public final User user;
        public final boolean firebaseEmailVerified;

        public LoginResult(@NonNull User user, boolean firebaseEmailVerified) {
            this.user = user;
            this.firebaseEmailVerified = firebaseEmailVerified;
        }
    }

    public static class RegisterResult {
        public final User user;
        public final boolean verificationEmailSent;
        @Nullable
        public final String verificationEmailError;

        public RegisterResult(@NonNull User user,
                              boolean verificationEmailSent,
                              @Nullable String verificationEmailError) {
            this.user = user;
            this.verificationEmailSent = verificationEmailSent;
            this.verificationEmailError = verificationEmailError;
        }
    }

    public interface OnLoginSuccessListener {
        void onSuccess(@NonNull LoginResult result);
        void onError(@NonNull String message);
    }

    public interface OnRegisterSuccessListener {
        void onSuccess(@NonNull RegisterResult result);
        void onError(@NonNull String message);
    }

    public interface OnCommunitiesLoadedListener {
        void onSuccess(@NonNull List<Community> communities);
        void onError(@NonNull String message);
    }

    public interface OnActionListener {
        void onSuccess();
        void onError(@NonNull String message);
    }

    public interface OnVerificationCheckListener {
        void onVerified(boolean onboardingCompleted);
        void onNotVerified(@NonNull String message);
        void onError(@NonNull String message);
    }

    public void login(@NonNull String email, @NonNull String password,
                      @NonNull OnLoginSuccessListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || auth == null || db == null) {
            listener.onError("Firebase chưa được cấu hình. Vui lòng kiểm tra google-services.json.");
            return;
        }

        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser fbUser = authResult.getUser();
                    if (fbUser == null) {
                        listener.onError("Không thể lấy thông tin tài khoản.");
                        return;
                    }
                    fbUser.reload()
                            .addOnSuccessListener(unused -> {
                                FirebaseUser refreshed = auth.getCurrentUser();
                                FirebaseUser activeUser = refreshed != null ? refreshed : fbUser;
                                String uid = activeUser.getUid();
                                boolean firebaseVerified = activeUser.isEmailVerified();
                                recordCurrentDeviceSession(db, uid);

                                if (!firebaseVerified) {
                                    String name = activeUser.getDisplayName() != null
                                            ? activeUser.getDisplayName() : "";
                                    String mail = activeUser.getEmail() != null
                                            ? activeUser.getEmail() : email.trim();
                                    listener.onSuccess(new LoginResult(new User(uid, name, mail), false));
                                    return;
                                }

                                activeUser.getIdToken(true)
                                        .addOnCompleteListener(tokenTask -> db.collection(Constants.COL_USERS).document(uid)
                                                .get()
                                                .addOnSuccessListener(snapshot -> {
                                                    User user = snapshot.exists() ? snapshot.toObject(User.class) : null;
                                                    if (user == null) {
                                                        String name = activeUser.getDisplayName() != null
                                                                ? activeUser.getDisplayName() : "";
                                                        String mail = activeUser.getEmail() != null
                                                                ? activeUser.getEmail() : email.trim();
                                                        user = new User(uid, name, mail);
                                                    } else if (user.getUid() == null || user.getUid().isEmpty()) {
                                                        user.setUid(uid);
                                                    }
                                                    if (!user.isEmailVerified()) {
                                                        user.setEmailVerified(true);
                                                        Map<String, Object> verifiedSync = new HashMap<>();
                                                        verifiedSync.put("emailVerified", true);
                                                        db.collection(Constants.COL_USERS).document(uid)
                                                                .set(verifiedSync, SetOptions.merge());
                                                    }
                                                    listener.onSuccess(new LoginResult(user, true));
                                                })
                                                .addOnFailureListener(e -> listener.onError(
                                                        "Không thể tải trạng thái tài khoản. Vui lòng kiểm tra mạng và thử lại.")));
                            })
                            .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.LOGIN)));
                })
                .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.LOGIN)));
    }

    public void register(@NonNull String displayName, @NonNull String email, @NonNull String password,
                         @NonNull OnRegisterSuccessListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || auth == null || db == null) {
            listener.onError("Firebase chưa được cấu hình. Vui lòng kiểm tra google-services.json.");
            return;
        }

        String trimmedName = displayName.trim();
        String trimmedEmail = email.trim();

        auth.createUserWithEmailAndPassword(trimmedEmail, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser fbUser = authResult.getUser();
                    if (fbUser == null) {
                        listener.onError("Không thể tạo tài khoản. Vui lòng thử lại.");
                        return;
                    }

                    UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                            .setDisplayName(trimmedName)
                            .build();
                    fbUser.updateProfile(profileUpdate);

                    String uid = fbUser.getUid();
                    User newUser = new User(uid, trimmedName, trimmedEmail);
                    newUser.setOnboardingCompleted(false);
                    newUser.setEmailVerified(false);

                    db.collection(Constants.COL_USERS).document(uid)
                            .set(newUser)
                            .addOnSuccessListener(unused -> {
                                initNewUserSubcollections(db, uid);
                                fbUser.sendEmailVerification()
                                        .addOnSuccessListener(v ->
                                                listener.onSuccess(new RegisterResult(newUser, true, null)))
                                        .addOnFailureListener(e ->
                                                listener.onSuccess(new RegisterResult(
                                                        newUser,
                                                        false,
                                                        mapAuthException(e, AuthErrorContext.VERIFY_EMAIL)
                                                )));
                            })
                            .addOnFailureListener(e ->
                                    listener.onError("Tạo tài khoản thành công nhưng lưu hồ sơ thất bại: "
                                            + e.getMessage()));
                })
                .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.REGISTER)));
    }

    public void loadSuggestedCommunities(@NonNull OnCommunitiesLoadedListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        db.collection(Constants.COL_COMMUNITIES)
                .orderBy("memberCount", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Community> list = new ArrayList<>();
                    if (snapshot != null && !snapshot.isEmpty()) {
                        list = snapshot.toObjects(Community.class);
                    }
                    listener.onSuccess(list);
                })
                .addOnFailureListener(e ->
                        listener.onError("Không thể tải danh sách cộng đồng: " + e.getMessage()));
    }

    public void completeOnboarding(@NonNull String faculty,
                                   @NonNull List<String> joinedCommunitySlugs,
                                   @NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        String uid = SessionManager.getCurrentUid();
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        String displayName = SessionManager.getCurrentDisplayName();
        List<String> safeSlugs = joinedCommunitySlugs != null
                ? new ArrayList<>(joinedCommunitySlugs) : new ArrayList<>();

        WriteBatch batch = db.batch();

        Map<String, Object> userUpdates = new HashMap<>();
        userUpdates.put("uid", uid);
        userUpdates.put("faculty", faculty);
        userUpdates.put("joinedCommunities", safeSlugs);
        userUpdates.put("onboardingCompleted", true);
        batch.set(db.collection(Constants.COL_USERS).document(uid), userUpdates, SetOptions.merge());

        for (String slug : safeSlugs) {
            if (slug == null || slug.trim().isEmpty()) {
                continue;
            }
            Map<String, Object> memberData = new HashMap<>();
            memberData.put("uid", uid);
            memberData.put("displayName", displayName);
            memberData.put("joinedAt", Timestamp.now());

            batch.set(db.collection(Constants.COL_COMMUNITIES).document(slug)
                    .collection(Constants.SUB_MEMBERS).document(uid), memberData, SetOptions.merge());

            Map<String, Object> communityInc = new HashMap<>();
            communityInc.put("memberCount", FieldValue.increment(1));
            batch.set(db.collection(Constants.COL_COMMUNITIES).document(slug),
                    communityInc, SetOptions.merge());
        }

        batch.commit()
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onError("Không thể lưu hồ sơ: " + e.getMessage()));
    }

    public void skipOnboarding(@NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        String uid = SessionManager.getCurrentUid();
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("uid", uid);
        updates.put("onboardingCompleted", true);

        db.collection(Constants.COL_USERS).document(uid)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onError("Không thể bỏ qua bước khởi tạo: " + e.getMessage()));
    }

    public void sendVerificationEmail(@NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        if (!service.isConfigured() || auth == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser == null || fbUser.isAnonymous()) {
            listener.onError("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
            return;
        }
        final String expectedUid = fbUser.getUid();

        fbUser.sendEmailVerification()
                .addOnSuccessListener(unused -> {
                    FirebaseUser current = auth.getCurrentUser();
                    if (current == null || !expectedUid.equals(current.getUid())) return;
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    FirebaseUser current = auth.getCurrentUser();
                    if (current == null || !expectedUid.equals(current.getUid())) return;
                    listener.onError(mapAuthException(e, AuthErrorContext.VERIFY_EMAIL));
                });
    }

    public void checkEmailVerified(@NonNull OnVerificationCheckListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || auth == null || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser == null || fbUser.isAnonymous()) {
            listener.onError("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
            return;
        }
        final String expectedUid = fbUser.getUid();

        fbUser.reload()
                .addOnSuccessListener(unused -> {
                    FirebaseUser refreshed = auth.getCurrentUser();
                    if (refreshed == null || !expectedUid.equals(refreshed.getUid())) {
                        return;
                    }
                    if (!refreshed.isEmailVerified()) {
                        listener.onNotVerified("Email chưa được xác minh. Vui lòng mở liên kết trong hộp thư và thử lại.");
                        return;
                    }
                    String uid = refreshed.getUid();
                    refreshed.getIdToken(true)
                            .addOnSuccessListener(tokenResult -> db.collection(Constants.COL_USERS).document(uid)
                                    .get()
                                    .addOnSuccessListener(snapshot -> {
                                        FirebaseUser now = auth.getCurrentUser();
                                        if (now == null || !expectedUid.equals(now.getUid())) return;
                                        User user = snapshot.exists() ? snapshot.toObject(User.class) : null;
                                        boolean onboardingCompleted = user != null && user.isOnboardingCompleted();
                                        Map<String, Object> userUpdate = new HashMap<>();
                                        userUpdate.put("emailVerified", true);
                                        db.collection(Constants.COL_USERS).document(uid)
                                                .set(userUpdate, SetOptions.merge());
                                        listener.onVerified(onboardingCompleted);
                                    })
                                    .addOnFailureListener(e -> {
                                        FirebaseUser now = auth.getCurrentUser();
                                        if (now == null || !expectedUid.equals(now.getUid())) return;
                                        listener.onError("Không thể tải thông tin tài khoản: " + e.getMessage());
                                    }))
                            .addOnFailureListener(e -> {
                                FirebaseUser now = auth.getCurrentUser();
                                if (now == null || !expectedUid.equals(now.getUid())) return;
                                listener.onError(mapAuthException(e, AuthErrorContext.VERIFY_EMAIL));
                            });
                })
                .addOnFailureListener(e -> {
                    FirebaseUser now = auth.getCurrentUser();
                    if (now == null || !expectedUid.equals(now.getUid())) return;
                    listener.onError(mapAuthException(e, AuthErrorContext.VERIFY_EMAIL));
                });
    }

    public void sendPasswordResetEmail(@NonNull String email, @NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        if (!service.isConfigured() || auth == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.RESET_PASSWORD)));
    }

    public void confirmPasswordReset(@Nullable String oobCode, @NonNull String newPassword,
                                     @NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        if (!service.isConfigured() || auth == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        if (oobCode != null && !oobCode.trim().isEmpty()) {
            auth.confirmPasswordReset(oobCode.trim(), newPassword)
                    .addOnSuccessListener(unused -> listener.onSuccess())
                    .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.RESET_PASSWORD)));
            return;
        }

        listener.onError("Vui lòng nhập mã đặt lại mật khẩu từ email hoặc mở liên kết đặt lại mật khẩu.");
    }

    private void recordCurrentDeviceSession(@NonNull FirebaseFirestore db, @NonNull String uid) {
        String sessionId = SessionManager.getDeviceSessionId();
        String deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        Map<String, Object> sessionData = new HashMap<>();
        sessionData.put("sessionId", sessionId);
        sessionData.put("deviceName", deviceName);
        sessionData.put("platform", "Android " + Build.VERSION.RELEASE);
        sessionData.put("lastActiveAt", Timestamp.now());
        sessionData.put("current", true);

        db.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SESSIONS).document(sessionId)
                .set(sessionData, SetOptions.merge());
    }

    private String mapAuthException(@NonNull Exception e, @NonNull AuthErrorContext context) {
        if (e instanceof FirebaseNetworkException) {
            return "Không có kết nối mạng. Vui lòng kiểm tra lại Internet.";
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Thao tác quá nhiều lần. Vui lòng thử lại sau ít phút.";
        }
        if (e instanceof FirebaseAuthActionCodeException) {
            return mapAuthErrorMessage(
                    ((FirebaseAuthActionCodeException) e).getErrorCode(),
                    e.getMessage(),
                    context
            );
        }
        if (e instanceof FirebaseAuthInvalidUserException) {
            return "Tài khoản không tồn tại hoặc đã bị vô hiệu hóa.";
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return mapAuthErrorMessage(
                    ((FirebaseAuthInvalidCredentialsException) e).getErrorCode(),
                    e.getMessage(),
                    context
            );
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Email này đã được đăng ký.";
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "Mật khẩu quá yếu. Vui lòng chọn mật khẩu tối thiểu 6 ký tự.";
        }
        return e.getMessage() != null ? e.getMessage() : "Đã xảy ra lỗi. Vui lòng thử lại.";
    }

    @NonNull
    public static String mapAuthErrorMessage(@Nullable String errorCode,
                                             @Nullable String fallbackMessage,
                                             @NonNull AuthErrorContext context) {
        if ("ERROR_EXPIRED_ACTION_CODE".equals(errorCode)) {
            return "Mã khôi phục đã hết hạn. Vui lòng yêu cầu gửi lại email đặt lại mật khẩu.";
        }
        if ("ERROR_INVALID_ACTION_CODE".equals(errorCode)) {
            return "Mã khôi phục không hợp lệ hoặc đã được sử dụng.";
        }
        if (context == AuthErrorContext.RESET_PASSWORD) {
            if ("ERROR_USER_NOT_FOUND".equals(errorCode)) {
                return "Không tìm thấy tài khoản tương ứng với email này.";
            }
            if ("ERROR_INVALID_EMAIL".equals(errorCode)) {
                return "Email không hợp lệ.";
            }
            return "Mã khôi phục không hợp lệ hoặc đã hết hạn.";
        }
        if (context == AuthErrorContext.LOGIN) {
            return "Email hoặc mật khẩu không chính xác.";
        }
        if (context == AuthErrorContext.REGISTER) {
            return "Email không hợp lệ.";
        }
        return fallbackMessage != null && !fallbackMessage.trim().isEmpty()
                ? fallbackMessage
                : "Đã xảy ra lỗi xác thực. Vui lòng thử lại.";
    }

    private void initNewUserSubcollections(FirebaseFirestore firestore, String uid) {
        if (firestore == null || uid == null || uid.isEmpty()) {
            return;
        }
        WriteBatch batch = firestore.batch();
        NotificationItem welcome = new NotificationItem(
                "notif_welcome",
                "COMMUNITY",
                "Chào mừng bạn gia nhập cộng đồng sinh viên UTE Connect!",
                "",
                false,
                Timestamp.now()
        );
        batch.set(firestore.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_NOTIFICATIONS).document(welcome.getId()), welcome);

        String deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        String sessionId = SessionManager.getDeviceSessionId();
        UserSession session = new UserSession(
                sessionId,
                deviceName,
                "Android " + Build.VERSION.RELEASE,
                Timestamp.now(),
                true
        );
        batch.set(firestore.collection(Constants.COL_USERS).document(uid)
                .collection(Constants.SUB_SESSIONS).document(sessionId), session);
        batch.commit();
    }
}
