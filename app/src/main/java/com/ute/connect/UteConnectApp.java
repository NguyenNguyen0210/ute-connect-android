package com.ute.connect;

import android.app.Application;

import com.ute.connect.core.firebase.DemoDataSeeder;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.session.SessionManager;

public class UteConnectApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseService.init(this);
        SessionManager.init(this);
        SessionManager.ensureDevSessionReady(DemoDataSeeder::seedIfEmpty);
    }
}
