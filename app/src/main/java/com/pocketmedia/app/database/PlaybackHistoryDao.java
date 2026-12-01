package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PlaybackHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrUpdate(PlaybackHistoryEntity history);

    @Query("SELECT * FROM playback_history WHERE userId = :userId AND mediaId = :mediaId LIMIT 1")
    PlaybackHistoryEntity getHistorySync(long userId, long mediaId);

    @Query("SELECT * FROM playback_history WHERE userId = :userId ORDER BY lastWatchedAt DESC LIMIT :limit")
    List<PlaybackHistoryEntity> getRecentHistorySync(long userId, int limit);

    @Query("SELECT * FROM playback_history WHERE userId = :userId ORDER BY lastWatchedAt DESC LIMIT :limit")
    LiveData<List<PlaybackHistoryEntity>> getRecentHistoryLiveData(long userId, int limit);

    @Query("DELETE FROM playback_history WHERE userId = :userId")
    void clearHistoryForUser(long userId);
}
