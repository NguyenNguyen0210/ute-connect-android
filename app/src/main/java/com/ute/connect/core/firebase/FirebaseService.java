package com.ute.connect.core.firebase;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;

/**
 * [BASE] Singleton wrapper around Firebase services.
 * Safely detects whether app/google-services.json has been configured so the Base app
 * can still build and run cleanly before Firebase setup.
 */
public final class FirebaseService {
    private static final String TAG = "FirebaseService";
    private static FirebaseService instance;

    private final boolean configured;
    @Nullable private final FirebaseAuth auth;
    @Nullable private final FirebaseFirestore firestore;
    @Nullable private final FirebaseStorage storage;

    private FirebaseService(Context context) {
        boolean hasApp = !FirebaseApp.getApps(context).isEmpty();
        if (!hasApp) {
            try {
                FirebaseApp initialized = FirebaseApp.initializeApp(context);
                hasApp = initialized != null;
            } catch (Exception e) {
                Log.w(TAG, "Firebase is not configured yet (missing app/google-services.json).");
                hasApp = false;
            }
        }
        this.configured = hasApp;
        if (configured) {
            this.auth = FirebaseAuth.getInstance();
            this.firestore = FirebaseFirestore.getInstance();
            this.storage = FirebaseStorage.getInstance();
        } else {
            this.auth = null;
            this.firestore = null;
            this.storage = null;
        }
    }

    public static synchronized void init(Context context) {
        if (instance == null) {
            instance = new FirebaseService(context.getApplicationContext());
        }
    }

    public static synchronized FirebaseService getInstance() {
        if (instance == null) {
            throw new IllegalStateException("FirebaseService.init(context) must be called in UteConnectApp.");
        }
        return instance;
    }

    public boolean isConfigured() {
        return configured;
    }

    @Nullable
    public FirebaseAuth getAuth() {
        return auth;
    }

    @Nullable
    public FirebaseFirestore getFirestore() {
        return firestore;
    }

    @Nullable
    public FirebaseStorage getStorage() {
        return storage;
    }
}
