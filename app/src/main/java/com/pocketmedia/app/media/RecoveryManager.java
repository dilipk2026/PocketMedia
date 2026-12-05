package com.pocketmedia.app.media;

import android.content.Context;

import com.pocketmedia.app.database.AccessLogDao;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.FolderEntity;

import java.io.File;
import java.util.List;

public class RecoveryManager {

    public interface OnRepairListener {
        void onComplete(int repairedCount, int prunedCount);
    }

    public static void repairMediaIndex(Context context, OnRepairListener listener) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);
            List<FolderEntity> folders = db.folderDao().getEnabledFoldersSync();

            int totalIndexed = 0;
            for (FolderEntity folder : folders) {
                totalIndexed += MediaRepository.scanFolderSync(context, folder);
            }

            if (listener != null) {
                listener.onComplete(totalIndexed, 0);
            }
        });
    }

    public static void emergencyCleanup(Context context) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // 1. Clear Thumbnail Cache
            ThumbnailManager.clearCache(context);

            // 2. Clean Temporary Files
            File downloadsDir = new File(context.getExternalFilesDir(null), "Downloads");
            if (downloadsDir.exists() && downloadsDir.isDirectory()) {
                File[] files = downloadsDir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.getName().endsWith(".tmp") || f.getName().endsWith(".zip.tmp")) {
                            f.delete();
                        }
                    }
                }
            }

            // 3. Clear logs older than 30 days
            long thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000);
            AppDatabase db = AppDatabase.getInstance(context);
            db.accessLogDao().deleteLogsOlderThan(thirtyDaysAgo);
            db.activityLogDao().deleteLogsOlderThan(thirtyDaysAgo);
        });
    }
}
