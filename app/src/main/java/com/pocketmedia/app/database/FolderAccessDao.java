package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface FolderAccessDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(FolderAccessEntity folderAccess);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<FolderAccessEntity> folderAccessList);

    @Query("SELECT * FROM folder_access WHERE userId = :userId")
    LiveData<List<FolderAccessEntity>> getFolderAccessForUserLiveData(long userId);

    @Query("SELECT * FROM folder_access WHERE userId = :userId")
    List<FolderAccessEntity> getFolderAccessForUserSync(long userId);

    @Query("SELECT isAllowed FROM folder_access WHERE userId = :userId AND folderId = :folderId LIMIT 1")
    Boolean isFolderAllowedSync(long userId, long folderId);

    @Query("SELECT folderId FROM folder_access WHERE userId = :userId AND isAllowed = 1")
    List<Long> getAllowedFolderIdsForUserSync(long userId);

    @Query("DELETE FROM folder_access WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
