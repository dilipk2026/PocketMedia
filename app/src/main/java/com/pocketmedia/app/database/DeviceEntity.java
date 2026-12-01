package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "devices",
    foreignKeys = @ForeignKey(
        entity = UserEntity.class,
        parentColumns = "id",
        childColumns = "userId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("userId"), @Index("deviceFingerprint")}
)
public class DeviceEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String deviceLabel;

    @NonNull
    public String deviceFingerprint;

    public String deviceType; // "Mobile", "Tablet", "Desktop", "TV"
    public String lastIp;

    public long pairedAt;
    public long lastActive;
    public boolean isBlocked;

    public DeviceEntity(long userId, @NonNull String deviceLabel, @NonNull String deviceFingerprint,
                        String deviceType, String lastIp, long pairedAt, long lastActive, boolean isBlocked) {
        this.userId = userId;
        this.deviceLabel = deviceLabel;
        this.deviceFingerprint = deviceFingerprint;
        this.deviceType = deviceType;
        this.lastIp = lastIp;
        this.pairedAt = pairedAt;
        this.lastActive = lastActive;
        this.isBlocked = isBlocked;
    }
}
