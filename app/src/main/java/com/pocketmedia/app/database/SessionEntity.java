package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "sessions",
    foreignKeys = @ForeignKey(
        entity = DeviceEntity.class,
        parentColumns = "id",
        childColumns = "deviceId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("deviceId"), @Index("tokenHash")}
)
public class SessionEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long deviceId;

    @NonNull
    public String tokenHash;

    public long createdAt;
    public long expiresAt;
    public boolean revoked;

    public SessionEntity(long deviceId, @NonNull String tokenHash, long createdAt, long expiresAt, boolean revoked) {
        this.deviceId = deviceId;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.revoked = revoked;
    }
}
