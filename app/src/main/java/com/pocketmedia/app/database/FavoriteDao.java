package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(FavoriteEntity favorite);

    @Query("DELETE FROM favorites WHERE userId = :userId AND mediaId = :mediaId")
    void delete(long userId, long mediaId);

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND mediaId = :mediaId LIMIT 1)")
    boolean isFavoriteSync(long userId, long mediaId);

    @Query("SELECT mediaId FROM favorites WHERE userId = :userId ORDER BY createdAt DESC")
    List<Long> getFavoriteMediaIdsSync(long userId);

    @Query("SELECT mediaId FROM favorites WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<Long>> getFavoriteMediaIdsLiveData(long userId);
}
