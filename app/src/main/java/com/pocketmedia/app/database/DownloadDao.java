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
public interface DownloadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DownloadEntity download);

    @Update
    void update(DownloadEntity download);

    @Delete
    void delete(DownloadEntity download);

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    DownloadEntity getById(long id);

    @Query("SELECT * FROM downloads ORDER BY startedAt DESC")
    LiveData<List<DownloadEntity>> getAllDownloadsLiveData();

    @Query("SELECT * FROM downloads ORDER BY startedAt DESC")
    List<DownloadEntity> getAllDownloadsSync();

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'PAUSED') ORDER BY startedAt ASC")
    List<DownloadEntity> getActiveDownloadsSync();

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY completedAt DESC")
    List<DownloadEntity> getCompletedDownloadsSync();

    @Query("DELETE FROM downloads WHERE status = 'COMPLETED'")
    void clearCompletedHistory();

    @Query("SELECT COUNT(*) FROM downloads WHERE status = 'COMPLETED'")
    int getCompletedCountSync();

    @Query("SELECT SUM(downloadedBytes) FROM downloads WHERE status = 'COMPLETED'")
    long getTotalDownloadedBytesSync();
}
