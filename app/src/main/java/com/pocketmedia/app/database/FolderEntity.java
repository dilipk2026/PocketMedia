package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "folders",
    indices = {@Index(value = {"treeUri"}, unique = true)}
)
public class FolderEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String displayName;

    @NonNull
    public String treeUri;

    @NonNull
    public String sourceType; // "INTERNAL", "SD_CARD"

    public boolean isEnabled;

    public int fileCount;
    public long totalSizeBytes;

    public long createdAt;
    public long lastScannedAt;

    public FolderEntity(@NonNull String displayName, @NonNull String treeUri, @NonNull String sourceType,
                        boolean isEnabled, int fileCount, long totalSizeBytes, long createdAt, long lastScannedAt) {
        this.displayName = displayName;
        this.treeUri = treeUri;
        this.sourceType = sourceType;
        this.isEnabled = isEnabled;
        this.fileCount = fileCount;
        this.totalSizeBytes = totalSizeBytes;
        this.createdAt = createdAt;
        this.lastScannedAt = lastScannedAt;
    }
}
