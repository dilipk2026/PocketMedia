package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "downloads",
    indices = {@Index("status"), @Index("mediaId")}
)
public class DownloadEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;
    public long mediaId;

    @NonNull
    public String displayName;

    @NonNull
    public String sourceUrl;

    public String destinationUri;
    public String mimeType;

    public long totalBytes;
    public long downloadedBytes;

    @NonNull
    public String status; // "QUEUED", "DOWNLOADING", "PAUSED", "COMPLETED", "FAILED", "CANCELLED"

    public long speedBytesPerSec;
    public long etaSeconds;

    public long startedAt;
    public long completedAt;
    public int retryCount;
    public String errorMessage;

    public DownloadEntity(long userId, long mediaId, @NonNull String displayName, @NonNull String sourceUrl,
                          String destinationUri, String mimeType, long totalBytes, long downloadedBytes,
                          @NonNull String status, long speedBytesPerSec, long etaSeconds,
                          long startedAt, long completedAt, int retryCount, String errorMessage) {
        this.userId = userId;
        this.mediaId = mediaId;
        this.displayName = displayName;
        this.sourceUrl = sourceUrl;
        this.destinationUri = destinationUri;
        this.mimeType = mimeType;
        this.totalBytes = totalBytes;
        this.downloadedBytes = downloadedBytes;
        this.status = status;
        this.speedBytesPerSec = speedBytesPerSec;
        this.etaSeconds = etaSeconds;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.retryCount = retryCount;
        this.errorMessage = errorMessage;
    }
}
