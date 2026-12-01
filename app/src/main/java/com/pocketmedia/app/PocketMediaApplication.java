package com.pocketmedia.app;

import android.app.Application;

import com.pocketmedia.app.database.AppDatabase;

public class PocketMediaApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize Room Database
        AppDatabase.getInstance(this);
    }
}
