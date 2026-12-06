package com.ute.connect;

import android.app.Application;

import com.ute.connect.core.firebase.DemoDataSeeder;
import com.ute.connect.core.firebase.FirebaseService;

public class UteConnectApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseService.init(this);
        DemoDataSeeder.seedIfEmpty();
    }
}
