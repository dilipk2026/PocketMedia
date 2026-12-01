package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "custom_albums",
    indices = {@Index("createdAt")}
)
public class CustomAlbumEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;
    public String description;
    public long coverMediaId;
    public long createdAt;
    public long updatedAt;

    public CustomAlbumEntity(@NonNull String name, String description, long coverMediaId, long createdAt, long updatedAt) {
        this.name = name;
        this.description = description;
        this.coverMediaId = coverMediaId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
