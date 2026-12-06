package com.ute.connect.core.session;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.User;
import com.ute.connect.core.utils.Constants;

import java.util.Arrays;

/**
 * [BASE] Central session helper decoupling TV1 (Auth) and TV2 (Social Feed).
 *
 * When DEV_BYPASS_AUTH is true (during Sprint 1-3), TV2 can launch straight into HomeFeed
 * and test all 10 social screens without waiting for TV1's Login screen.
 * ensureDevSessionReady() signs in anonymously when needed so Firestore rules (request.auth != null)
 * succeed without PERMISSION_DENIED during parallel development.
 * Set DEV_BYPASS_AUTH = false in Sprint 4 (Task T11) for full end-to-end authentication.
 */
public final class SessionManager {
    private static final String TAG = "SessionManager";

    /** Set to false in Task T11 when integrating real end-to-end Auth flow. */
    public static final boolean DEV_BYPASS_AUTH = true;

    private SessionManager() {}

    /**
     * Ensures a valid FirebaseAuth session exists in DEV_BYPASS_AUTH mode (via Anonymous sign-in)
     * before executing initial Firestore reads/seeds, preventing PERMISSION_DENIED errors.
     */
    public static void ensureDevSessionReady(@Nullable Runnable onReady) {
        FirebaseService service = FirebaseService.getInstance();
        if (!service.isConfigured() || service.getAuth() == null) {
            if (onReady != null) onReady.run();
            return;
        }
        FirebaseAuth auth = service.getAuth();
        if (!DEV_BYPASS_AUTH || auth.getCurrentUser() != null) {
            if (onReady != null) onReady.run();
            return;
        }
        auth.signInAnonymously()
                .addOnSuccessListener(result -> {
                    Log.i(TAG, "DEV_BYPASS_AUTH signed in anonymously: "
                            + (result.getUser() != null ? result.getUser().getUid() : "null"));
                    if (onReady != null) onReady.run();
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Anonymous sign-in not enabled; falling back to DEMO_UID. "
                            + "Enable Anonymous provider in Firebase Auth for dev mode.", e);
                    if (onReady != null) onReady.run();
                });
    }

    public static boolean isLoggedIn() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        if (auth != null && auth.getCurrentUser() != null) {
            return true;
        }
        return DEV_BYPASS_AUTH;
    }

    @NonNull
    public static String getCurrentUid() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        if (auth != null && auth.getCurrentUser() != null) {
            return auth.getCurrentUser().getUid();
        }
        return Constants.DEMO_UID;
    }

    @NonNull
    public static String getCurrentDisplayName() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        if (auth != null && auth.getCurrentUser() != null) {
            FirebaseUser fbUser = auth.getCurrentUser();
            if (fbUser.getDisplayName() != null && !fbUser.getDisplayName().trim().isEmpty()) {
                return fbUser.getDisplayName();
            }
        }
        return Constants.DEMO_DISPLAY_NAME;
    }

    @NonNull
    public static String getCurrentEmail() {
        FirebaseAuth auth = FirebaseService.getInstance().getAuth();
        if (auth != null && auth.getCurrentUser() != null && auth.getCurrentUser().getEmail() != null) {
            return auth.getCurrentUser().getEmail();
        }
        return Constants.DEMO_EMAIL;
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
