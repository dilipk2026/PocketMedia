package com.pocketmedia.app.database;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "folder_access",
    foreignKeys = {
        @ForeignKey(
            entity = UserEntity.class,
            parentColumns = "id",
            childColumns = "userId",
            onDelete = ForeignKey.CASCADE
        ),
        @ForeignKey(
            entity = FolderEntity.class,
            parentColumns = "id",
            childColumns = "folderId",
            onDelete = ForeignKey.CASCADE
        )
    },
    indices = {@Index(value = {"userId", "folderId"}, unique = true), @Index("folderId")}
)
public class FolderAccessEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;
    public long folderId;

    public boolean isAllowed;

    public FolderAccessEntity(long userId, long folderId, boolean isAllowed) {
        this.userId = userId;
        this.folderId = folderId;
        this.isAllowed = isAllowed;
    }
}
