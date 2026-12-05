package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "media",
    foreignKeys = @ForeignKey(
        entity = FolderEntity.class,
        parentColumns = "id",
        childColumns = "folderId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("folderId"), @Index("mediaType"), @Index("documentUri"), @Index(value = {"mediaType", "folderId"}), @Index("displayName")}
)
public class MediaEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long folderId;

    @NonNull
    public String displayName;

    @NonNull
    public String documentUri; // SAF Document URI string

    public String relativePath;

    @NonNull
    public String mimeType;

    public long size;
    public long modifiedAt;

    @NonNull
    public String mediaType; // "IMAGE", "VIDEO"

    public long durationMs; // For videos
    public int width;
    public int height;

    public MediaEntity(long folderId, @NonNull String displayName, @NonNull String documentUri,
                       String relativePath, @NonNull String mimeType, long size, long modifiedAt,
                       @NonNull String mediaType, long durationMs, int width, int height) {
        this.folderId = folderId;
        this.displayName = displayName;
        this.documentUri = documentUri;
        this.relativePath = relativePath;
        this.mimeType = mimeType;
        this.size = size;
        this.modifiedAt = modifiedAt;
        this.mediaType = mediaType;
        this.durationMs = durationMs;
        this.width = width;
        this.height = height;
    }
}
