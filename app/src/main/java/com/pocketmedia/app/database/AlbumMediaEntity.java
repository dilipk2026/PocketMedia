package com.pocketmedia.app.database;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "album_media",
    foreignKeys = {
        @ForeignKey(
            entity = CustomAlbumEntity.class,
            parentColumns = "id",
            childColumns = "albumId",
            onDelete = ForeignKey.CASCADE
        ),
        @ForeignKey(
            entity = MediaEntity.class,
            parentColumns = "id",
            childColumns = "mediaId",
            onDelete = ForeignKey.CASCADE
        )
    },
    indices = {@Index(value = {"albumId", "mediaId"}, unique = true), @Index("mediaId")}
)
public class AlbumMediaEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long albumId;
    public long mediaId;
    public long addedAt;

    public AlbumMediaEntity(long albumId, long mediaId, long addedAt) {
        this.albumId = albumId;
        this.mediaId = mediaId;
        this.addedAt = addedAt;
    }
}
