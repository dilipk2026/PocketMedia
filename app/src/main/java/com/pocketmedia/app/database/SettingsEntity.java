package com.pocketmedia.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "app_settings")
public class SettingsEntity {
    @PrimaryKey
    public long id = 1; // Single configuration row

    public String websiteTitle;
    public String welcomeMessage;
    public String accentColor;
    public String defaultSort;
    public String galleryLayout;
    public boolean enableUploads;
    public long maxUploadSizeBytes;
    public long updatedAt;

    public SettingsEntity(String websiteTitle, String welcomeMessage, String accentColor,
                          String defaultSort, String galleryLayout, boolean enableUploads,
                          long maxUploadSizeBytes, long updatedAt) {
        this.websiteTitle = websiteTitle != null ? websiteTitle : "PocketMedia Cloud";
        this.welcomeMessage = welcomeMessage != null ? welcomeMessage : "Welcome to PocketMedia Personal Cloud";
        this.accentColor = accentColor != null ? accentColor : "#6366f1";
        this.defaultSort = defaultSort != null ? defaultSort : "date-desc";
        this.galleryLayout = galleryLayout != null ? galleryLayout : "grid";
        this.enableUploads = enableUploads;
        this.maxUploadSizeBytes = maxUploadSizeBytes > 0 ? maxUploadSizeBytes : (100L * 1024 * 1024); // 100MB
        this.updatedAt = updatedAt;
    }
}
