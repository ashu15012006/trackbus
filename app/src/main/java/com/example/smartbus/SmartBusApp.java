package com.example.smartbus;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.firebase.FirebaseApp;

public class SmartBusApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Force light mode for the entire app
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        // Initialize Firebase
        FirebaseApp.initializeApp(this);
    }
} 