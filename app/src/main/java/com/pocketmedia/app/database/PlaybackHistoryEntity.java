package com.pocketmedia.app.database;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "playback_history",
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
    indices = {@Index(value = {"userId", "mediaId"}, unique = true), @Index("mediaId"), @Index("lastWatchedAt")}
)
public class PlaybackHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;
    public long mediaId;
    public long positionMs;
    public long durationMs;
    public long lastWatchedAt;

    public PlaybackHistoryEntity(long userId, long mediaId, long positionMs, long durationMs, long lastWatchedAt) {
        this.userId = userId;
        this.mediaId = mediaId;
        this.positionMs = positionMs;
        this.durationMs = durationMs;
        this.lastWatchedAt = lastWatchedAt;
    }
}
