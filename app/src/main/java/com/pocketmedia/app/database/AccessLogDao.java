package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AccessLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(AccessLogEntity accessLog);

    @Query("SELECT * FROM access_logs ORDER BY timestamp DESC LIMIT :limit")
    LiveData<List<AccessLogEntity>> getRecentLogsLiveData(int limit);

    @Query("SELECT * FROM access_logs ORDER BY timestamp DESC LIMIT :limit")
    List<AccessLogEntity> getRecentLogsSync(int limit);

    @Query("DELETE FROM access_logs WHERE timestamp < :cutoffTimestamp")
    void deleteLogsOlderThan(long cutoffTimestamp);

    @Query("DELETE FROM access_logs")
    void clearAllLogs();
}
