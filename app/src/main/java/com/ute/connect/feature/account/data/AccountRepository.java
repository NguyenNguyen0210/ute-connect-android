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
import com.ute.connect.core.firebase.DemoDataSeeder;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.Community;
import com.ute.connect.core.model.User;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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

    public interface OnAuthSuccessListener {
        void onSuccess(@NonNull User user);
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

    public interface OnOtpSentListener {
        void onSuccess(@NonNull String otpCode);
        void onError(@NonNull String message);
    }

    public void login(@NonNull String email, @NonNull String password,
                      @NonNull OnAuthSuccessListener listener) {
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
                    String uid = fbUser.getUid();
                    recordCurrentDeviceSession(db, uid);
                    db.collection(Constants.COL_USERS).document(uid)
                            .get()
                            .addOnSuccessListener(snapshot -> {
                                User user = snapshot.exists() ? snapshot.toObject(User.class) : null;
                                if (user == null) {
                                    String name = fbUser.getDisplayName() != null
                                            ? fbUser.getDisplayName() : "";
                                    String mail = fbUser.getEmail() != null
                                            ? fbUser.getEmail() : email.trim();
                                    user = new User(uid, name, mail);
                                } else if (user.getUid() == null || user.getUid().isEmpty()) {
                                    user.setUid(uid);
                                }
                                if (fbUser.isEmailVerified() && !user.isEmailVerified()) {
                                    user.setEmailVerified(true);
                                    Map<String, Object> verifiedSync = new HashMap<>();
                                    verifiedSync.put("emailVerified", true);
                                    db.collection(Constants.COL_USERS).document(uid)
                                            .set(verifiedSync, SetOptions.merge());
                                }
                                listener.onSuccess(user);
                            })
                            .addOnFailureListener(e -> {
                                String name = fbUser.getDisplayName() != null
                                        ? fbUser.getDisplayName() : "";
                                String mail = fbUser.getEmail() != null
                                        ? fbUser.getEmail() : email.trim();
                                User fallback = new User(uid, name, mail);
                                fallback.setEmailVerified(fbUser.isEmailVerified());
                                listener.onSuccess(fallback);
                            });
                })
                .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.LOGIN)));
    }

    public void register(@NonNull String displayName, @NonNull String email, @NonNull String password,
                         @NonNull OnAuthSuccessListener listener) {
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
                    newUser.setDemoOtpVerified(false);

                    db.collection(Constants.COL_USERS).document(uid)
                            .set(newUser)
                            .addOnSuccessListener(unused -> {
                                DemoDataSeeder.seedForNewUser(uid);
                                listener.onSuccess(newUser);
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
            listener.onSuccess(getFallbackCommunities());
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
                    if (list.isEmpty()) {
                        list = getFallbackCommunities();
                    }
                    listener.onSuccess(list);
                })
                .addOnFailureListener(e -> listener.onSuccess(getFallbackCommunities()));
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
            listener.onSuccess();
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

    public void sendVerificationHybrid(@NonNull String email, @NonNull OnOtpSentListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || auth == null || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser != null && !fbUser.isAnonymous()) {
            fbUser.sendEmailVerification();
        }

        int codeNum = 100000 + new SecureRandom().nextInt(900000);
        String otpCode = String.format(Locale.US, "%06d", codeNum);
        String uid = SessionManager.getCurrentUid();
        if (uid.isEmpty()) {
            listener.onError("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }

        Map<String, Object> otpData = new HashMap<>();
        otpData.put("code", otpCode);
        otpData.put("email", email.trim());
        otpData.put("createdAt", Timestamp.now());
        otpData.put("expiresAt", new Timestamp(new Date(System.currentTimeMillis() + 10 * 60_000L)));

        db.collection(Constants.COL_USERS).document(uid)
                .collection("verificationCodes").document("current")
                .set(otpData)
                .addOnSuccessListener(unused -> listener.onSuccess(otpCode))
                .addOnFailureListener(e ->
                        listener.onError("Không thể tạo mã xác minh: " + e.getMessage()));
    }

    public void verifyOtpCode(@NonNull String inputCode, @NonNull OnActionListener listener) {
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
        db.collection(Constants.COL_USERS).document(uid)
                .collection("verificationCodes").document("current")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        listener.onError("Chưa có mã OTP. Vui lòng bấm gửi lại mã.");
                        return;
                    }
                    String savedCode = snapshot.getString("code");
                    Timestamp expiresAt = snapshot.getTimestamp("expiresAt");
                    boolean notExpired = expiresAt == null
                            || expiresAt.toDate().after(new Date());

                    if (savedCode != null && savedCode.equals(inputCode.trim()) && notExpired) {
                        Map<String, Object> userUpdate = new HashMap<>();
                        // Chỉ đánh dấu demoOtpVerified; KHÔNG ghi nhận emailVerified thật nếu chưa bấm link Firebase
                        userUpdate.put("demoOtpVerified", true);
                        db.collection(Constants.COL_USERS).document(uid)
                                .set(userUpdate, SetOptions.merge())
                                .addOnSuccessListener(unused -> {
                                    snapshot.getReference().delete();
                                    listener.onSuccess();
                                })
                                .addOnFailureListener(e ->
                                        listener.onError("Không thể cập nhật trạng thái xác minh: "
                                                + e.getMessage()));
                    } else {
                        listener.onError("Mã OTP không chính xác hoặc đã hết hạn.");
                    }
                })
                .addOnFailureListener(e ->
                        listener.onError("Không thể kiểm tra mã OTP: " + e.getMessage()));
    }

    public void checkEmailLinkVerified(@NonNull OnActionListener listener) {
        FirebaseService service = FirebaseService.getInstance();
        FirebaseAuth auth = service.getAuth();
        FirebaseFirestore db = service.getFirestore();
        if (!service.isConfigured() || auth == null || db == null) {
            listener.onError("Firebase chưa được cấu hình.");
            return;
        }

        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser == null || fbUser.isAnonymous()) {
            listener.onError("Vui lòng đăng nhập lại hoặc nhập mã OTP 6 số.");
            return;
        }

        fbUser.reload()
                .addOnSuccessListener(unused -> {
                    if (fbUser.isEmailVerified()) {
                        Map<String, Object> userUpdate = new HashMap<>();
                        userUpdate.put("emailVerified", true);
                        db.collection(Constants.COL_USERS).document(fbUser.getUid())
                                .set(userUpdate, SetOptions.merge())
                                .addOnSuccessListener(v -> listener.onSuccess())
                                .addOnFailureListener(e -> listener.onSuccess());
                    } else {
                        listener.onError("Email chưa được xác minh. Hãy mở liên kết trong hộp thư hoặc nhập mã OTP 6 số.");
                    }
                })
                .addOnFailureListener(e -> listener.onError(mapAuthException(e, AuthErrorContext.VERIFY_EMAIL)));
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

        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser != null && !fbUser.isAnonymous()) {
            fbUser.updatePassword(newPassword)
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

    private List<Community> getFallbackCommunities() {
        return Arrays.asList(
                new Community("ute-cntt", "UTE CNTT", "\uD83D\uDCBB",
                        "Nơi chia sẻ kiến thức và kết nối sinh viên CNTT.", 2400, 128, true),
                new Community("goc-hoc-tap", "Góc học tập", "\uD83D\uDCDA",
                        "Tài liệu môn học, đề ôn cuối kỳ và kinh nghiệm học tập.", 2400, 96, true),
                new Community("tan-sinh-vien", "Tân sinh viên", "\uD83C\uDF93",
                        "Hỏi đáp nhập học, đăng ký tín chỉ và đời sống năm nhất.", 1520, 64, true),
                new Community("doi-song-ute", "Đời sống UTE", "\u2615",
                        "Ký túc xá, quán ăn quanh trường và chuyện sinh viên.", 1890, 82, true),
                new Community("ky-thuat", "Kỹ thuật", "\u2699\uFE0F",
                        "Cộng đồng sinh viên khối ngành kỹ thuật HCMUTE.", 1120, 45, true),
                new Community("cau-lac-bo", "Câu lạc bộ", "\uD83C\uDFC6",
                        "Thông tin hoạt động câu lạc bộ, đội, nhóm tại UTE.", 980, 39, true)
        );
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
}
