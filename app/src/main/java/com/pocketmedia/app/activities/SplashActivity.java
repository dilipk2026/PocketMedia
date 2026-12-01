package com.pocketmedia.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.pocketmedia.app.MainActivity;
import com.pocketmedia.app.R;
import com.pocketmedia.app.database.AppDatabase;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY_MS = 1200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Pre-initialize Room Database on background executor
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.getInstance(getApplicationContext());
            com.pocketmedia.app.audit.ActivityLogManager.logEvent(getApplicationContext(), "APP_LAUNCHED", 0, "Host Phone", "127.0.0.1", "APP_LIFECYCLE", "SUCCESS", "PocketMedia splash launched");
        });

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        }, SPLASH_DELAY_MS);
    }
}
