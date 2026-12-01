package com.pocketmedia.app;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.server.NanoHttpdLoggerFilter;

public class PocketMediaApplication extends Application {

    private static final String PREFS_THEME = "pocketmedia_theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";

    @Override
    public void onCreate() {
        super.onCreate();
        NanoHttpdLoggerFilter.applyFilter();

        SharedPreferences themePrefs = getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE);
        int themeMode = themePrefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(themeMode);

        // Initialize Room Database
        AppDatabase.getInstance(this);
    }
}
