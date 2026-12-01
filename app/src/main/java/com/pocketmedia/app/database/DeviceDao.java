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
public interface DeviceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DeviceEntity device);

    @Update
    void update(DeviceEntity device);

    @Delete
    void delete(DeviceEntity device);

    @Query("SELECT * FROM devices WHERE id = :id LIMIT 1")
    DeviceEntity getById(long id);

    @Query("SELECT * FROM devices WHERE deviceFingerprint = :fingerprint LIMIT 1")
    DeviceEntity getByFingerprint(String fingerprint);

    @Query("SELECT * FROM devices ORDER BY lastActive DESC")
    LiveData<List<DeviceEntity>> getAllDevicesLiveData();

    @Query("SELECT * FROM devices ORDER BY lastActive DESC")
    List<DeviceEntity> getAllDevicesSync();

    @Query("SELECT COUNT(*) FROM devices")
    LiveData<Integer> getDeviceCount();

    @Query("DELETE FROM devices WHERE id = :id")
    void deleteById(long id);
}
