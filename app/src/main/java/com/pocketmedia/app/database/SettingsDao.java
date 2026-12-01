package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface SettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(SettingsEntity settings);

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    SettingsEntity getSettingsSync();

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    LiveData<SettingsEntity> getSettingsLiveData();
}
