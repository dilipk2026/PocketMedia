package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TermuxCommandDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TermuxCommandEntity command);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<TermuxCommandEntity> commands);

    @Update
    void update(TermuxCommandEntity command);

    @Delete
    void delete(TermuxCommandEntity command);

    @Query("SELECT * FROM termux_commands ORDER BY isFavorite DESC, id ASC")
    LiveData<List<TermuxCommandEntity>> getAllCommandsLiveData();

    @Query("SELECT * FROM termux_commands WHERE category = :category ORDER BY isFavorite DESC, id ASC")
    LiveData<List<TermuxCommandEntity>> getByCategoryLiveData(String category);

    @Query("SELECT * FROM termux_commands WHERE isFavorite = 1 ORDER BY id ASC")
    LiveData<List<TermuxCommandEntity>> getFavoritesLiveData();

    @Query("SELECT * FROM termux_commands WHERE lastCopiedAt > 0 ORDER BY lastCopiedAt DESC LIMIT 20")
    LiveData<List<TermuxCommandEntity>> getRecentlyCopiedLiveData();

    @Query("SELECT * FROM termux_commands WHERE name LIKE '%' || :query || '%' OR commandText LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY isFavorite DESC, id ASC")
    LiveData<List<TermuxCommandEntity>> searchCommandsLiveData(String query);

    @Query("SELECT COUNT(*) FROM termux_commands")
    int getCommandCountSync();

    @Query("UPDATE termux_commands SET isFavorite = :isFavorite WHERE id = :id")
    void updateFavoriteStatus(long id, boolean isFavorite);

    @Query("UPDATE termux_commands SET lastCopiedAt = :timestamp WHERE id = :id")
    void updateLastCopied(long id, long timestamp);
}
