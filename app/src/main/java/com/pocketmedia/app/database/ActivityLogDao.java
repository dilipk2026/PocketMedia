package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ActivityLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(ActivityLogEntity log);

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT :limit")
    LiveData<List<ActivityLogEntity>> getRecentLogsLiveData(int limit);

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT :limit")
    List<ActivityLogEntity> getRecentLogsSync(int limit);

    @Query("SELECT * FROM activity_logs WHERE resourceCategory = :category ORDER BY timestamp DESC LIMIT :limit")
    List<ActivityLogEntity> getLogsByCategorySync(String category, int limit);

    @Query("SELECT * FROM activity_logs WHERE description LIKE '%' || :query || '%' OR eventType LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT :limit")
    List<ActivityLogEntity> searchLogsSync(String query, int limit);

    @Query("DELETE FROM activity_logs WHERE timestamp < :cutoffTimestamp")
    void deleteLogsOlderThan(long cutoffTimestamp);

    @Query("DELETE FROM activity_logs")
    void clearAllLogs();

    @Query("SELECT COUNT(*) FROM activity_logs")
    int getTotalLogCountSync();

    @Query("SELECT COUNT(*) FROM activity_logs WHERE timestamp >= :startOfDayTimestamp")
    int getTodayLogCountSync(long startOfDayTimestamp);
}
