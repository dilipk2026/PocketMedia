package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "hosted_websites",
    indices = {@Index(value = {"slug"}, unique = true), @Index("isEnabled")}
)
public class WebsiteEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    @NonNull
    public String slug;

    public String description;

    public String rootTreeUri; // SAF Tree URI
    public String managedPath;  // Local filesystem path if copied/extracted

    @NonNull
    public String indexFile; // e.g., "index.html"

    public boolean isEnabled;
    public boolean isPublic; // True = public on LAN, False = requires login
    public boolean spaFallback; // True = redirect non-asset 404s to index.html

    public long createdAt;
    public long updatedAt;
    public long lastAccessedAt;

    public WebsiteEntity(@NonNull String name, @NonNull String slug, String description,
                         String rootTreeUri, String managedPath, @NonNull String indexFile,
                         boolean isEnabled, boolean isPublic, boolean spaFallback,
                         long createdAt, long updatedAt, long lastAccessedAt) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.rootTreeUri = rootTreeUri;
        this.managedPath = managedPath;
        this.indexFile = indexFile != null ? indexFile : "index.html";
        this.isEnabled = isEnabled;
        this.isPublic = isPublic;
        this.spaFallback = spaFallback;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastAccessedAt = lastAccessedAt;
    }
}
