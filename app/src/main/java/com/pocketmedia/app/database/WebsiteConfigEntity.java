package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "website_config",
    indices = {@Index("version"), @Index("isPublished")}
)
public class WebsiteConfigEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long version;
    public boolean isPublished;

    @NonNull
    public String websiteTitle;
    public String welcomeMessage;
    public String announcementBanner;
    public String accentColor;
    public String themePreset; // "Modern Dark", "PocketMedia Classic", "Minimal Light", "Glass Style", "Premium Gallery", "Midnight", "Ocean"
    public String galleryLayout; // "grid", "compact", "list", "masonry"
    public String heroBannerUrl;
    public String logoUrl;
    public String footerText;
    public long updatedAt;

    public WebsiteConfigEntity(long version, boolean isPublished, @NonNull String websiteTitle,
                               String welcomeMessage, String announcementBanner, String accentColor,
                               String themePreset, String galleryLayout, String heroBannerUrl,
                               String logoUrl, String footerText, long updatedAt) {
        this.version = version;
        this.isPublished = isPublished;
        this.websiteTitle = websiteTitle;
        this.welcomeMessage = welcomeMessage;
        this.announcementBanner = announcementBanner;
        this.accentColor = accentColor;
        this.themePreset = themePreset;
        this.galleryLayout = galleryLayout;
        this.heroBannerUrl = heroBannerUrl;
        this.logoUrl = logoUrl;
        this.footerText = footerText;
        this.updatedAt = updatedAt;
    }
}
