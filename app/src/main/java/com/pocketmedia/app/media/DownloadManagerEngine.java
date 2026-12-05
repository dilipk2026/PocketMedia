package com.pocketmedia.app.media;

import android.content.Context;
import android.net.Uri;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DownloadEntity;
import com.pocketmedia.app.database.MediaEntity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

public class DownloadManagerEngine {

    private static volatile DownloadManagerEngine INSTANCE;
    private final Context context;
    private final AppDatabase db;
    private final ExecutorService downloadExecutor = new java.util.concurrent.ThreadPoolExecutor(
            2, 2, 0L, java.util.concurrent.TimeUnit.MILLISECONDS,
            new java.util.concurrent.ArrayBlockingQueue<>(100),
            new java.util.concurrent.ThreadPoolExecutor.DiscardPolicy()
    );
    private final ConcurrentHashMap<Long, Boolean> activeDownloadTasks = new ConcurrentHashMap<>();

    private DownloadManagerEngine(Context context) {
        this.context = context.getApplicationContext();
        this.db = AppDatabase.getInstance(this.context);
    }

    public static DownloadManagerEngine getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (DownloadManagerEngine.class) {
                if (INSTANCE == null) {
                    INSTANCE = new DownloadManagerEngine(context);
                }
            }
        }
        return INSTANCE;
    }

    public void enqueueDownload(long userId, MediaEntity media, String token) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String downloadUrl = "http://127.0.0.1:8080/api/download?id=" + media.id + "&token=" + token;
            File destDir = new File(context.getExternalFilesDir(null), "Downloads");
            if (!destDir.exists()) destDir.mkdirs();

            String safeDisplayName = media.displayName;
            if (safeDisplayName == null || safeDisplayName.trim().isEmpty()) {
                safeDisplayName = "downloaded_file";
            } else {
                safeDisplayName = safeDisplayName.replace('\\', '/');
                safeDisplayName = new java.io.File(safeDisplayName).getName().replaceAll("[\\\\/:*?\"<>|\\x00-\\x1F]", "_").replace("..", "_");
            }
            File targetFile = new File(destDir, safeDisplayName);
            int counter = 1;
            while (targetFile.exists()) {
                int dotIndex = safeDisplayName.lastIndexOf('.');
                if (dotIndex != -1) {
                    String name = safeDisplayName.substring(0, dotIndex);
                    String ext = safeDisplayName.substring(dotIndex);
                    targetFile = new File(destDir, name + " (" + counter + ")" + ext);
                } else {
                    targetFile = new File(destDir, safeDisplayName + " (" + counter + ")");
                }
                counter++;
            }

            DownloadEntity download = new DownloadEntity(
                    userId,
                    media.id,
                    media.displayName,
                    downloadUrl,
                    targetFile.getAbsolutePath(),
                    media.mimeType,
                    media.size,
                    0,
                    "QUEUED",
                    0,
                    0,
                    System.currentTimeMillis(),
                    0,
                    0,
                    null
            );

            long id = db.downloadDao().insert(download);
            download.id = id;
            startNextDownload();
        });
    }

    public synchronized void startNextDownload() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<DownloadEntity> active = db.downloadDao().getActiveDownloadsSync();
            for (DownloadEntity task : active) {
                if ("QUEUED".equalsIgnoreCase(task.status) && !activeDownloadTasks.containsKey(task.id)) {
                    activeDownloadTasks.put(task.id, true);
                    downloadExecutor.execute(() -> processDownload(task));
                }
            }
        });
    }

    private void processDownload(DownloadEntity task) {
        task.status = "DOWNLOADING";
        db.downloadDao().update(task);

        File destFile = new File(task.destinationUri);
        File tempFile = new File(task.destinationUri + ".tmp");

        HttpURLConnection connection = null;
        InputStream is = null;
        FileOutputStream fos = null;

        try {
            long existingBytes = tempFile.exists() ? tempFile.length() : 0;
            URL url = new URL(task.sourceUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);

            if (existingBytes > 0) {
                connection.setRequestProperty("Range", "bytes=" + existingBytes + "-");
            }

            int responseCode = connection.getResponseCode();
            boolean isPartial = (responseCode == HttpURLConnection.HTTP_PARTIAL);

            if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                throw new Exception("HTTP Response Error: " + responseCode);
            }

            long totalContentLength = task.totalBytes > 0 ? task.totalBytes : connection.getContentLengthLong();
            if (isPartial) {
                fos = new FileOutputStream(tempFile, true);
                task.downloadedBytes = existingBytes;
            } else {
                fos = new FileOutputStream(tempFile, false);
                task.downloadedBytes = 0;
                if (task.totalBytes <= 0 && totalContentLength > 0) {
                    task.totalBytes = totalContentLength;
                }
            }

            is = connection.getInputStream();
            byte[] buffer = new byte[16384];
            int bytesRead;
            long startTime = System.currentTimeMillis();
            long lastUpdateMs = System.currentTimeMillis();

            while ((bytesRead = is.read(buffer)) != -1) {
                if (!activeDownloadTasks.containsKey(task.id)) {
                    // Cancelled or paused
                    break;
                }

                fos.write(buffer, 0, bytesRead);
                task.downloadedBytes += bytesRead;

                long elapsedTimeSec = Math.max(1, (System.currentTimeMillis() - startTime) / 1000);
                task.speedBytesPerSec = task.downloadedBytes / elapsedTimeSec;
                long remainingBytes = totalContentLength - task.downloadedBytes;
                task.etaSeconds = task.speedBytesPerSec > 0 ? (remainingBytes / task.speedBytesPerSec) : 0;

                long nowMs = System.currentTimeMillis();
                if (nowMs - lastUpdateMs >= 500) {
                    lastUpdateMs = nowMs;
                    db.downloadDao().update(task);
                }
            }

            fos.flush();

            if (activeDownloadTasks.containsKey(task.id)) {
                if (totalContentLength > 0 && task.downloadedBytes < totalContentLength) {
                    throw new Exception("Incomplete download: expected " + totalContentLength + " bytes, got " + task.downloadedBytes);
                }
                if (tempFile.renameTo(destFile)) {
                    task.status = "COMPLETED";
                    task.completedAt = System.currentTimeMillis();
                    task.downloadedBytes = destFile.length();
                    task.totalBytes = destFile.length();
                } else {
                    task.status = "FAILED";
                    task.errorMessage = "Failed to finalize downloaded file";
                }
            }
        } catch (Exception e) {
            task.status = "FAILED";
            task.errorMessage = e.getMessage();
        } finally {
            if (is != null) {
                try { is.close(); } catch (Exception ignored) {}
            }
            if (fos != null) {
                try { fos.close(); } catch (Exception ignored) {}
            }
            if (connection != null) {
                try { connection.disconnect(); } catch (Exception ignored) {}
            }

            activeDownloadTasks.remove(task.id);
            db.downloadDao().update(task);
            startNextDownload();
        }
    }

    public void pauseDownload(long downloadId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            activeDownloadTasks.remove(downloadId);
            DownloadEntity task = db.downloadDao().getById(downloadId);
            if (task != null) {
                task.status = "PAUSED";
                db.downloadDao().update(task);
            }
        });
    }

    public void resumeDownload(long downloadId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            DownloadEntity task = db.downloadDao().getById(downloadId);
            if (task != null) {
                task.status = "QUEUED";
                db.downloadDao().update(task);
                startNextDownload();
            }
        });
    }

    public void cancelDownload(long downloadId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            activeDownloadTasks.remove(downloadId);
            DownloadEntity task = db.downloadDao().getById(downloadId);
            if (task != null) {
                task.status = "CANCELLED";
                db.downloadDao().update(task);
                if (task.destinationUri != null) {
                    new File(task.destinationUri + ".tmp").delete();
                }
            }
        });
    }

    public void clearCompletedHistory() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            db.downloadDao().clearCompletedHistory();
        });
    }
}
