package com.pocketmedia.app;

import android.app.Application;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.server.NanoHttpdLoggerFilter;

public class PocketMediaApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        NanoHttpdLoggerFilter.applyFilter();
        // Initialize Room Database
        AppDatabase.getInstance(this);
    }
}
