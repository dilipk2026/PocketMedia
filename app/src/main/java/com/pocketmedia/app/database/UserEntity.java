package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class UserEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String displayName;

    @NonNull
    public String role; // "OWNER", "VIEWER", "DOWNLOADER", "CUSTOM", "BLOCKED"

    @NonNull
    public String status; // "ACTIVE", "BLOCKED"

    public String passwordHash;
    public String salt;

    public long createdAt;
    public long updatedAt;

    public UserEntity(@NonNull String displayName, @NonNull String role, @NonNull String status,
                      String passwordHash, String salt, long createdAt, long updatedAt) {
        this.displayName = displayName;
        this.role = role;
        this.status = status;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
