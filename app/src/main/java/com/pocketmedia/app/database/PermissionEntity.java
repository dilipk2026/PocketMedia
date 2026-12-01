package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "permissions",
    foreignKeys = @ForeignKey(
        entity = UserEntity.class,
        parentColumns = "id",
        childColumns = "userId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index(value = {"userId", "permissionName"}, unique = true)}
)
public class PermissionEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String permissionName;

    public boolean isAllowed;

    public PermissionEntity(long userId, @NonNull String permissionName, boolean isAllowed) {
        this.userId = userId;
        this.permissionName = permissionName;
        this.isAllowed = isAllowed;
    }
}
