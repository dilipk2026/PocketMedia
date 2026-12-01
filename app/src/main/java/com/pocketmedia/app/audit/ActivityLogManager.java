package com.pocketmedia.app.audit;

import android.content.Context;

import com.pocketmedia.app.database.ActivityLogEntity;
import com.pocketmedia.app.database.AppDatabase;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ActivityLogManager {

    private static final SimpleDateFormat logDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());

    public static void logEvent(Context context, String eventType, long deviceId, String deviceLabel,
                                String clientIp, String resourceCategory, String result, String description) {
        if (context == null) return;
        final Context appContext = context.getApplicationContext();
        final long now = System.currentTimeMillis();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // 1. Insert into Room Database
                AppDatabase db = AppDatabase.getInstance(appContext);
                ActivityLogEntity log = new ActivityLogEntity(
                        eventType != null ? eventType : "UNKNOWN",
                        now,
                        deviceId,
                        deviceLabel != null ? deviceLabel : "Local Device",
                        clientIp != null ? clientIp : "127.0.0.1",
                        resourceCategory != null ? resourceCategory : "GENERAL",
                        result != null ? result : "SUCCESS",
                        description != null ? description : ""
                );
                db.activityLogDao().insert(log);

                // 2. Append to persistent log file in storage
                appendLogToFile(appContext, log);
            } catch (Exception ignored) {}
        });
    }

    private static synchronized void appendLogToFile(Context context, ActivityLogEntity log) {
        try {
            File storageDir = context.getExternalFilesDir(null);
            if (storageDir == null) storageDir = context.getFilesDir();
            File logFile = new File(storageDir, "pocketmedia_activity_logs.log");

            String timeStr = logDateFormat.format(new Date(log.timestamp));
            String entry = String.format("[%s] [%s] [%s] [%s] [%s] [%s] - %s",
                    timeStr, log.eventType, log.result, log.clientIp, log.deviceLabel, log.resourceCategory, log.description);

            try (PrintWriter out = new PrintWriter(new FileWriter(logFile, true))) {
                out.println(entry);
            }
        } catch (Exception ignored) {}
    }
}
