package com.pocketmedia.app.database;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "favorites",
    foreignKeys = {
        @ForeignKey(
            entity = UserEntity.class,
            parentColumns = "id",
            childColumns = "userId",
            onDelete = ForeignKey.CASCADE
        ),
        @ForeignKey(
            entity = MediaEntity.class,
            parentColumns = "id",
            childColumns = "mediaId",
            onDelete = ForeignKey.CASCADE
        )
    },
    indices = {@Index(value = {"userId", "mediaId"}, unique = true), @Index("mediaId")}
)
public class FavoriteEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;
    public long mediaId;
    public long createdAt;

    public FavoriteEntity(long userId, long mediaId, long createdAt) {
        this.userId = userId;
        this.mediaId = mediaId;
        this.createdAt = createdAt;
    }
}
