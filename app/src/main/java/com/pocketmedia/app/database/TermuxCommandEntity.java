package com.pocketmedia.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "termux_commands",
    indices = {
        @Index("category"),
        @Index("isFavorite"),
        @Index("lastCopiedAt")
    }
)
public class TermuxCommandEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    public String description;

    @NonNull
    public String commandText;

    @NonNull
    public String category;

    @NonNull
    public String safetyLevel; // "SAFE", "REQUIRES_ATTENTION", "DESTRUCTIVE"

    public String instructions;
    public boolean isFavorite;
    public boolean isCustom;
    public long lastCopiedAt;
    public long createdAt;

    public TermuxCommandEntity(@NonNull String name, String description, @NonNull String commandText,
                               @NonNull String category, @NonNull String safetyLevel, String instructions,
                               boolean isFavorite, boolean isCustom, long lastCopiedAt, long createdAt) {
        this.name = name;
        this.description = description != null ? description : "";
        this.commandText = commandText;
        this.category = category != null ? category : "Essential Termux Commands";
        this.safetyLevel = safetyLevel != null ? safetyLevel : "SAFE";
        this.instructions = instructions != null ? instructions : "";
        this.isFavorite = isFavorite;
        this.isCustom = isCustom;
        this.lastCopiedAt = lastCopiedAt;
        this.createdAt = createdAt;
    }
}
