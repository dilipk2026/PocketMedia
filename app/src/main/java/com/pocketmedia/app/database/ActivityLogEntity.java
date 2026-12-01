package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "activity_logs",
    indices = {@Index("timestamp"), @Index("eventType"), @Index("result")}
)
public class ActivityLogEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String eventType; // e.g. "LINK_COPIED", "LINK_SHARED", "QR_GENERATED", "LOGIN_SUCCESS", "FILE_DOWNLOADED"

    public long timestamp;

    public long deviceId;
    public String deviceLabel;
    public String clientIp;
    public String resourceCategory; // "SHARING", "AUTHENTICATION", "MEDIA", "DOWNLOAD", "SECURITY"

    @NonNull
    public String result; // "SUCCESS", "FAILED", "DENIED"

    public String description;

    public ActivityLogEntity(@NonNull String eventType, long timestamp, long deviceId, String deviceLabel,
                             String clientIp, String resourceCategory, @NonNull String result, String description) {
        this.eventType = eventType;
        this.timestamp = timestamp;
        this.deviceId = deviceId;
        this.deviceLabel = deviceLabel;
        this.clientIp = clientIp;
        this.resourceCategory = resourceCategory;
        this.result = result;
        this.description = description;
    }
}
