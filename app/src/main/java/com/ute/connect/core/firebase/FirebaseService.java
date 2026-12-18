package com.ute.connect.core.firebase;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.ute.connect.BuildConfig;

/**
 * [BASE] Singleton wrapper around Firebase services (Auth & Cloud Firestore — Spark free plan).
 * Media uploads (avatars & post images) are handled separately by MediaStorageService (Cloudflare R2).
 */
public final class FirebaseService {
    private static final String TAG = "FirebaseService";
    private static FirebaseService instance;

    private final boolean configured;
    @Nullable private final FirebaseAuth auth;
    @Nullable private final FirebaseFirestore firestore;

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
            if (BuildConfig.USE_FIREBASE_EMULATOR) {
                FirebaseApp defaultApp = FirebaseApp.getInstance();
                FirebaseApp emuApp = null;
                for (FirebaseApp app : FirebaseApp.getApps(context)) {
                    if ("emulator".equals(app.getName())) {
                        emuApp = app;
                        break;
                    }
                }
                if (emuApp == null) {
                    FirebaseOptions emuOptions = new FirebaseOptions.Builder(defaultApp.getOptions())
                            .setProjectId("demo-ute-connect")
                            .build();
                    emuApp = FirebaseApp.initializeApp(context, emuOptions, "emulator");
                }
                this.auth = FirebaseAuth.getInstance(emuApp);
                this.firestore = FirebaseFirestore.getInstance(emuApp);
                this.auth.useEmulator("127.0.0.1", 9099);
                this.firestore.useEmulator("127.0.0.1", 8088);
                Log.w(TAG, "Connected Firebase Auth & Firestore to LOCAL EMULATOR demo-ute-connect (test build only).");
            } else {
                this.auth = FirebaseAuth.getInstance();
                this.firestore = FirebaseFirestore.getInstance();
            }
        } else {
            this.auth = null;
            this.firestore = null;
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
}
