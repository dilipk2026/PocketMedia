package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "access_logs",
    indices = {@Index("timestamp"), @Index("action"), @Index("result")}
)
public class AccessLogEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;
    public long deviceId;

    public String clientIp;

    @NonNull
    public String action;

    public String details;

    @NonNull
    public String result; // "SUCCESS", "DENIED", "FAILED"

    public long timestamp;

    public AccessLogEntity(long userId, long deviceId, String clientIp,
                           @NonNull String action, String details, @NonNull String result, long timestamp) {
        this.userId = userId;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.action = action;
        this.details = details;
        this.result = result;
        this.timestamp = timestamp;
    }
}
