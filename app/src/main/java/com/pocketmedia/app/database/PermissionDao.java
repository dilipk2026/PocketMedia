package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PermissionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(PermissionEntity permission);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<PermissionEntity> permissions);

    @Query("SELECT * FROM permissions WHERE userId = :userId")
    LiveData<List<PermissionEntity>> getPermissionsForUserLiveData(long userId);

    @Query("SELECT * FROM permissions WHERE userId = :userId")
    List<PermissionEntity> getPermissionsForUserSync(long userId);

    @Query("SELECT isAllowed FROM permissions WHERE userId = :userId AND permissionName = :permissionName LIMIT 1")
    Boolean isPermissionAllowedSync(long userId, String permissionName);

    @Query("DELETE FROM permissions WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
