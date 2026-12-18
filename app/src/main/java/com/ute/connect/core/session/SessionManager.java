package com.ute.connect.core.session;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.User;
import com.ute.connect.core.utils.Constants;

import java.util.Arrays;
import java.util.UUID;

/**
 * [BASE] Central session helper managing FirebaseAuth state, device session IDs,
 * and startup routing.
 */
public final class SessionManager {
    private static final String TAG = "SessionManager";
    private static final String PREFS_SESSION = "ute_connect_session_prefs";
    private static final String KEY_DEVICE_SESSION_ID = "device_session_id";

    /** Set to false in Task T11 for full end-to-end authentication. */
    public static final boolean DEV_BYPASS_AUTH = false;

    public enum StartDestination {
        LOGIN,
        VERIFY_EMAIL,
        ONBOARDING,
        HOME
    }

    private static Context appContext;
    private static String fallbackDeviceSessionId;

    private SessionManager() {}

    public static void init(@NonNull Context context) {
        appContext = context.getApplicationContext();
    }

    @NonNull
    public static synchronized String getDeviceSessionId() {
        if (appContext != null) {
            SharedPreferences prefs = appContext.getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            String existing = prefs.getString(KEY_DEVICE_SESSION_ID, null);
            String resolved = buildDeviceSessionId(existing, UUID.randomUUID().toString());
            if (!resolved.equals(existing)) {
                prefs.edit().putString(KEY_DEVICE_SESSION_ID, resolved).apply();
            }
            return resolved;
        }
        if (fallbackDeviceSessionId == null || fallbackDeviceSessionId.trim().isEmpty()) {
            fallbackDeviceSessionId = buildDeviceSessionId(null, UUID.randomUUID().toString());
        }
        return fallbackDeviceSessionId;
    }

    @NonNull
    public static String buildDeviceSessionId(@Nullable String existingId, @NonNull String generatedToken) {
        if (existingId != null && !existingId.trim().isEmpty()) {
            return existingId.trim();
        }
        String compact = generatedToken.replace("-", "");
        if (compact.length() > 16) {
            compact = compact.substring(0, 16);
        }
        return "dev_" + compact;
    }

    public static boolean isSessionLoggedIn(boolean devBypassAuth, boolean hasFirebaseUser, boolean isAnonymous) {
        if (devBypassAuth) {
            return true;
        }
        return hasFirebaseUser && !isAnonymous;
    }

    public static boolean shouldClearStaleAnonymousSession(boolean devBypassAuth,
                                                           boolean hasFirebaseUser,
                                                           boolean isAnonymous) {
        return !devBypassAuth && hasFirebaseUser && isAnonymous;
    }

    @NonNull
    public static String resolveUid(boolean devBypassAuth,
                                    @Nullable String firebaseUid,
                                    boolean isAnonymous) {
        if (firebaseUid != null && !firebaseUid.trim().isEmpty() && (!isAnonymous || devBypassAuth)) {
            return firebaseUid;
        }
        return devBypassAuth ? Constants.DEMO_UID : "";
    }

    @NonNull
    public static String resolveDisplayName(boolean devBypassAuth,
                                            @Nullable String firebaseDisplayName,
                                            boolean isAnonymous) {
        if (firebaseDisplayName != null && !firebaseDisplayName.trim().isEmpty() && (!isAnonymous || devBypassAuth)) {
            return firebaseDisplayName;
        }
        return devBypassAuth ? Constants.DEMO_DISPLAY_NAME : "";
    }

    @NonNull
    public static String resolveEmail(boolean devBypassAuth,
                                      @Nullable String firebaseEmail,
                                      boolean isAnonymous) {
        if (firebaseEmail != null && !firebaseEmail.trim().isEmpty() && (!isAnonymous || devBypassAuth)) {
            return firebaseEmail;
        }
        return devBypassAuth ? Constants.DEMO_EMAIL : "";
    }

    /**
     * Resolves initial screen using Firebase Auth verification state (FirebaseUser.isEmailVerified()).
     */
    @NonNull
    public static StartDestination resolveStartDestination(boolean loggedIn,
                                                           boolean firebaseEmailVerified,
                                                           boolean onboardingCompleted) {
        if (!loggedIn) {
            return StartDestination.LOGIN;
        }
        if (!firebaseEmailVerified) {
            return StartDestination.VERIFY_EMAIL;
        }
        if (!onboardingCompleted) {
            return StartDestination.ONBOARDING;
        }
        return StartDestination.HOME;
    }

    public static boolean clearAnonymousSessionIfNeeded() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        if (auth == null) {
            return false;
        }
        FirebaseUser fbUser = auth.getCurrentUser();
        if (shouldClearStaleAnonymousSession(DEV_BYPASS_AUTH, fbUser != null, fbUser != null && fbUser.isAnonymous())) {
            Log.i(TAG, "Clearing stale anonymous Firebase session while DEV_BYPASS_AUTH is false.");
            auth.signOut();
            return true;
        }
        return false;
    }

    /**
     * Ensures a valid FirebaseAuth session exists in DEV_BYPASS_AUTH mode (via Anonymous sign-in).
     * When DEV_BYPASS_AUTH is false, clears any stale anonymous user and only runs onReady
     * when a real non-anonymous user is signed in.
     */
    public static void ensureDevSessionReady(@Nullable Runnable onReady) {
        clearAnonymousSessionIfNeeded();

        FirebaseService service = FirebaseService.getInstance();
        if (!service.isConfigured() || service.getAuth() == null) {
            if (DEV_BYPASS_AUTH && onReady != null) {
                onReady.run();
            }
            return;
        }
        FirebaseAuth auth = service.getAuth();
        if (!DEV_BYPASS_AUTH) {
            if (isLoggedIn() && onReady != null) {
                onReady.run();
            }
            return;
        }
        if (auth.getCurrentUser() != null) {
            if (onReady != null) {
                onReady.run();
            }
            return;
        }
        auth.signInAnonymously()
                .addOnSuccessListener(result -> {
                    Log.i(TAG, "DEV_BYPASS_AUTH signed in anonymously: "
                            + (result.getUser() != null ? result.getUser().getUid() : "null"));
                    if (onReady != null) {
                        onReady.run();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Anonymous sign-in not enabled; falling back to DEMO_UID. "
                            + "Enable Anonymous provider in Firebase Auth for dev mode.", e);
                    if (onReady != null) {
                        onReady.run();
                    }
                });
    }

    public static boolean isLoggedIn() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
        return isSessionLoggedIn(DEV_BYPASS_AUTH, fbUser != null, fbUser != null && fbUser.isAnonymous());
    }

    public static boolean isEmailVerifiedNow() {
        if (DEV_BYPASS_AUTH) {
            return true;
        }
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
        return fbUser != null && !fbUser.isAnonymous() && fbUser.isEmailVerified();
    }

    @NonNull
    public static String getCurrentUid() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
        return resolveUid(
                DEV_BYPASS_AUTH,
                fbUser != null ? fbUser.getUid() : null,
                fbUser != null && fbUser.isAnonymous()
        );
    }

    @NonNull
    public static String getCurrentDisplayName() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
        return resolveDisplayName(
                DEV_BYPASS_AUTH,
                fbUser != null ? fbUser.getDisplayName() : null,
                fbUser != null && fbUser.isAnonymous()
        );
    }

    @NonNull
    public static String getCurrentEmail() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
        return resolveEmail(
                DEV_BYPASS_AUTH,
                fbUser != null ? fbUser.getEmail() : null,
                fbUser != null && fbUser.isAnonymous()
        );
    }

    @NonNull
    public static User getFallbackDemoUser() {
        User u = new User(Constants.DEMO_UID, Constants.DEMO_DISPLAY_NAME, Constants.DEMO_EMAIL);
        u.setFaculty(Constants.DEMO_FACULTY);
        u.setBio(Constants.DEMO_BIO);
        u.setOnboardingCompleted(true);
        u.setEmailVerified(true);
        u.setJoinedCommunities(Arrays.asList("ute-cntt", "goc-hoc-tap"));
        return u;
    }

    public static void signOut() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        if (auth != null) {
            auth.signOut();
        }
    }
}
