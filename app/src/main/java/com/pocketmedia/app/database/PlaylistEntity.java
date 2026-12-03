package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "media_playlists",
    indices = {@Index("createdAt")}
)
public class PlaylistEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    public String description;
    public long coverMediaId;

    @NonNull
    public String mediaIdsJson; // JSON array string of media IDs

    public long createdAt;
    public long updatedAt;

    public PlaylistEntity(@NonNull String name, String description, long coverMediaId,
                          @NonNull String mediaIdsJson, long createdAt, long updatedAt) {
        this.name = name;
        this.description = description;
        this.coverMediaId = coverMediaId;
        this.mediaIdsJson = mediaIdsJson != null ? mediaIdsJson : "[]";
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
