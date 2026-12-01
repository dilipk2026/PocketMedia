package com.pocketmedia.app.audit;

import android.content.Context;

import com.pocketmedia.app.database.AccessLogEntity;
import com.pocketmedia.app.database.AppDatabase;

public class AuditLogger {

    public static void log(Context context, long userId, long deviceId, String clientIp, String action, String details, String result) {
        AppDatabase db = AppDatabase.getInstance(context);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AccessLogEntity logEntity = new AccessLogEntity(
                    userId,
                    deviceId,
                    clientIp != null ? clientIp : "127.0.0.1",
                    action != null ? action : "UNKNOWN",
                    details != null ? details : "",
                    result != null ? result : "SUCCESS",
                    System.currentTimeMillis()
            );
            db.accessLogDao().insert(logEntity);
        });
    }
}
