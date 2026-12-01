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
public interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(UserEntity user);

    @Update
    void update(UserEntity user);

    @Delete
    void delete(UserEntity user);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    UserEntity getById(long id);

    @Query("SELECT * FROM users WHERE role = 'OWNER' LIMIT 1")
    UserEntity getOwner();

    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    LiveData<List<UserEntity>> getAllUsersLiveData();

    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    List<UserEntity> getAllUsersSync();

    @Query("SELECT COUNT(*) FROM users WHERE status = 'BLOCKED'")
    LiveData<Integer> getBlockedUserCount();

    @Query("SELECT COUNT(*) FROM users")
    LiveData<Integer> getTotalUserCount();
}
